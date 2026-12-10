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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;

/**
 * The find operations
 *
 * @author Antony Joseph
 */
class FindOperation {
  private static final String ENTITY_TYPE_MUST_NOT_BE_NULL = "entityType must not be null";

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
                .formatted(
                    entityType.getSimpleName()));
      }
      if(idDetail.getColumnNameByPropertyName((String)(entry.getKey())) == null) {
          throw new IllegalArgumentException(
                  "%s: property name %s is not part of composite id ."
                      .formatted(
                          entityType.getSimpleName(), entry.getKey()));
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
          CrudHelper.createMapSqlParameterSourceForCompositeId(compositeId, tableMapping.getIdDetail());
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
}
