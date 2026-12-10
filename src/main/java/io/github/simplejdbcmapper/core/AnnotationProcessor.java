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

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.ColumnConstants;
import io.github.simplejdbcmapper.annotation.CreatedBy;
import io.github.simplejdbcmapper.annotation.CreatedOn;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.IdClass;
import io.github.simplejdbcmapper.annotation.IdType;
import io.github.simplejdbcmapper.annotation.Table;
import io.github.simplejdbcmapper.annotation.UpdatedBy;
import io.github.simplejdbcmapper.annotation.UpdatedOn;
import io.github.simplejdbcmapper.annotation.Version;
import io.github.simplejdbcmapper.exception.AnnotationException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.sql.Blob;
import java.sql.Clob;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.StringUtils;

/**
 * The annotation processor
 *
 * @author Antony Joseph
 */
class AnnotationProcessor {

  Table getTableAnnotation(Class<?> entityType) {
    Table tableAnnotation = AnnotationUtils.findAnnotation(entityType, Table.class);
    validateTableAnnotation(tableAnnotation, entityType);
    return tableAnnotation;
  }

  IdClass getIdClassAnnotation(Class<?> entityType) {
    IdClass annotation = AnnotationUtils.findAnnotation(entityType, IdClass.class);
    if (annotation != null && !annotation.value().isRecord()) {
      throw new AnnotationException("@IdClass has to be of java type Record.");
    }
    return annotation;
  }

