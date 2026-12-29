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
class UpdateOperation extends AbstractCrud {
  private static final String TABLE_MAPPING_MUST_NOT_BE_NULL = "tableMapping must not be null";
  private static final String INCREMENTED_VERSION = "[incrementedVersion]";

  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, SqlAndParams> updateSqlCache = new SimpleCache<>();
  private final SimpleCache<UpdateSpecificCacheKey, SqlAndParams> updateSpecificPropertiesSqlCache =
      new SimpleCache<>(5000);

  public UpdateOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public Integer update(Object object) {
    Assert.notNull(object, "object must not be null");
    TableMapping tableMapping = this.sjmSupport.getTableMapping(object.getClass());
    SqlAndParams sqlAndParams = this.updateSqlCache.get(object.getClass());
    if (sqlAndParams == null) {
      sqlAndParams = buildSqlAndParamsForUpdate(tableMapping);
      this.updateSqlCache.put(object.getClass(), sqlAndParams);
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
    TableMapping tableMapping = this.sjmSupport.getTableMapping(object.getClass());
    UpdateSpecificCacheKey cacheKey = getUpdateSpecificCacheKey(object, propertyNames);
    SqlAndParams sqlAndParams = this.updateSpecificPropertiesSqlCache.get(cacheKey);
    if (sqlAndParams == null) {
      sqlAndParams = buildSqlAndParamsForUpdateSpecificProperties(tableMapping, propertyNames);
      this.updateSpecificPropertiesSqlCache.put(cacheKey, sqlAndParams);
    }
    EntityWrapper ew = new EntityWrapper(object);
    return updateInternal(ew, sqlAndParams, tableMapping);
  }

  private Integer updateInternal(
      EntityWrapper ew, SqlAndParams sqlAndParams, TableMapping tableMapping) {
    Assert.notNull(sqlAndParams, "sqlAndParams must not be null");
    validateUpdateId(ew, tableMapping);
    Set<String> parameters = sqlAndParams.getParams();
    populateAuditProperties(ew, tableMapping);
    MapSqlParameterSource mapSqlParameterSource =
        createMapSqlParameterSource(ew, tableMapping, parameters);
    int cnt = -1;
    // if object has property version the version gets incremented on update.
    // throws OptimisticLockingException when update fails.
    if (sqlAndParams.getParams().contains(INCREMENTED_VERSION)) {
      cnt =
          this.sjmSupport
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
          this.sjmSupport
              .getNamedParameterJdbcTemplate()
              .update(sqlAndParams.getSql(), mapSqlParameterSource);
    }
    if (cnt > 1) {
      throw new TooManyRowsAffectedException(
          cnt
              + " rows affected. Could be the primary key @Id configuration is wrong corresponding to the database primary key."
              + " If this occured outside a transaction then the records may have already updated and committed.");
    }
    return cnt;
  }

  private void validateUpdateId(EntityWrapper ew, TableMapping tableMapping) {
    for (PropertyMapping propMapping : tableMapping.getIdDetail().getPropertyMappings()) {
      if (ew.getPropertyValue(propMapping) == null) {
        throw new IllegalArgumentException(
            "Id must not have a null value:  %s.%s"
                .formatted(
                    tableMapping.getMappedObjType().getName(), propMapping.getPropertyName()));
      }
    }
  }

  private void populateAuditProperties(EntityWrapper ew, TableMapping tableMapping) {
    if (tableMapping.hasAutoAssignProperties()) {
      PropertyMapping updatedByPropMapping = tableMapping.getUpdatedByPropertyMapping();
      if (updatedByPropMapping != null && this.sjmSupport.getRecordAuditedBySupplier() != null) {
        ew.setPropertyValue(
            updatedByPropMapping, this.sjmSupport.getRecordAuditedBySupplier().get());
      }
      PropertyMapping updatedOnPropMapping = tableMapping.getUpdatedOnPropertyMapping();
      if (updatedOnPropMapping != null && this.sjmSupport.getRecordAuditedOnSupplier() != null) {
        ew.setPropertyValue(
            updatedOnPropMapping, this.sjmSupport.getRecordAuditedOnSupplier().get());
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
        addMapSqlParameterSource(mapSqlParameterSource, val, propertyName, propMapping);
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
    ignoreProps.addAll(tableMapping.getIdDetail().getPropertyNames());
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
        tableMapping.getPropertyMappings().stream()
            .map(pm -> pm.getPropertyName())
            .collect(Collectors.toCollection(ArrayList::new));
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
    PropertyMapping versionPropMapping = null;
    int cnt = 0;
    for (String propertyName : propertyList) {
      PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
      if (cnt > 0) {
        sql.append(", ");
      }
      sql.append(propMapping.getQuotedColumnName(tableMapping.getQuotedIdentifier()));
      sql.append(" = :");
      if (propMapping.isVersionAnnotation()) {
        sql.append(INCREMENTED_VERSION);
        params.add(INCREMENTED_VERSION);
        versionPropMapping = propMapping;
      } else {
        sql.append(propMapping.getPropertyName());
        params.add(propMapping.getPropertyName());
      }
      cnt++;
    }
    sql.append(" WHERE ");
    String whereClause =
        whereClauseForId(tableMapping.getIdDetail(), tableMapping.getQuotedIdentifier());
    sql.append(whereClause);
    params.addAll(tableMapping.getIdDetail().getPropertyNames());

    if (versionPropMapping != null) {
      sql.append(" AND ")
          .append(versionPropMapping.getQuotedColumnName(tableMapping.getQuotedIdentifier()))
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

  private UpdateSpecificCacheKey getUpdateSpecificCacheKey(Object object, String[] propertyNames) {
    // property names sorted for List equals
    List<String> names =
        Arrays.stream(propertyNames).sorted().toList();
    return new UpdateSpecificCacheKey(object.getClass(), names);
  }

  record UpdateSpecificCacheKey(Class<?> clazz, List<String> propertyNames) {}
}
