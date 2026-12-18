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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
class FindOperation extends AbstractCrud {
  private static final Logger logger = LoggerFactory.getLogger(FindOperation.class);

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
    if (id == null) {
      if (logger.isWarnEnabled()) {
        logger.warn(
            "id was null for entityType %s. No query was issued."
                .formatted(entityType.getSimpleName()));
      }
      return null;
    }
    if (id instanceof Record compositeId) {
      return findByCompositeId(entityType, compositeId);
    } else {
      return findByIdInternal(entityType, id);
    }
  }

  private <T> T findByIdInternal(Class<T> entityType, Object id) {
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    PropertyMapping idPropertyMapping = tableMapping.getIdDetail().getPropertyMappings().get(0);
    String sql = this.findByIdSqlCache.get(entityType);
    if (sql == null) {
      sql =
          "SELECT %s FROM %s WHERE %s = ?"
              .formatted(
                  this.sjmSupport.getSqlColumns(entityType),
                  tableMapping.fullyQualifiedTableName(),
                  idPropertyMapping.getColumnName());
      this.findByIdSqlCache.put(entityType, sql);
    }
    T obj = null;
    try {
      obj =
          this.sjmSupport
              .getJdbcTemplate()
              .queryForObject(
                  sql,
                  this.sjmSupport.entityRowMapper(entityType),
                  new SqlParameterValue(
                      idPropertyMapping.getColumnSqlType(), getConvertedValue(id)));
    } catch (EmptyResultDataAccessException e) {
      // do nothing
    }
    return obj;
  }

  private <T> T findByCompositeId(Class<T> entityType, Record id) {
    Map<String, Object> compositeId = recordToMap(id);
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    IdDetail idDetail = tableMapping.getIdDetail();
    validateCompositeIdMap(entityType, compositeId, idDetail);
    String sql = this.findByIdSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = whereClauseForId(tableMapping.getIdDetail());
      sql =
          "SELECT %s FROM %s WHERE %s"
              .formatted(
                  this.sjmSupport.getSqlColumns(entityType),
                  tableMapping.fullyQualifiedTableName(),
                  whereClause);
      this.findByIdSqlCache.put(entityType, sql);
    }
    T obj = null;
    try {
      MapSqlParameterSource sqlParameters =
          createMapSqlParameterSourceForCompositeId(compositeId, tableMapping.getIdDetail());
      obj =
          this.sjmSupport
              .getNamedParameterJdbcTemplate()
              .queryForObject(sql, sqlParameters, this.sjmSupport.entityRowMapper(entityType));

    } catch (EmptyResultDataAccessException e) {
      // do nothing
    }
    return obj;
  }

  public Map<String, String> getPropertyToColumnMappings(Class<?> entityType) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    Map<String, String> map = new LinkedHashMap<>();
    for (PropertyMapping propMapping : tableMapping.getPropertyMappings()) {
      map.put(propMapping.getPropertyName(), propMapping.getColumnName());
    }
    return map;
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public <T> List<T> findAll(Class<T> entityType, SortBy... sortByArray) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    StringBuilder sql = new StringBuilder(256);
    sql.append(SELECT)
        .append(this.sjmSupport.getSqlColumns(entityType))
        .append(FROM)
        .append(tableMapping.fullyQualifiedTableName())
        .append(orderByClause(entityType, sortByArray, tableMapping));
    return this.sjmSupport
        .getJdbcTemplate()
        .query(sql.toString(), this.sjmSupport.entityRowMapper(entityType));
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public <T> List<T> findByPropertyValue(
      Class<T> entityType, String propertyName, Object propertyValue, SortBy... sortByArray) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    Assert.notNull(propertyName, "propertyName must not be null");
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    PropertyMapping propMapping = tableMapping.getPropertyMappingByPropertyName(propertyName);
    if (propMapping == null) {
      throw new MapperException(
          entityType.getSimpleName() + "." + propertyName + " does not have a mapping.");
    }
    StringBuilder sql = new StringBuilder(256);
    sql.append(SELECT)
        .append(this.sjmSupport.getSqlColumns(entityType))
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
      return this.sjmSupport
          .getJdbcTemplate()
          .query(sql.toString(), this.sjmSupport.entityRowMapper(entityType));
    } else {
      return this.sjmSupport
          .getJdbcTemplate()
          .query(
              sql.toString(),
              this.sjmSupport.entityRowMapper(entityType),
              new SqlParameterValue(
                  propMapping.getColumnSqlType(), getConvertedValue(propertyValue)));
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
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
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
        .append(this.sjmSupport.getSqlColumns(entityType))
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
      return this.sjmSupport
          .getJdbcTemplate()
          .query(sql.toString(), this.sjmSupport.entityRowMapper(entityType));
    } else {
      Set<?> values = getValues(localPropertyValues);
      MapSqlParameterSource param = new MapSqlParameterSource();
      param.addValue("propertyValues", values, propMapping.getColumnSqlType());
      return this.sjmSupport
          .getNamedParameterJdbcTemplate()
          .query(sql.toString(), param, this.sjmSupport.entityRowMapper(entityType));
    }
  }

  /**
   * @deprecated
   */
  @Deprecated(since = "2.5.1", forRemoval = true)
  public String getBeanFriendlySqlColumns(Class<?> entityType) {
    Assert.notNull(entityType, ENTITY_TYPE_MUST_NOT_BE_NULL);
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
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
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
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
