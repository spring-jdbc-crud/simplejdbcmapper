/*
 * Copyright 2025-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package io.github.simplejdbcmapper.core;

import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.exception.NoRowsAffectedException;
import io.github.simplejdbcmapper.exception.OptimisticLockingException;
import io.github.simplejdbcmapper.exception.TooManyRowsAffectedException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;

/**
 * Update operations
 *
 * @author Antony Joseph
 */
class UpdateOperation {
  private static final String TABLE_MAPPING_MUST_NOT_BE_NULL = "tableMapping must not be null";
  private static final String INCREMENTED_VERSION = "[incrementedVersion]";

  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, SqlAndParams> updateSqlCache = new SimpleCache<>();
  // Map key - class name and properties concatenated by hyphens
  // value - the update sql and params
  private final SimpleCache<String, SqlAndParams> updateSpecificPropertiesSqlCache =
      new SimpleCache<>(5000);

  public UpdateOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public Integer update(Object object) {
    Assert.notNull(object, "object must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(object.getClass());
    SqlAndParams sqlAndParams = updateSqlCache.get(object.getClass());
    if (sqlAndParams == null) {
      sqlAndParams = buildSqlAndParamsForUpdate(tableMapping);
      updateSqlCache.put(object.getClass(), sqlAndParams);
    }
    EntityWrapper ew = new EntityWrapper(object);
    return updateInternal(ew, sqlAndParams, tableMapping);
  }

  public Integer updateSpecificProperties(Object object, String... propertyNames) {
    Assert.notNull(object, "object must not be null");
    if (propertyNames.length == 0) {
      throw new IllegalArgumentException("propertyNames array must not be empty.");
    }
    for (String propName : propertyNames) {
      if (propName == null) {
        throw new IllegalArgumentException(
            "property name must not be null in argument array. " + propertyNames);
      }
    }
    TableMapping tableMapping = sjmSupport.getTableMapping(object.getClass());

    String cacheKey = getUpdateSpecificPropertiesCacheKey(object, propertyNames);
    SqlAndParams sqlAndParams = updateSpecificPropertiesSqlCache.get(cacheKey);
    if (sqlAndParams == null) {
      sqlAndParams = buildSqlAndParamsForUpdateSpecificProperties(tableMapping, propertyNames);
      updateSpecificPropertiesSqlCache.put(cacheKey, sqlAndParams);
    }
    EntityWrapper ew = new EntityWrapper(object);
    return updateInternal(ew, sqlAndParams, tableMapping);
  }

  private Integer updateInternal(
      EntityWrapper ew, SqlAndParams sqlAndParams, TableMapping tableMapping) {
    Assert.notNull(sqlAndParams, "sqlAndParams must not be null");

    for (PropertyMapping propMapping : tableMapping.getIdDetail().getIdPropertyMappings()) {
      if (ew.getPropertyValue(propMapping) == null) {
        throw new IllegalArgumentException(
            "Id should not have a null value:  %s.%s"
                .formatted(
                    tableMapping.getMappedObjType().getName(), propMapping.getPropertyName()));
      }
    }

    Set<String> parameters = sqlAndParams.getParams();
    populateAuditProperties(ew, tableMapping);
    MapSqlParameterSource mapSqlParameterSource =
        createMapSqlParameterSource(ew, tableMapping, parameters);
    int cnt = -1;
    // if object has property version the version gets incremented on update.
    // throws OptimisticLockingException when update fails.
    if (sqlAndParams.getParams().contains(INCREMENTED_VERSION)) {
      cnt =
          sjmSupport
              .getNamedParameterJdbcTemplate()
              .update(sqlAndParams.getSql(), mapSqlParameterSource);
      if (cnt == 0) {
        throw new OptimisticLockingException(
            "%s update failed due to stale data. Failed for %s = %s"
                .formatted(
                    ew.getWrappedClass().getSimpleName(),
                    tableMapping.getVersionPropertyMapping().getColumnName(),
                    ew.getPropertyValue(tableMapping.getVersionPropertyMapping())));
      }
      // update the version in object with new version
      ew.setPropertyValue(
          tableMapping.getVersionPropertyMapping(),
          mapSqlParameterSource.getValue(INCREMENTED_VERSION));
    } else {
      cnt =
          sjmSupport
              .getNamedParameterJdbcTemplate()
              .update(sqlAndParams.getSql(), mapSqlParameterSource);
    }
    if (cnt > 1) {
      throw new TooManyRowsAffectedException("Update affected %d rows".formatted(cnt));
    } else if (cnt == 0) {
      throw new NoRowsAffectedException("Update affected no rows.");
    }
    return cnt;
  }

  private void populateAuditProperties(EntityWrapper ew, TableMapping tableMapping) {
    if (tableMapping.hasAutoAssignProperties()) {
      PropertyMapping updatedByPropMapping = tableMapping.getUpdatedByPropertyMapping();
      if (updatedByPropMapping != null && sjmSupport.getRecordAuditedBySupplier() != null) {
        ew.setPropertyValue(updatedByPropMapping, sjmSupport.getRecordAuditedBySupplier().get());
      }
      PropertyMapping updatedOnPropMapping = tableMapping.getUpdatedOnPropertyMapping();
      if (updatedOnPropMapping != null && sjmSupport.getRecordAuditedOnSupplier() != null) {
        ew.setPropertyValue(updatedOnPropMapping, sjmSupport.getRecordAuditedOnSupplier().get());
      }
    }
  }

  private MapSqlParameterSource createMapSqlParameterSource(
      EntityWrapper ew, TableMapping tableMapping, Set<String> parameters) {
    MapSqlParameterSource mapSqlParameterSource = new MapSqlParameterSource();
    for (String propertyName : parameters) {
      if (propertyName.equals(INCREMENTED_VERSION)) {
        Integer incrementedVersionVal = getIncrementedVersionValue(ew, tableMapping);
        mapSqlParameterSource.addValue(INCREMENTED_VERSION, incrementedVersionVal, Types.INTEGER);
      } else {
        PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
        Object val = ew.getPropertyValue(propMapping);
        CrudHelper.addMapSqlParameterSource(mapSqlParameterSource, val, propertyName, propMapping);
      }
    }
    return mapSqlParameterSource;
  }

  private Integer getIncrementedVersionValue(EntityWrapper ew, TableMapping tableMapping) {
    Object versionVal = ew.getPropertyValue(tableMapping.getVersionPropertyMapping());
    if (versionVal == null) {
      String propertyName =
          tableMapping.getVersionPropertyMapping() != null
              ? tableMapping.getVersionPropertyMapping().getPropertyName()
              : null;
      throw new MapperException(
          "%s.%s is configured with annotation @Version. Property %s must not be null when updating."
              .formatted(ew.getWrappedClass().getSimpleName(), propertyName, propertyName));
    }
    return (Integer) versionVal + 1;
  }

  private List<String> getIgnoreProperties(TableMapping tableMapping) {
    List<String> ignoreProps = new ArrayList<>();
    ignoreProps.addAll(Arrays.asList(tableMapping.getIdDetail().getIdPropertyNames()));
    PropertyMapping createdOnPropMapping = tableMapping.getCreatedOnPropertyMapping();
    if (createdOnPropMapping != null) {
      ignoreProps.add(createdOnPropMapping.getPropertyName());
    }
    PropertyMapping createdByPropMapping = tableMapping.getCreatedByPropertyMapping();
    if (createdByPropMapping != null) {
      ignoreProps.add(createdByPropMapping.getPropertyName());
    }
    return ignoreProps;
  }

  private List<String> getAutoAssignProperties(TableMapping tableMapping) {
    List<String> list = new ArrayList<>();
    PropertyMapping updatedOnPropMapping = tableMapping.getUpdatedOnPropertyMapping();
    if (updatedOnPropMapping != null) {
      list.add(updatedOnPropMapping.getPropertyName());
    }
    PropertyMapping updatedByPropMapping = tableMapping.getUpdatedByPropertyMapping();
    if (updatedByPropMapping != null) {
      list.add(updatedByPropMapping.getPropertyName());
    }
    PropertyMapping versionPropMapping = tableMapping.getVersionPropertyMapping();
    if (versionPropMapping != null) {
      list.add(versionPropMapping.getPropertyName());
    }
    return list;
  }

  private SqlAndParams buildSqlAndParamsForUpdate(TableMapping tableMapping) {
    Assert.notNull(tableMapping, TABLE_MAPPING_MUST_NOT_BE_NULL);
    List<String> propertyList =
        Arrays.stream(tableMapping.getPropertyMappings())
            .map(pm -> pm.getPropertyName())
            .collect(Collectors.toList());
    List<String> ignoreProps = getIgnoreProperties(tableMapping);
    propertyList.removeAll(ignoreProps);
    return buildSqlAndParams(tableMapping, propertyList);
  }

  private SqlAndParams buildSqlAndParamsForUpdateSpecificProperties(
      TableMapping tableMapping, String... propertyNames) {
    Assert.notNull(tableMapping, TABLE_MAPPING_MUST_NOT_BE_NULL);
    Assert.notNull(propertyNames, "propertyNames must not be null");
    validateUpdateSpecificProperties(tableMapping, propertyNames);
    List<String> propertyList = new ArrayList<>(Arrays.asList(propertyNames));
    propertyList.addAll(getAutoAssignProperties(tableMapping));
    return buildSqlAndParams(tableMapping, propertyList);
  }

  private SqlAndParams buildSqlAndParams(TableMapping tableMapping, List<String> propertyList) {
    Assert.notNull(tableMapping, TABLE_MAPPING_MUST_NOT_BE_NULL);
    Assert.notNull(propertyList, "propertyList must not be null");
    Set<String> params = new HashSet<>();
    StringBuilder sql = new StringBuilder(256);
    sql.append("UPDATE ").append(tableMapping.fullyQualifiedTableName()).append(" SET ");
    boolean first = true;
    PropertyMapping versionPropMapping = null;
    for (String propertyName : propertyList) {
      PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
      if (!first) {
        sql.append(", ");
      } else {
        first = false;
      }
      sql.append(propMapping.getColumnName());
      sql.append(" = :");

      if (propMapping.isVersionAnnotation()) {
        sql.append(INCREMENTED_VERSION);
        params.add(INCREMENTED_VERSION);
        versionPropMapping = propMapping;
      } else {
        sql.append(propMapping.getPropertyName());
        params.add(propMapping.getPropertyName());
      }
    }
    sql.append(" WHERE ");
    String whereClause = CrudHelper.whereClauseForCompositeId(tableMapping.getIdDetail());
    sql.append(whereClause);
    params.addAll(Arrays.asList(tableMapping.getIdDetail().getIdPropertyNames()));

    if (versionPropMapping != null) {
      sql.append(" AND ")
          .append(versionPropMapping.getColumnName())
          .append(" = :")
          .append(versionPropMapping.getPropertyName());
      params.add(versionPropMapping.getPropertyName());
    }
    return new SqlAndParams(sql.toString(), params);
  }

  private void validateUpdateSpecificProperties(
      TableMapping tableMapping, String... propertyNames) {
    Set<String> set = new HashSet<>();
    for (String propertyName : propertyNames) {
      PropertyMapping propertyMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
      if (propertyMapping == null) {
        throw new IllegalArgumentException(
            "No mapping found for property '%s' in class %s"
                .formatted(propertyName, tableMapping.getMappedObjType().getName()));
      }
      if (propertyMapping.isIdAnnotation()) {
        throw new IllegalArgumentException(
            "Id property %s.%s cannot be updated using updateSpecificProperties() method."
                .formatted(tableMapping.getMappedObjType().getSimpleName(), propertyName));
      }
      if (propertyMapping.isCreatedByAnnotation()
          || propertyMapping.isCreatedOnAnnotation()
          || propertyMapping.isUpdatedByAnnotation()
          || propertyMapping.isUpdatedOnAnnotation()
          || propertyMapping.isVersionAnnotation()) {
        throw new IllegalArgumentException(
            "Auto assign property %s.%s  cannot be updated using updateSpecificProperties() method."
                .formatted(tableMapping.getMappedObjType().getSimpleName(), propertyName));
      }
      if (!set.add(propertyName)) {
        throw new IllegalArgumentException(
            "duplicate property name in argument array: " + propertyNames);
      }
    }
  }

  private String getUpdateSpecificPropertiesCacheKey(Object object, String[] propertyNames) {
    return object.getClass().getName()
        + "-"
        + String.join("-", Arrays.stream(propertyNames).sorted().toArray(String[]::new));
  }
}
