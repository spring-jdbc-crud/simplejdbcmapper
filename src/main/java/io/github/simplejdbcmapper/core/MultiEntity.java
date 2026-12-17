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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.util.Assert;

/**
 * Used for generating columns for SELECT and assembling relationships. Holds information used to
 * generate the multi-entity sql columns using {@link
 * io.github.simplejdbcmapper.core.SimpleJdbcMapper#getSqlColumns(MultiEntity)} or {@link
 * io.github.simplejdbcmapper.core.SimpleJdbcMapper#select(MultiEntity)} and for the library's
 * ResultSetExtractor {@link io.github.simplejdbcmapper.core.SimpleJdbcMapper#resultSetExtractor} to
 * process the ResultSet
 *
 * @author Antony Joseph
 */
public class MultiEntity {
  private final Map<Class<?>, String> values = new LinkedHashMap<>();

  /** Create an empty MultiEntity, with values to be added via {@code add}. */
  public MultiEntity() {}

  /**
   * Initialize an MultiEntity with values
   *
   * @param entityType The entity type
   * @param tableAlias The table alias
   */
  public MultiEntity(Class<?> entityType, String tableAlias) {
    add(entityType, tableAlias);
  }

  /**
   * Add entities for multi-entity processing.
   *
   * @param entityType The entityType
   * @param tableAlias The table alias for the entity which is used when generating the sql columns
   * @return the MultiEntity
   */
  public MultiEntity add(Class<?> entityType, String tableAlias) {
    Assert.notNull(entityType, "entityType must not be null");
    InternalUtils.validateTableAlias(tableAlias);
    checkDuplicates(entityType, tableAlias);
    this.values.put(entityType, tableAlias);
    return this;
  }

  Map<Class<?>, String> getValues() {
    if (this.values.size() < 2) {
      throw new MapperException("MultiEntity should have 2 or more entities configured.");
    }
    return Collections.unmodifiableMap(this.values);
  }

  private void checkDuplicates(Class<?> entityType, String tableAlias) {
    for (Map.Entry<Class<?>, String> entry : this.values.entrySet()) {
      if (entry.getValue().equals(tableAlias)) {
        throw new IllegalArgumentException("duplicate tableAlias " + tableAlias);
      }
      if (entry.getKey() == entityType) {
        throw new IllegalArgumentException("duplicate entityType " + entityType);
      }
    }
  }
}
