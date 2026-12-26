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
 * Annotation to map an object to a database/view table.
 *
 * <pre>
 * This is a class level annotation and is required for models.
 * It has the following attributes
 *
 * name = "tablename"
 * schema = "schemaname"
 * catalog = "catalogname"
 * quoted = true
 *
 * {@literal @}Table(name="products")
 *  public class Product{
 *    .....
 *  }
 *
 * {@literal @}Table(name="products", schema="someSchemaName")
 *  public class Product{
 *    .....
 *  }
 *
 * {@literal @}Table(name="products", catalog="someCatalogName")
 *  public class Product{
 *    .....
 *  }
 *
 *  {@literal @}Table(name="products", schema="someSchemaName", catalog="someCatalogName")
 *  public class Product{
 *    .....
 *  }
 *
 *  {@literal @}Table(name="products", quoted=true)
 *  public class Product{
 *    .....
 *  }
 *
 * </pre>
 *
 * @author Antony Joseph
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Table {
  /**
   * Returns the table name
   *
   * @return the table name
   */
  String name();

  /**
   * Returns the catalog name
   *
   * @return the catalog name
   */
  String catalog() default "";

  /**
   * Returns the schema name
   *
   * @return the schema name
   */
  String schema() default "";

  /**
   * Returns whether quoted identifiers
   *
   * @return true/false
   */
  boolean quoted() default false;
}
