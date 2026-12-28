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

import io.github.simplejdbcmapper.annotation.Table;
import io.github.simplejdbcmapper.exception.MapperException;
import java.beans.PropertyDescriptor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * Provides the table mapping for an object.
 *
 * @author Antony Joseph
 */
class TableMappingProvider {
  private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();

  private final String schemaName;
  private final String catalogName;
  private final SimpleCache<Class<?>, TableMapping> tableMappingCache = new SimpleCache<>();
  private final AnnotationProcessor ap;
  private final QuotedIdentifier quotedIdentifier;

  public TableMappingProvider(
      String schemaName, String catalogName, QuotedIdentifier quotedIdentifier) {
    this.schemaName = schemaName;
    this.catalogName = catalogName;
    this.quotedIdentifier = quotedIdentifier;
    this.ap = new AnnotationProcessor();
  }

  TableMapping getTableMapping(Class<?> entityType) {
    Assert.notNull(entityType, "entityType must not be null");
    TableMapping tableMapping = this.tableMappingCache.get(entityType);
    if (tableMapping == null) {
      Table tableAnnotation = this.ap.getTableAnnotation(entityType);
      String tableName = tableAnnotation.name();
      String catalog = getCatalogForTable(tableAnnotation);
      String schema = getSchemaForTable(tableAnnotation);
      List<Field> fields = getAllFields(entityType);
      List<PropertyMapping> propertyMappings = getPropertyMappings(entityType, fields);
      IdDetail idDetail = new IdDetail(propertyMappings);

      QuotedIdentifier qIdentifier = this.quotedIdentifier;
      if (tableAnnotation.quoted()) {
        qIdentifier = qIdentifier.withQuotedTrue();
      }
      tableMapping =
          new TableMapping(
              entityType, tableName, schema, catalog, idDetail, qIdentifier, propertyMappings);

      this.tableMappingCache.put(entityType, tableMapping);
    }
    return tableMapping;
  }

  boolean hasCacheEntries() {
    return this.tableMappingCache.size() > 0;
  }

  private List<PropertyMapping> getPropertyMappings(Class<?> entityType, List<Field> fields) {
    // key:propertyName, value:PropertyMapping. LinkedHashMap to maintain order of
    // properties
    Map<String, PropertyMapping> propNameToPropertyMapping = new LinkedHashMap<>();
    for (Field field : fields) {
      // process column annotation always first
      this.ap.processColumnAnnotation(field, propNameToPropertyMapping);
      this.ap.processIdAnnotation(field, propNameToPropertyMapping);
      this.ap.processVersionAnnotation(field, propNameToPropertyMapping);
      this.ap.processCreatedOnAnnotation(field, propNameToPropertyMapping);
      this.ap.processUpdatedOnAnnotation(field, propNameToPropertyMapping);
      this.ap.processCreatedByAnnotation(field, propNameToPropertyMapping);
      this.ap.processUpdatedByAnnotation(field, propNameToPropertyMapping);
    }
    List<PropertyMapping> propertyMappings = new ArrayList<>(propNameToPropertyMapping.values());
    this.ap.validateAnnotations(propertyMappings, entityType);
    assignReadWriteMethodHandles(entityType, propertyMappings);
    assignResultSetProcessingType(propertyMappings);
    return propertyMappings;
  }

  private List<Field> getAllFields(Class<?> entityType) {
    List<Field> fields = new ArrayList<>();
    Class<?> clazz = entityType;
    while (clazz != null && clazz != Object.class) {
      Collections.addAll(fields, clazz.getDeclaredFields());
      clazz = clazz.getSuperclass();
    }
    // there could be duplicate fields due to super classes. Get unique fields list
    // by name
    Set<String> set = new HashSet<>();
    return fields.stream().filter(p -> set.add(p.getName())).toList();
  }

  private void assignReadWriteMethodHandles(
      Class<?> entityType, List<PropertyMapping> propertyMappings) {
    try {
      BeanWrapperImpl bw = new BeanWrapperImpl(entityType);
      for (PropertyMapping propMapping : propertyMappings) {
        PropertyDescriptor pd = bw.getPropertyDescriptor(propMapping.getPropertyName());

        Method writeMethod = pd.getWriteMethod();
        if (writeMethod == null) {
          throw new MapperException(
              "setter method was not accessible for property %s.%s  Check the method's visibility."
                  .formatted(entityType.getName(), propMapping.getPropertyName()));
        }
        MethodHandle writeMethodHandle = LOOKUP.unreflect(writeMethod);
        propMapping.setWriteMethodHandle(writeMethodHandle);

        Method readMethod = pd.getReadMethod();
        if (readMethod == null) {
          throw new MapperException(
              "getter method was not accessible for property %s.%s  Check the method's visibility."
                  .formatted(entityType.getName(), propMapping.getPropertyName()));
        }
        MethodHandle readMethodHandle = LOOKUP.unreflect(readMethod);
        propMapping.setReadMethodHandle(readMethodHandle);
      }
    } catch (Exception e) {
      throw new MapperException(e);
    }
  }

  private void assignResultSetProcessingType(List<PropertyMapping> propertyMappings) {
    for (PropertyMapping propMapping : propertyMappings) {
      ResultSetProcessingType rspType =
          ResultSetProcessingType.getResultSetProcessingType(
              propMapping.getPropertyType(), propMapping.isWithConverterAttribute());
      propMapping.setResultSetProcessingType(rspType);
    }
  }

  private String getCatalogForTable(Table tableAnnotation) {
    return StringUtils.hasText(tableAnnotation.catalog())
        ? tableAnnotation.catalog()
        : this.catalogName;
  }

  private String getSchemaForTable(Table tableAnnotation) {
    return StringUtils.hasText(tableAnnotation.schema())
        ? tableAnnotation.schema()
        : this.schemaName;
  }
}
