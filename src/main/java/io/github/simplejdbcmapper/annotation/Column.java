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
package io.github.simplejdbcmapper.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Properties that need be persisted to the database will need this annotation unless the property
 * is already annotated with one of the other annotations.
 *
 * @author Antony Joseph
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Column {
  /**
   * Returns the column name
   *
   * @return the column name
   */
  String name() default ColumnConstants.NAME_UNKNOWN;

  /**
   * Returns the sql type
   *
   * @return the column sqlType
   */
  int sqlType() default ColumnConstants.TYPE_UNKNOWN;

  /**
   * Returns custom converter class
   *
   * @return the custom converter class
   */
  Class<?> converter() default Object.class;
}
