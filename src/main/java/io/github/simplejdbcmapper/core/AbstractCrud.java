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
import java.lang.reflect.RecordComponent;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.support.SqlBinaryValue;
import org.springframework.jdbc.core.support.SqlCharacterValue;

/**
 * Some common methods for CRUD
 *
 * @author Antony Joseph
 */
abstract class AbstractCrud {

  void addMapSqlParameterSource(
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

  void assignBlobMapSqlParameterSource(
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

  void assignClobMapSqlParameterSource(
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

  void assignEnumMapSqlParameterSource(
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
  void assignMapSqlParameterSourceWithConverter(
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

  MapSqlParameterSource createMapSqlParameterSourceForCompositeId(
      Map<String, Object> compositeId, IdDetail idDetail) {
    MapSqlParameterSource mapParameter = new MapSqlParameterSource();
    for (PropertyMapping propMapping : idDetail.getPropertyMappings()) {
      mapParameter.addValue(
          propMapping.getPropertyName(),
          getValueForId(compositeId.get(propMapping.getPropertyName())),
          propMapping.getColumnSqlType());
    }
    return mapParameter;
  }

  String whereClauseForCompositeId(IdDetail idDetail) {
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

  Object getValueForId(Object obj) {
    if (obj != null && obj.getClass().isEnum()) {
      return ((Enum<?>) obj).name();
    }
    return obj;
  }

  // used by find and delete
  <T> void validateCompositeIdMap(
      Class<T> entityType, Map<String, Object> compositeId, IdDetail idDetail) {
    if (compositeId.size() < 2) {
      throw new IllegalArgumentException(
          "%s: composite id record should have atleast 2 entries."
              .formatted(entityType.getSimpleName()));
    }
    for (Map.Entry<String, Object> entry : compositeId.entrySet()) {
      if (entry.getValue() == null) {
        throw new IllegalArgumentException(
            "%s: composite id value for property %s must not be null."
                .formatted(entityType.getSimpleName(), entry.getKey()));
      }
      if (idDetail.getColumnNameByPropertyName(entry.getKey()) == null) {
        throw new IllegalArgumentException(
            "%s: property %s is not part of composite id."
                .formatted(entityType.getSimpleName(), entry.getKey()));
      }
      PropertyMapping propMapping = idDetail.getPropertyMappingByPropertyName(entry.getKey());
      if (propMapping.getPropertyType() != entry.getValue().getClass()) {
        throw new IllegalArgumentException(
            "%s: Type mismatch for composite id property %s. The mapping configuration type is %s while the type in Record is %s"
                .formatted(
                    entityType.getSimpleName(),
                    entry.getKey(),
                    propMapping.getPropertyType().getSimpleName(),
                    entry.getValue().getClass().getSimpleName()));
      }
    }
    List<String> compositeIdPropertyNames = compositeId.keySet().stream().sorted().toList();
    if (!compositeIdPropertyNames.equals(idDetail.getPropertyNames().stream().sorted().toList())) {
      throw new IllegalArgumentException(
          "%s: composite id property names count mismatch. Configured composite id: %s. Record properties are: %s"
              .formatted(
                  entityType.getSimpleName(),
                  String.join(", ", idDetail.getPropertyNames()),
                  String.join(", ", compositeIdPropertyNames)));
    }
  }

  Map<String, Object> recordToMap(Record rec) {
    Map<String, Object> map = new LinkedHashMap<>();
    if (rec == null) {
      return map;
    }
    for (RecordComponent component : rec.getClass().getRecordComponents()) {
      try {
        // Invokes the accessor method
        Object value = component.getAccessor().invoke(rec);
        map.put(component.getName(), value);
      } catch (ReflectiveOperationException e) {
        throw new MapperException("Failed to extract record component: " + component.getName(), e);
      }
    }
    return map;
  }
}
