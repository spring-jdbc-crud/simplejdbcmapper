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

import java.util.HashMap;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.util.Assert;

/**
 * Delete operations
 *
 * @author Antony Joseph
 */
class DeleteOperation {
  private final SimpleJdbcMapperSupport sjmSupport;
  private final SimpleCache<Class<?>, String> deleteSqlCache = new SimpleCache<>();

  public DeleteOperation(SimpleJdbcMapperSupport sjmSupport) {
    this.sjmSupport = sjmSupport;
  }

  public Integer delete(Object object) {
    Assert.notNull(object, "object must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(object.getClass());
    EntityWrapper ew = new EntityWrapper(object);
    IdDetail idDetail = tableMapping.getIdDetail();
    if (idDetail.isCompositeId()) {
      Map<String, Object> idMap = new HashMap<>();
      for (PropertyMapping propMapping : idDetail.getIdPropertyMappings()) {
        idMap.put(propMapping.getPropertyName(), ew.getPropertyValue(propMapping));
      }
      return deleteById(object.getClass(), idMap);
    } else {
      return deleteById(
          object.getClass(),
          ew.getPropertyValue(tableMapping.getIdDetail().getIdPropertyMappings()[0]));
    }
  }

  public Integer deleteById(Class<?> entityType, Object id) {
    Assert.notNull(entityType, "entityType must not be null");
    Assert.notNull(id, "id must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);

    IdDetail idDetail = tableMapping.getIdDetail();
    if (idDetail.isCompositeId()) {
      if (!(id instanceof Map)) {
        throw new IllegalArgumentException(
            "%s: id is a composite id so the argument should be a map with with entries with  id property names and values"
                .formatted(entityType.getSimpleName()));
      }
    } else {
      if (id.getClass() != idDetail.getIdPropertyMappings()[0].getPropertyType()) {
        throw new IllegalArgumentException(
            "%s: id is not type of %s"
                .formatted(
                    entityType.getSimpleName(),
                    idDetail.getIdPropertyMappings()[0].getPropertyType().getSimpleName()));
      }
    }

    String sql = deleteSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = CrudHelper.whereClauseForCompositeId(tableMapping.getIdDetail());
      sql =
          "DELETE FROM %s WHERE %s".formatted(tableMapping.fullyQualifiedTableName(), whereClause);

      deleteSqlCache.put(entityType, sql);
    }
    MapSqlParameterSource sqlParameters =
        CrudHelper.createMapSqlParameterSourceForId(id, tableMapping.getIdDetail());
    return sjmSupport.getNamedParameterJdbcTemplate().update(sql, sqlParameters);
  }
}
