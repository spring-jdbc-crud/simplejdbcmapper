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
    Class<?> recordClass = tableMapping.getIdDetail().getIdRecordClass();
    if (recordClass == null) {
      // single column id
      return deleteById(
          object.getClass(),
          ew.getPropertyValue(tableMapping.getIdDetail().getIdPropertyMappings()[0]));
    } else {
      // composite id
      Object recordInstance = CrudHelper.getRecordIdInstance(object, tableMapping.getIdDetail());
      return deleteById(object.getClass(), recordInstance);
    }
  }

  public Integer deleteById(Class<?> entityType, Object id) {
    Assert.notNull(entityType, "entityType must not be null");
    Assert.notNull(id, "id must not be null");
    TableMapping tableMapping = sjmSupport.getTableMapping(entityType);

    Class<?> idRecordClass = tableMapping.getIdDetail().getIdRecordClass();
    if (idRecordClass == null) {
      // single column id
      Class<?> propertyType =
          tableMapping.getIdDetail().getIdPropertyMappings()[0].getPropertyType();
      if (id.getClass()
          != tableMapping.getIdDetail().getIdPropertyMappings()[0].getPropertyType()) {
        throw new IllegalArgumentException(
            "%s: id is not type of %s"
                .formatted(entityType.getSimpleName(), propertyType.getSimpleName()));
      }
    } else {
      // composite id
      if (idRecordClass != id.getClass()) {
        throw new IllegalArgumentException(
            "%s: id is not type of %s"
                .formatted(entityType.getSimpleName(), idRecordClass.getSimpleName()));
      }
    }

    String sql = deleteSqlCache.get(entityType);
    if (sql == null) {
      String whereClause = CrudHelper.whereClauseForId(tableMapping.getIdDetail());
      sql =
          "DELETE FROM %s WHERE %s".formatted(tableMapping.fullyQualifiedTableName(), whereClause);

      deleteSqlCache.put(entityType, sql);
    }
    MapSqlParameterSource sqlParameters =
        CrudHelper.createMapSqlParameterSourceForId(id, tableMapping.getIdDetail());
    return sjmSupport.getNamedParameterJdbcTemplate().update(sql, sqlParameters);
  }
}
