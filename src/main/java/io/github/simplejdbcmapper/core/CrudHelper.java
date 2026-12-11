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
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.support.SqlBinaryValue;
import org.springframework.jdbc.core.support.SqlCharacterValue;

/**
 * Helper for insert/update
 *
 * @author Antony Joseph
 */
class CrudHelper {
  static void addMapSqlParameterSource(
      MapSqlParameterSource mapSqlParameterSource,
      Object val,
      String paramName,
      PropertyMapping propMapping) {
    Integer columnSqlType = propMapping.getColumnSqlType();
    if (propMapping.isStandardAttribute()) {
      mapSqlParameterSource.addValue(paramName, val, columnSqlType);
    } else if (propMapping.isEnumAttribute()) {
      assignEnumMapSqlParameterSource(mapSqlParameterSource, val, paramName, columnSqlType);
    } else if (propMapping.isBlobAttribute()) {
      assignBlobMapSqlParameterSource(mapSqlParameterSource, val, paramName, columnSqlType);
    } else if (propMapping.isClobAttribute()) {
      assignClobMapSqlParameterSource(mapSqlParameterSource, val, paramName, columnSqlType);
    } else if (propMapping.isWithConverterAttribute()) {
      assignMapSqlParameterSourceWithConverter(
          mapSqlParameterSource, val, paramName, columnSqlType, propMapping.getConverter());
    }
  }

  static void assignBlobMapSqlParameterSource(
      MapSqlParameterSource mapSqlParameterSource,
      Object val,
      String paramName,
      Integer columnSqlType) {
    if (val == null) {
      mapSqlParameterSource.addValue(paramName, null, columnSqlType);
    } else if (val instanceof byte[] byteArray) {
      mapSqlParameterSource.addValue(paramName, new SqlBinaryValue(byteArray), columnSqlType);
    } else {
      throw new MapperException(
          "%s.%s : java type has to be byte[] for a BLOB mapping. No other type is supported."
              .formatted(val.getClass().getSimpleName(), paramName));
    }
  }

  static void assignClobMapSqlParameterSource(
      MapSqlParameterSource mapSqlParameterSource,
      Object val,
      String paramName,
      Integer columnSqlType) {
    if (val == null) {
      mapSqlParameterSource.addValue(paramName, null, columnSqlType);
    } else if (val instanceof String str) {
      mapSqlParameterSource.addValue(paramName, new SqlCharacterValue(str), columnSqlType);
    } else {
      throw new MapperException(
          "%s.%s : java type has to be String for a CLOB mapping. No other type is supported"
              .formatted(val.getClass().getSimpleName(), paramName));
    }
  }

  static void assignEnumMapSqlParameterSource(
      MapSqlParameterSource mapSqlParameterSource,
      Object val,
      String paramName,
      Integer columnSqlType) {
    if (val == null) {
      mapSqlParameterSource.addValue(paramName, null, columnSqlType);
    } else {
      mapSqlParameterSource.addValue(paramName, ((Enum<?>) val).name(), columnSqlType);
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  static void assignMapSqlParameterSourceWithConverter(
      MapSqlParameterSource mapSqlParameterSource,
      Object val,
      String paramName,
      Integer columnSqlType,
      AttributeConverter converter) {
    if (val == null) {
      mapSqlParameterSource.addValue(paramName, null, columnSqlType);
    } else {
      mapSqlParameterSource.addValue(
          paramName, converter.convertToDatabaseColumn(val), columnSqlType);
    }
  }

  static MapSqlParameterSource createMapSqlParameterSourceForCompositeId(
      Object id, IdDetail idDetail) {
    MapSqlParameterSource mapParameter = new MapSqlParameterSource();
    PropertyMapping propMapping = idDetail.getPropertyMappings()[0];
    mapParameter.addValue(propMapping.getPropertyName(), id, propMapping.getColumnSqlType());
    return mapParameter;
  }

  static MapSqlParameterSource createMapSqlParameterSourceForCompositeId(
      Map<String, Object> compositeId, IdDetail idDetail) {
    MapSqlParameterSource mapParameter = new MapSqlParameterSource();
    for (PropertyMapping propMapping : idDetail.getPropertyMappings()) {
      mapParameter.addValue(
          propMapping.getPropertyName(),
          compositeId.get(propMapping.getPropertyName()),
          propMapping.getColumnSqlType());
    }
    return mapParameter;
  }

  static String whereClauseForCompositeId(IdDetail idDetail) {
    int idCnt = 0;
    StringBuilder whereClause = new StringBuilder();
    for (String idPropertyName : idDetail.getPropertyNames()) {
      if (idCnt > 0) {
        whereClause.append(" AND ");
      }
      whereClause.append(idDetail.getColumnNameByPropertyName(idPropertyName));
      whereClause.append(" = :");
      whereClause.append(idPropertyName);
      idCnt++;
    }
    return whereClause.toString();
  }

  static <T> void validateCompositeId(
      Class<T> entityType, Map<String, Object> compositeId, IdDetail idDetail) {
    if (!idDetail.isCompositeId()) {
      throw new IllegalArgumentException(
          "id of %s is not a composite Id. Use method findById()"
              .formatted(entityType.getSimpleName()));
    }
    if (compositeId.size() < 2) {
      throw new IllegalArgumentException(
          "%s: composite Id map argument should have atleast 2 entries."
              .formatted(entityType.getSimpleName()));
    }
    for (Map.Entry<String, Object> entry : compositeId.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null) {
        throw new IllegalArgumentException(
            "%s: compositeId map entries propertyName/value should not be null."
                .formatted(entityType.getSimpleName()));
      }

      if (idDetail.getColumnNameByPropertyName(entry.getKey()) == null) {
        throw new IllegalArgumentException(
            "%s: property name %s is not part of composite id."
                .formatted(entityType.getSimpleName(), entry.getKey()));
      }

      PropertyMapping propMapping = idDetail.getPropertyMappingByPropertyName(entry.getKey());
      if (propMapping.getPropertyType() != entry.getValue().getClass()) {
        throw new IllegalArgumentException(
            "%s: Type mismatch for property %s. The mapping configuration type is %s while the arg type is %s"
                .formatted(
                    entityType.getSimpleName(),
                    entry.getKey(),
                    propMapping.getPropertyType().getSimpleName(),
                    entry.getValue().getClass().getSimpleName()));
      }
    }
    List<String> compositeIdProperties = compositeId.keySet().stream().sorted().toList();
    if (!compositeIdProperties.equals(idDetail.getPropertyNames())) {
      throw new IllegalArgumentException(
          "%s: compositeId property name mismatch. Configured compositeId: %s. Argument map keys are: %s"
              .formatted(
                  entityType.getSimpleName(),
                  String.join(", ", idDetail.getPropertyNames()),
                  String.join(", ", compositeIdProperties)));
    }
  }

  private CrudHelper() {}
}