  void processColumnAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    Column colAnnotation = AnnotationUtils.findAnnotation(field, Column.class);
    if (colAnnotation != null) {
      String propertyName = field.getName();
      String colName = colAnnotation.name();
      if (ColumnConstants.NAME_UNKNOWN.equals(colName)) {
        // default name
        colName = InternalUtils.toUnderscoreName(propertyName);
      }
      validateColumnName(colName, propertyName);
      Integer sqlType = InternalUtils.javaTypeToSqlParameterType(field.getType());
      if (colAnnotation.sqlType() != ColumnConstants.TYPE_UNKNOWN) {
        // sqlType has been configured in @Column
        sqlType = colAnnotation.sqlType();
      }

      Class<?> converterClass = null;
      if (colAnnotation.converter() != Object.class) {
        // converter has been configured in @Column
        converterClass = colAnnotation.converter();
      }

      PropertyMapping propertyMapping =
          new PropertyMapping(propertyName, field.getType(), colName, sqlType, converterClass);
      propNameToPropertyMapping.put(propertyName, propertyMapping);
    }
  }

  void processIdAnnotation(Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(Id.class, field, propNameToPropertyMapping);
  }

  void processVersionAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(Version.class, field, propNameToPropertyMapping);
  }

  void processCreatedOnAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(CreatedOn.class, field, propNameToPropertyMapping);
  }

  void processUpdatedOnAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(UpdatedOn.class, field, propNameToPropertyMapping);
  }

  void processCreatedByAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(CreatedBy.class, field, propNameToPropertyMapping);
  }

  void processUpdatedByAnnotation(
      Field field, Map<String, PropertyMapping> propNameToPropertyMapping) {
    processAnnotation(UpdatedBy.class, field, propNameToPropertyMapping);
  }

  void validateAnnotations(List<PropertyMapping> propertyMappings, Class<?> type) {
    annotationTypeCheck(propertyMappings, type);
    annotationDuplicateCheck(propertyMappings, type);
    annotationConflictCheck(propertyMappings, type);
  }

  private <T extends Annotation> void processAnnotation(
      Class<T> annotationType,
      Field field,
      Map<String, PropertyMapping> propNameToPropertyMapping) {
    Annotation annotation = AnnotationUtils.findAnnotation(field, annotationType);
    if (annotation != null) {
      String propertyName = field.getName();
      PropertyMapping propMapping = propNameToPropertyMapping.get(propertyName);
      if (propMapping == null) { // it means there is no @Column annotation for the property
        String colName = InternalUtils.toUnderscoreName(propertyName); // the default column name
        Integer sqlType = InternalUtils.javaTypeToSqlParameterType(field.getType());
        propMapping = new PropertyMapping(propertyName, field.getType(), colName, sqlType, null);
        propNameToPropertyMapping.put(propertyName, propMapping);
      }
      BeanWrapper bw = new BeanWrapperImpl(propMapping);
      // set idAnnotation, versionAnnotation, createdOnAnnotation etc on
      // PropertyMapping object
      bw.setPropertyValue(
          StringUtils.uncapitalize(annotationType.getSimpleName()) + "Annotation", true);

      if (annotationType == Id.class && ((Id) annotation).type() == IdType.AUTO_GENERATED) {
        bw.setPropertyValue("idAutoGenerated", true);
      }
    }
  }

  private void validateTableAnnotation(Table tableAnnotation, Class<?> entityType) {
    if (tableAnnotation == null) {
      throw new AnnotationException(
          "%s does not have the @Table annotation. It is required"
              .formatted(entityType.getSimpleName()));
    }
    if (!StringUtils.hasText(tableAnnotation.name())) {
      throw new AnnotationException(
          "%s - @Table annotation: table name should not be blank."
              .formatted(entityType.getSimpleName()));
    }
    if (StringUtils.containsWhitespace(tableAnnotation.name())) {
      throw new AnnotationException(
          "%s - @Table annotation: no support for table names with spaces."
              .formatted(entityType.getSimpleName()));
    }
  }

  private void validateColumnName(String colName, String propertyName) {
    if (!StringUtils.hasText(colName)) {
      throw new AnnotationException(
          "@Column annotation: column name should not be blank. property: %s"
              .formatted(propertyName));
    }
    if (StringUtils.containsWhitespace(colName)) {
      throw new AnnotationException(
          "@Column annotation: no support for column names with spaces. property: %s"
              .formatted(propertyName));
    }
  }

  private void annotationTypeCheck(List<PropertyMapping> propertyMappings, Class<?> entityType) {
    for (PropertyMapping propMapping : propertyMappings) {
      if (propMapping.getPropertyType().isPrimitive()) {
        throw new AnnotationException(
            "%s.%s is a primitive. Mapper does not support primitive types. Use the corresponding java wrapper type."
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      } else if (propMapping.getPropertyType() == Blob.class) {
        throw new AnnotationException(
            "%s.%s is of type java.sql.Blob and is not supported. Try using java type byte[] instead."
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      } else if (propMapping.getPropertyType() == Clob.class) {
        throw new AnnotationException(
            "%s.%s is of type java.sql.Clob and is not supported. Try using java type String instead."
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      } else if (propMapping.isVersionAnnotation()
          && propMapping.getPropertyType() != Integer.class) {
        throw new AnnotationException(
            "@Version requires the type of property %s.%s to be Integer"
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      }
    }
  }

  private void annotationDuplicateCheck(
      List<PropertyMapping> propertyMappings, Class<?> entityType) {
    Map<Class<?>, Integer> map = new HashMap<>();
    map.put(Id.class, 0);
    map.put(Version.class, 0);
    map.put(CreatedOn.class, 0);
    map.put(CreatedBy.class, 0);
    map.put(UpdatedOn.class, 0);
    map.put(UpdatedBy.class, 0);

    for (PropertyMapping propMapping : propertyMappings) {
      for (Map.Entry<Class<?>, Integer> entry : map.entrySet()) {
        if (propMapping.hasAnnotation(entry.getKey())) {
          map.merge(entry.getKey(), 1, Integer::sum); // add 1
        }
        if (entry.getValue() > 1) {
          throw new AnnotationException(
              "%s has multiple @%s annotations"
                  .formatted(entityType.getSimpleName(), entry.getKey().getSimpleName()));
        }
      }
    }
  }

  private void annotationDuplicateIdCheck(
      List<PropertyMapping> propertyMappings, Class<?> entityType) {
    int idCnt = 0;
    for (PropertyMapping propMapping : propertyMappings) {
      if (propMapping.hasAnnotation(Id.class)) {
        if (++idCnt > 1) {
          throw new AnnotationException(
              "%s has multiple @Id annotations".formatted(entityType.getSimpleName()));
        }
      }
    }
  }

  private void annotationConflictCheck(
      List<PropertyMapping> propertyMappings, Class<?> entityType) {
    for (PropertyMapping propMapping : propertyMappings) {
      int conflictCnt = 0;
      if (propMapping.isIdAnnotation()) {
        conflictCnt++;
      }
      if (propMapping.isVersionAnnotation()) {
        conflictCnt++;
      }
      if (propMapping.isCreatedOnAnnotation()) {
        conflictCnt++;
      }
      if (propMapping.isCreatedByAnnotation()) {
        conflictCnt++;
      }
      if (propMapping.isUpdatedOnAnnotation()) {
        conflictCnt++;
      }
      if (propMapping.isUpdatedByAnnotation()) {
        conflictCnt++;
      }
      if (conflictCnt > 1) {
        throw new AnnotationException(
            "%s.%s has multiple annotations that conflict"
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      }
    }
  }

  void validateId(
      IdClass idClassAnnotation, List<PropertyMapping> propertyMappings, Class<?> entityType) {
    int idCnt = 0;
    for (PropertyMapping propMapping : propertyMappings) {
      if (propMapping.hasAnnotation(Id.class)) {
        idCnt++;
        if (propMapping.isWithConverterAttribute()) {
          throw new AnnotationException(
              "%s: @Id annotations do not support converters."
                  .formatted(entityType.getSimpleName()));
        }
        if (propMapping.getPropertyType().isEnum()) {
          throw new AnnotationException(
              "%s: @Id annotations do not support Enum.".formatted(entityType.getSimpleName()));
        }
      }
    }
    if (idCnt == 0) {
      throw new AnnotationException(
          "@Id annotation not found in class %s . It is required".formatted(entityType.getName()));
    }
    if (idClassAnnotation != null) {
      // composite id
      validateIdClassRecord(idClassAnnotation, propertyMappings, entityType);
    } else {
      if (idCnt > 1) {
        throw new AnnotationException(
            "%s has multiple @Id annotations".formatted(entityType.getSimpleName()));
      }
    }
  }

  void validateIdClassRecord(
      IdClass idClassAnnotation, List<PropertyMapping> propertyMappings, Class<?> entityType) {

    if (idClassAnnotation != null && !idClassAnnotation.value().isRecord()) {
      throw new AnnotationException(
          "%s: @IdClass has to be of java type Record.".formatted(entityType.getSimpleName()));
    }

    for (PropertyMapping propMapping : propertyMappings) {
      if (propMapping.hasAnnotation(Id.class) && propMapping.isIdAutoGenerated()) {
        throw new AnnotationException(
            "%s is configured for composite Id. For composite ids @Id annotation does not support and does not support auto generation. Property: %s"
                .formatted(entityType.getSimpleName(), propMapping.getPropertyName()));
      }
    }

    Class<?> idRecord = idClassAnnotation.value();
    RecordComponent[] components = idRecord.getRecordComponents();

    // TODO need to check record types are not primitives
    // TODO record types should match that of property.

    // Extract just the property names
    String[] recordPropertyNames =
        Arrays.stream(components).map(RecordComponent::getName).toArray(String[]::new);

    if (recordPropertyNames.length < 2) {
      throw new AnnotationException(
          "%s: @IdClass can only be used for composite ids. The Record should have multiple properties."
              .formatted(entityType.getSimpleName()));
    }

    for (int i = 0; i < recordPropertyNames.length - 1; i++) {
      if (recordPropertyNames[i].compareTo(recordPropertyNames[i + 1]) > 0) {
        throw new AnnotationException(
            "%s @IdClass: You must define the record's components in alphabetical order by their property names."
                .formatted(entityType.getSimpleName()));
      }
    }

    String[] idPropertyNames =
        propertyMappings.stream()
            .filter(e -> e.isIdAnnotation())
            .map(PropertyMapping::getPropertyName)
            .toArray(String[]::new);

    if (idPropertyNames.length < 2) {
      throw new AnnotationException(
          "%s is configured with @IdClass for a composite Id and that requires more than one @Id annotated property."
              .formatted(entityType.getSimpleName()));
    }

    Arrays.sort(idPropertyNames);

    if (Arrays.mismatch(recordPropertyNames, idPropertyNames) != -1) {
      throw new AnnotationException(
          "%s: There is a mismatch between @IdClass Record properties and the @Id annotated properties"
              .formatted(entityType.getSimpleName()));
    }
  }
}
