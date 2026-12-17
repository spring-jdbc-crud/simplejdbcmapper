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

import io.github.simplejdbcmapper.exception.TooManyRowsAffectedException;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;

/**
 * Delete operations
 *
 * @author Antony Joseph
 */
class DeleteOperation extends AbstractCrud {
  private static final Logger logger = LoggerFactory.getLogger(DeleteOperation.class);

  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, String> deleteSqlCache = new SimpleCache<>();

  public DeleteOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public Integer delete(Object object) {
    Assert.notNull(object, "object must not be null");
    TableMapping tableMapping = this.sjmSupport.getTableMapping(object.getClass());
    EntityWrapper ew = new EntityWrapper(object);
    if (tableMapping.getIdDetail().isCompositeId()) {
      Map<String, Object> compositeId = new HashMap<>();
      for (PropertyMapping propMapping : tableMapping.getIdDetail().getPropertyMappings()) {
        compositeId.put(propMapping.getPropertyName(), ew.getPropertyValue(propMapping));
      }
      return deleteByCompositeIdMap(object.getClass(), compositeId);
    } else {
      return deleteById(
          object.getClass(),
          ew.getPropertyValue(tableMapping.getIdDetail().getPropertyMappings().get(0)));
    }
  }

  public Integer deleteById(Class<?> entityType, Object id) {
    Assert.notNull(entityType, "entityType must not be null");
    if (id == null) {
      if (logger.isWarnEnabled()) {
        logger.warn(
            "id was null for entityType %s. No delete query was issued."
                .formatted(entityType.getSimpleName()));
      }
      return 0;
    }
    if (id instanceof Record recordId) {
      Map<String, Object> compositeId = recordToMap(recordId);
      return deleteByCompositeIdMap(entityType, compositeId);
    } else {
      return deleteByIdInternal(entityType, id);
    }
  }

  private Integer deleteByIdInternal(Class<?> entityType, Object id) {
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    String sql = this.deleteSqlCache.get(entityType);
    if (sql == null) {
      sql =
          "DELETE FROM %s WHERE %s = ?"
              .formatted(
                  tableMapping.fullyQualifiedTableName(),
                  tableMapping.getIdDetail().getPropertyMappings().get(0).getColumnName());
      this.deleteSqlCache.put(entityType, sql);
    }
    int cnt =
        this.sjmSupport
            .getJdbcTemplate()
            .update(
                sql,
                new SqlParameterValue(
                    tableMapping.getIdDetail().getPropertyMappings().get(0).getColumnSqlType(),
                    id));

    if (cnt > 1) {
      throw new TooManyRowsAffectedException(
          cnt
              + " rows affected. Could be the primary key @Id configuration is wrong corresponding to the database primary key."
              + " If this occured outside a transaction then the records may have already deleted and committed.");
    }
    return cnt;
  }

  private Integer deleteByCompositeIdMap(Class<?> entityType, Map<String, Object> compositeId) {
    Assert.notNull(compositeId, "compositeId must not be null");
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    IdDetail idDetail = tableMapping.getIdDetail();
    validateCompositeIdMap(entityType, compositeId, idDetail);
    String sql = this.deleteSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = whereClauseForCompositeId(tableMapping.getIdDetail());
      sql =
          "DELETE FROM %s WHERE %s".formatted(tableMapping.fullyQualifiedTableName(), whereClause);
      this.deleteSqlCache.put(entityType, sql);
    }
    MapSqlParameterSource sqlParameters =
        createMapSqlParameterSourceForCompositeId(compositeId, tableMapping.getIdDetail());
    int cnt = this.sjmSupport.getNamedParameterJdbcTemplate().update(sql, sqlParameters);
    if (cnt > 1) {
      throw new TooManyRowsAffectedException(
          cnt
              + " rows affected. Could be the primary key @Id configuration is wrong corresponding to the database primary key."
              + " If this occured outside a transaction then the records may have already deleted and committed.");
    }
    return cnt;
  }
}
