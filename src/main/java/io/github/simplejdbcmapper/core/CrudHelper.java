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
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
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

  static MapSqlParameterSource createMapSqlParameterSourceForId(Object id, IdDetail idDetail) {
    MapSqlParameterSource mapParameter = new MapSqlParameterSource();
    if (idDetail.getIdRecordClass() != null) {
      // composite id
      if (idDetail.getIdRecordClass() != id.getClass()) {
        throw new IllegalArgumentException(
            "Record type mismatch: @IdClass is %s while argument is of type %s."
                .formatted(
                    idDetail.getIdRecordClass().getSimpleName(), id.getClass().getSimpleName()));
      }
      for (PropertyMapping propMapping : idDetail.getIdPropertyMappings()) {
        Object propVal = getRecordPropertyValue(id, propMapping.getPropertyName());
        mapParameter.addValue(
            propMapping.getPropertyName(), propVal, propMapping.getColumnSqlType());
      }
    } else {
      // single column id
      PropertyMapping propMapping = idDetail.getIdPropertyMappings()[0];
      mapParameter.addValue(propMapping.getPropertyName(), id, propMapping.getColumnSqlType());
    }
    return mapParameter;
  }

  static Object getRecordPropertyValue(Object idRecord, String propertyName) {
    try {
      Method accessor = idRecord.getClass().getMethod(propertyName);
      return accessor.invoke(idRecord);
    } catch (NoSuchMethodException | SecurityException e) {
      throw new IllegalArgumentException(e);
    } catch (Exception e) {
      throw new MapperException(e);
    }
  }

  static String whereClauseForId(IdDetail idDetail) {
    int idCnt = 0;
    StringBuilder whereClause = new StringBuilder();
    for (String idPropertyName : idDetail.getIdPropertyNames()) {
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

  static Object getRecordIdInstance(Object obj, IdDetail idDetail) {
    // composite id
    PropertyMapping[] idPropertyMappings = idDetail.getIdPropertyMappings();
    Object[] args = new Object[idPropertyMappings.length];
    Class<?>[] argTypes = new Class<?>[idPropertyMappings.length];

    for (int i = 0; i < idPropertyMappings.length; i++) {
      PropertyMapping propMapping = idPropertyMappings[i];
      argTypes[i] = propMapping.getPropertyType();
      args[i] = getRecordPropertyValue(obj, propMapping.getPropertyName());
    }

    try {
      Constructor<?> constructor = idDetail.getIdRecordClass().getDeclaredConstructor(argTypes);
      constructor.trySetAccessible();
      return constructor.newInstance(args);
    } catch (Exception e) {
      throw new MapperException(e);
    }
  }

  private CrudHelper() {}
}
