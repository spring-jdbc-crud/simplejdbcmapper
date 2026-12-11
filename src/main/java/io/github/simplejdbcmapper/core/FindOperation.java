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
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;
import org.springframework.util.ObjectUtils;

/**
 * The find operations
 *
 * @author Antony Joseph
 */
class FindOperation {
  private static final String ENTITY_TYPE_MUST_NOT_BE_NULL = "entityType must not be null";
  private static final String IS_NULL = " IS NULL";
  private static final String SELECT = "SELECT ";
  private static final String FROM = " FROM ";
  private static final String WHERE = " WHERE ";

  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, String> findByIdSqlCache = new SimpleCache<>();

  public FindOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public <T> T findById(Class<T> entityType, Object id) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    Assert.notNull(id, "id should not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    IdDetail idDetail = tableMapping.getIdDetail();
    if (idDetail.isCompositeId()) {
      throw new IllegalArgumentException(
          "%s: id is a composite id so the argument should be a map with entries of id property names and values"
              .formatted(entityType.getSimpleName()));
    }
    if (id.getClass() != idDetail.getIdPropertyMappings()[0].getPropertyType()) {
      throw new IllegalArgumentException(
          "%s: id is not type of %s"
              .formatted(
                  entityType.getSimpleName(),
                  idDetail.getIdPropertyMappings()[0].getPropertyType().getSimpleName()));
    }

    String sql = findByIdSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = CrudHelper.whereClauseForId(tableMapping.getIdDetail());
      sql =
          "SELECT %s FROM %s WHERE %s"
              .formatted(
                  sjmSupport.getSqlColumns(entityType),
                  tableMapping.fullyQualifiedTableName(),
                  whereClause);

      findByIdSqlCache.put(entityType, sql);
    }
    T obj = null;
    try {
      MapSqlParameterSource sqlParameters =
          CrudHelper.createMapSqlParameterSourceForId(id, tableMapping.getIdDetail());
      obj =
          sjmSupport
              .getNamedParameterJdbcTemplate()
              .queryForObject(sql, sqlParameters, sjmSupport.entityRowMapper(entityType));

    } catch (EmptyResultDataAccessException e) {
      // do nothing
    }
    return obj;
  }

  public <T> T findById(Class<T> entityType, Map<String, Object> compositeId) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    Assert.notNull(compositeId, "compositeId should not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    IdDetail idDetail = tableMapping.getIdDetail();
    if (!idDetail.isCompositeId()) {
      throw new IllegalArgumentException(
          "id of %s is not a composite Id so the argument should not be a map"
              .formatted(entityType.getSimpleName()));
    }

    if (compositeId.size() < 2) {
      throw new IllegalArgumentException(
          "%s: composite Id map argument should have atleast 2 entries."
              .formatted(entityType.getSimpleName()));
    }

    for (@SuppressWarnings("rawtypes") Map.Entry entry : compositeId.entrySet()) {
      if (!(entry.getKey() instanceof String)) {
        throw new IllegalArgumentException(
            "%s: compositeId map property name should be a string."
                .formatted(entityType.getSimpleName()));
      }
      if (idDetail.getColumnNameByPropertyName((String) (entry.getKey())) == null) {
        throw new IllegalArgumentException(
            "%s: property name %s is not part of composite id ."
                .formatted(entityType.getSimpleName(), entry.getKey()));
      }
    }

    String sql = findByIdSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = CrudHelper.whereClauseForId(tableMapping.getIdDetail());
      sql =
          "SELECT %s FROM %s WHERE %s"
              .formatted(
                  sjmSupport.getSqlColumns(entityType),
                  tableMapping.fullyQualifiedTableName(),
                  whereClause);

      findByIdSqlCache.put(entityType, sql);
    }
    T obj = null;
    try {
      MapSqlParameterSource sqlParameters =
          CrudHelper.createMapSqlParameterSourceForCompositeId(
              compositeId, tableMapping.getIdDetail());
      obj =
          sjmSupport
              .getNamedParameterJdbcTemplate()
              .queryForObject(sql, sqlParameters, sjmSupport.entityRowMapper(entityType));

    } catch (EmptyResultDataAccessException e) {
      // do nothing
    }
    return obj;
  }

  public <T> List<T> findAll(Class<T> entityType) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    StringBuilder sql = new StringBuilder(256);
    sql.append("SELECT ")
        .append(sjmSupport.getSqlColumns(entityType))
        .append(" FROM ")
        .append(tableMapping.fullyQualifiedTableName());
    return sjmSupport
        .getJdbcTemplate()
        .query(sql.toString(), sjmSupport.entityRowMapper(entityType));
  }

  public Map<String, String> getPropertyToColumnMappings(Class<?> entityType) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    Map<String, String> map = new LinkedHashMap<>();
    for (PropertyMapping propMapping : tableMapping.getPropertyMappings()) {
      map.put(propMapping.getPropertyName(), propMapping.getColumnName());
    }
    return map;
  }

  private Object getValue(Object obj) {
    if (obj != null && obj.getClass().isEnum()) {
      return ((Enum<?>) obj).name();
    }
    return obj;
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public <T> List<T> findAll(Class<T> entityType, SortBy... sortByArray) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    StringBuilder sql = new StringBuilder(256);
    sql.append(SELECT)
        .append(sjmSupport.getSqlColumns(entityType))
        .append(FROM)
        .append(tableMapping.fullyQualifiedTableName())
        .append(orderByClause(entityType, sortByArray, tableMapping));
    return sjmSupport
        .getJdbcTemplate()
        .query(sql.toString(), sjmSupport.entityRowMapper(entityType));
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public <T> List<T> findByPropertyValue(
      Class<T> entityType, String propertyName, Object propertyValue, SortBy... sortByArray) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    Assert.notNull(propertyName, "propertyName must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
    if (propMapping == null) {
      throw new MapperException(
          entityType.getSimpleName() + "." + propertyName + " does not have a mapping.");
    }
    StringBuilder sql = new StringBuilder(256);
    sql.append(SELECT)
        .append(sjmSupport.getSqlColumns(entityType))
        .append(FROM)
        .append(tableMapping.fullyQualifiedTableName())
        .append(WHERE);
    if (propertyValue == null) {
      sql.append(propMapping.getColumnName()).append(IS_NULL);
    } else {
      sql.append(propMapping.getColumnName()).append(" = ?");
    }
    sql.append(orderByClause(entityType, sortByArray, tableMapping));
    if (propertyValue == null) {
      return sjmSupport
          .getJdbcTemplate()
          .query(sql.toString(), sjmSupport.entityRowMapper(entityType));
    } else {
      return sjmSupport
          .getJdbcTemplate()
          .query(
              sql.toString(),
              sjmSupport.entityRowMapper(entityType),
              new SqlParameterValue(propMapping.getColumnSqlType(), getValue(propertyValue)));
    }
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public <T, U> List<T> findByPropertyValues(
      Class<T> entityType,
      String propertyName,
      Collection<U> propertyValues,
      SortBy... sortByArray) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    Assert.notNull(propertyName, "propertyName must not be null");
    Assert.notNull(propertyValues, "propertyValues must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
    if (propMapping == null) {
      throw new MapperException(
          entityType.getSimpleName() + "." + propertyName + " does not have a mapping.");
    }
    if (ObjectUtils.isEmpty(propertyValues)) {
      return new ArrayList<>();
    }
    Set<U> localPropertyValues = new LinkedHashSet<>(propertyValues);
    boolean hasNullInSet = localPropertyValues.remove(null); // need to handle nulls in the set.
    StringBuilder sql = new StringBuilder(256);
    sql.append(SELECT)
        .append(sjmSupport.getSqlColumns(entityType))
        .append(FROM)
        .append(tableMapping.fullyQualifiedTableName())
        .append(WHERE);
    if (ObjectUtils.isEmpty(localPropertyValues)) {
      sql.append(propMapping.getColumnName()).append(IS_NULL);
    } else {
      sql.append(propMapping.getColumnName()).append(" IN (:propertyValues)");
      if (hasNullInSet) {
        sql.append(" OR ").append(propMapping.getColumnName()).append(IS_NULL);
      }
    }
    sql.append(orderByClause(entityType, sortByArray, tableMapping));
    if (ObjectUtils.isEmpty(localPropertyValues)) {
      return sjmSupport
          .getJdbcTemplate()
          .query(sql.toString(), sjmSupport.entityRowMapper(entityType));
    } else {
      Set<?> values = getValues(localPropertyValues);
      MapSqlParameterSource param = new MapSqlParameterSource();
      param.addValue("propertyValues", values, propMapping.getColumnSqlType());
      return sjmSupport
          .getNamedParameterJdbcTemplate()
          .query(sql.toString(), param, sjmSupport.entityRowMapper(entityType));
    }
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public String getBeanFriendlySqlColumns(Class<?> entityType) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    StringJoiner sj = new StringJoiner(", ", " ", " ");
    for (PropertyMapping propMapping : tableMapping.getPropertyMappings()) {
      String underscorePropertyName = InternalUtils.toUnderscoreName(propMapping.getPropertyName());
      if (underscorePropertyName.equals(propMapping.getColumnName())) {
        sj.add(propMapping.getColumnName());
      } else {
        sj.add(propMapping.getColumnName() + " AS " + underscorePropertyName);
      }
    }
    return sj.toString();
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public String getBeanFriendlySqlColumns(Class<?> entityType, String tableAlias) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    InternalUtils.validateTableAlias(tableAlias);
    String tablePrefix = tableAlias + ".";
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);
    StringJoiner sj = new StringJoiner(", ", " ", " ");
    for (PropertyMapping propMapping : tableMapping.getPropertyMappings()) {
      String underscorePropertyName = InternalUtils.toUnderscoreName(propMapping.getPropertyName());
      if (underscorePropertyName.equals(propMapping.getColumnName())) {
        sj.add(tablePrefix + propMapping.getColumnName());
      } else {
        sj.add(tablePrefix + propMapping.getColumnName() + " AS " + underscorePropertyName);
      }
    }
    return sj.toString();
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  private String orderByClause(
      Class<?> entityType, SortBy[] sortByArray, TableMapping tableMapping) {
    if (sortByArray.length > 0) {
      StringBuilder clause = new StringBuilder(64);
      clause.append(" ORDER BY ");
      int cnt = 0;
      for (SortBy sortBy : sortByArray) {
        PropertyMapping propMapping =
            tableMapping.getPropertyMappingByPropertyName(sortBy.getPropertyName());
        if (propMapping == null) {
          throw new IllegalArgumentException(
              sortBy.getPropertyName()
                  + " is not a mapped property for class "
                  + entityType.getName());
        }
        if (cnt > 0) {
          clause.append(", ");
        }
        clause.append(propMapping.getColumnName()).append(" ").append(sortBy.getDirection());
        cnt++;
      }
      return clause.toString();
    } else {
      return "";
    }
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  private Set<?> getValues(Set<?> set) {
    // method gets called only if there are values in the set that are not null
    Object obj = set.iterator().next();
    if (obj != null && obj.getClass().isEnum()) {
      Set<String> values = new LinkedHashSet<>();
      for (Object val : set) {
        values.add(((Enum<?>) val).name());
      }
      return values;
    }
    return set;
  }
}
