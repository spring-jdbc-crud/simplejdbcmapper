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
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.Assert;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;

/**
 * The table mapping for an object
 *
 * @author Antony Joseph
 */
class TableMapping {
  private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();

  private final Class<?> mappedObjType;
  private final List<PropertyMapping> propertyMappings;
  private final PropertyMapping[] propertyMappingArray;
  private final String tableName;
  private final String schemaName;
  private final String catalogName;
  private final IdDetail idDetail;
  private final QuotedIdentifier quotedIdentifier;
  private String versionPropertyName;
  private String createdOnPropertyName;
  private String createdByPropertyName;
  private String updatedOnPropertyName;
  private String updatedByPropertyName;
  private boolean autoAssignProperties = false;
  // key: column name, value: property mapping
  private final Map<String, PropertyMapping> columnNameMap;
  // key: property name, value: property mapping
  private final Map<String, PropertyMapping> propertyNameMap;

  private MethodHandle mappedObjConstructorMh;

  public TableMapping(
      Class<?> mappedObjType,
      String tableName,
      String schemaName,
      String catalogName,
      IdDetail idDetail,
      QuotedIdentifier quotedIdentifier,
      List<PropertyMapping> propertyMappings) {
    Assert.notNull(mappedObjType, "mappedObjType must not be null");
    Assert.notNull(tableName, "tableName must not be null");
    Assert.notNull(idDetail, "idDetail must not be null");
    if (ObjectUtils.isEmpty(propertyMappings)) {
      throw new IllegalArgumentException("propertyMappings cannot be null or empty");
    }
    this.mappedObjType = mappedObjType;
    this.tableName = tableName;
    this.schemaName = StringUtils.hasText(schemaName) ? schemaName : null;
    this.catalogName = StringUtils.hasText(catalogName) ? catalogName : null;
    this.idDetail = idDetail;
    this.quotedIdentifier = quotedIdentifier;

    this.columnNameMap = new HashMap<>();
    this.propertyNameMap = new HashMap<>();
    for (PropertyMapping propMapping : propertyMappings) {
      if (propMapping.isVersionAnnotation()) {
        this.versionPropertyName = propMapping.getPropertyName();
        this.autoAssignProperties = true;
      }
      if (propMapping.isCreatedOnAnnotation()) {
        this.createdOnPropertyName = propMapping.getPropertyName();
        this.autoAssignProperties = true;
      }
      if (propMapping.isCreatedByAnnotation()) {
        this.createdByPropertyName = propMapping.getPropertyName();
        this.autoAssignProperties = true;
      }
      if (propMapping.isUpdatedOnAnnotation()) {
        this.updatedOnPropertyName = propMapping.getPropertyName();
        this.autoAssignProperties = true;
      }
      if (propMapping.isUpdatedByAnnotation()) {
        this.updatedByPropertyName = propMapping.getPropertyName();
        this.autoAssignProperties = true;
      }
      this.columnNameMap.put(propMapping.getColumnName(), propMapping);
      this.propertyNameMap.put(propMapping.getPropertyName(), propMapping);
    }
    this.propertyMappings = propertyMappings;
    this.propertyMappingArray = this.propertyMappings.toArray(PropertyMapping[]::new);
    try {
      Constructor<?> constructor = mappedObjType.getDeclaredConstructor();
      this.mappedObjConstructorMh = LOOKUP.unreflectConstructor(constructor);
    } catch (Exception e) {
      throw new MapperException(e);
    }
  }

  public Class<?> getMappedObjType() {
    return this.mappedObjType;
  }

  public String getTableName() {
    return this.tableName;
  }

  public String getCatalogName() {
    return this.catalogName;
  }

  public String getSchemaName() {
    return this.schemaName;
  }

  public IdDetail getIdDetail() {
    return this.idDetail;
  }

  public List<PropertyMapping> getPropertyMappings() {
    return this.propertyMappings;
  }

  public PropertyMapping[] getPropertyMappingArray() {
    return this.propertyMappingArray;
  }

  public PropertyMapping getPropertyMappingByPropertyName(String propertyName) {
    return this.propertyNameMap.get(propertyName);
  }

  public QuotedIdentifier getQuotedIdentifier() {
    return this.quotedIdentifier;
  }

  public String fullyQualifiedTableName() {
    String fqTableName = "";
    if (StringUtils.hasText(this.catalogName)) {
      fqTableName += getQuotedName(this.catalogName) + ".";
    }
    if (StringUtils.hasText(this.schemaName)) {
      fqTableName += getQuotedName(this.schemaName) + ".";
    }
    fqTableName += getQuotedName(this.tableName);
    return fqTableName;
  }

  public PropertyMapping getVersionPropertyMapping() {
    return this.versionPropertyName != null
        ? this.propertyNameMap.get(this.versionPropertyName)
        : null;
  }

  public PropertyMapping getCreatedOnPropertyMapping() {
    return this.createdOnPropertyName != null
        ? this.propertyNameMap.get(this.createdOnPropertyName)
        : null;
  }

  public PropertyMapping getCreatedByPropertyMapping() {
    return this.createdByPropertyName != null
        ? this.propertyNameMap.get(this.createdByPropertyName)
        : null;
  }

  public PropertyMapping getUpdatedOnPropertyMapping() {
    return this.updatedOnPropertyName != null
        ? this.propertyNameMap.get(this.updatedOnPropertyName)
        : null;
  }

  public PropertyMapping getUpdatedByPropertyMapping() {
    return this.updatedByPropertyName != null
        ? this.propertyNameMap.get(this.updatedByPropertyName)
        : null;
  }

  public boolean hasAutoAssignProperties() {
    return this.autoAssignProperties;
  }

  public MethodHandle getMappedObjConstructorMh() {
    return this.mappedObjConstructorMh;
  }

  private String getQuotedName(String name) {
    if (this.quotedIdentifier.quoted()) {
      return this.quotedIdentifier.quoteString() + name + this.quotedIdentifier.quoteString();
    } else {
      return name;
    }
  }
}
