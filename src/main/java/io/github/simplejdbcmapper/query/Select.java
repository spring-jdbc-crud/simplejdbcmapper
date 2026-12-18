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
package io.github.simplejdbcmapper.query;

import org.springframework.util.StringUtils;

/**
 * Creates the SQL query
 *
 * <p>See {@link io.github.simplejdbcmapper.core.SimpleJdbcMapper#select(Class)}
 *
 * @author Antony Joseph
 * @since 2.6.0
 */
public class Select implements QueryFluent.Query, QueryFluent.Clauses {
  private final String sqlColumns;
  private String hint = "";

  /**
   * This constructor is for internal use.
   *
   * <p>Use {@link io.github.simplejdbcmapper.core.SimpleJdbcMapper#select(Class)} to get an
   * instance of this.
   *
   * @param sqlColumns The Sql columns
   */
  public Select(String sqlColumns) {
    if (!StringUtils.hasText(sqlColumns)) {
      throw new IllegalArgumentException("sqlColumns should not be empty");
    }
    this.sqlColumns = sqlColumns;
  }

  @Override
  public QueryFluent.Clauses hint(String hint) {
    if (!StringUtils.hasText(hint)) {
      throw new IllegalArgumentException("hint must not be empty");
    }
    this.hint = hint;
    return this;
  }

  @Override
  public String clauses(String clauses) {
    if (!StringUtils.hasText(clauses)) {
      throw new IllegalArgumentException("clauses must not be empty");
    }
    return """
    SELECT %s %s
    %s
    """
        .formatted(this.hint, this.sqlColumns, clauses);
  }
}
