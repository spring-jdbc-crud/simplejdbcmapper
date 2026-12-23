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
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;

/**
 * Delete operations
 *
 * @author Antony Joseph
 */
class DeleteOperation extends AbstractCrud {
  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, String> deleteSqlCache = new SimpleCache<>();

  public DeleteOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public Integer delete(Object object) {
    Assert.notNull(object, "object must not be null");
    TableMapping tableMapping = this.sjmSupport.getTableMapping(object.getClass());
    EntityWrapper ew = new EntityWrapper(object);
    Map<String, Object> idMap = new HashMap<>();
    for (PropertyMapping propMapping : tableMapping.getIdDetail().getPropertyMappings()) {
      idMap.put(propMapping.getPropertyName(), ew.getPropertyValue(propMapping));
    }
    return deleteByIdMap(object.getClass(), idMap);
  }

  public Integer deleteById(Class<?> entityType, Object id) {
    Assert.notNull(entityType, "entityType must not be null");
    // when id is null return 0 without issuing the query
    if (id == null) {
      return 0;
    }
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    Map<String, Object> idMap;
    if (id instanceof Record recordId) {
      idMap = recordToMap(recordId);
    } else {
      idMap = Map.of(tableMapping.getIdDetail().getPropertyMappings().get(0).getPropertyName(), id);
    }
    return deleteByIdMap(entityType, idMap);
  }

  private Integer deleteByIdMap(Class<?> entityType, Map<String, Object> idMap) {
    TableMapping tableMapping = this.sjmSupport.getTableMapping(entityType);
    IdDetail idDetail = tableMapping.getIdDetail();
    validateIdMap(entityType, idMap, idDetail);
    String sql = this.deleteSqlCache.get(entityType);
    if (sql == null) {
      String whereClause =
          whereClauseForId(tableMapping.getIdDetail(), tableMapping.getQuotedIdentifier());
      sql =
          "DELETE FROM %s WHERE %s".formatted(tableMapping.fullyQualifiedTableName(), whereClause);
      this.deleteSqlCache.put(entityType, sql);
    }
    MapSqlParameterSource sqlParameters =
        createMapSqlParameterSourceForId(idMap, tableMapping.getIdDetail());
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
