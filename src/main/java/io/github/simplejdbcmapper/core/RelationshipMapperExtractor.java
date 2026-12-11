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
import io.github.simplejdbcmapper.relationship.RelationshipMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ResultSetExtractor;

/**
 * The extractor of query results for multiple entities
 *
 * @author Antony Joseph
 */
class RelationshipMapperExtractor implements ResultSetExtractor<RelationshipMapper> {
  private static final Logger logger = LoggerFactory.getLogger(RelationshipMapperExtractor.class);

  private final MultiEntity multiEntity;
  private final TableMappingProvider tableMappingProvider;
  private final ConversionService conversionService;

  public RelationshipMapperExtractor(
      MultiEntity multiEntity,
      TableMappingProvider tableMappingProvider,
      ConversionService conversionService) {
    this.multiEntity = multiEntity;
    this.tableMappingProvider = tableMappingProvider;
    this.conversionService = conversionService;
  }

  @SuppressWarnings("unchecked")
  @Override
  public RelationshipMapper extractData(ResultSet rs) throws SQLException, DataAccessException {
    List<EntityExtractor> entityExtractors = createEntityExtractors(multiEntity);
    int rowCnt = 1;
    while (rs.next()) {
      for (EntityExtractor entityExtractor : entityExtractors) {
        processEntityRow(rs, rowCnt, entityExtractor);
      }
      rowCnt++;
    }
    RelationshipMapper relationshipMapper = new RelationshipMapper();
    for (EntityExtractor entityExtractor : entityExtractors) {
      if (entityExtractor.idDetail.isCompositeId()) {
        relationshipMapper.addEntityResult(
            entityExtractor.entityType(),
            entityExtractor.result(),
            List.of(entityExtractor.idDetail.getIdPropertyNames()));
      } else {
        relationshipMapper.addEntityResult(
            entityExtractor.entityType(),
            entityExtractor.result(),
            entityExtractor.idDetail.getIdPropertyNames()[0]);
      }
    }
    return relationshipMapper;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private void processEntityRow(ResultSet rs, int rowCnt, EntityExtractor entityExtractor)
      throws SQLException {
    EntityRowMapper<?> rowMapper = entityExtractor.rowMapper();
    // rowMapper will always return an object
    Object obj = rowMapper.mapRow(rs, rowCnt);
    Object idVal = null;
    try {
      if (entityExtractor.idDetail.isCompositeId()) {
        List values = new ArrayList();
        for (PropertyMapping propMapping : entityExtractor.idDetail.getIdPropertyMappings()) {
          values.add(propMapping.getReadMethod().invoke(obj));
        }
        if (!values.isEmpty() && !values.contains(null)) {
          idVal = values;
        }
      } else {
        idVal = entityExtractor.idDetail.getIdPropertyMappings()[0].getReadMethod().invoke(obj);
      }
      if (idVal != null && entityExtractor.idSet().add(idVal)) {
        // unique by id
        entityExtractor.result().add(obj);
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  @SuppressWarnings("rawtypes")
  private List<EntityExtractor> createEntityExtractors(MultiEntity multiEntity) {
    int offset = 1;
    List<EntityExtractor> entityExtractors = new ArrayList<>();
    for (Map.Entry<Class<?>, String> entry : multiEntity.getEntries()) {
      Class<?> entityType = entry.getKey();
      EntityRowMapper<?> rowMapper = getEntityRowMapperInstance(entityType, offset);
      TableMapping tableMapping = tableMappingProvider.getTableMapping(entityType);

      entityExtractors.add(
          new EntityExtractor(
              entityType, rowMapper, new ArrayList(), tableMapping.getIdDetail(), new HashSet()));
      offset += tableMapping.getPropertyMappings().length;
    }
    return entityExtractors;
  }

  private <T> EntityRowMapper<T> getEntityRowMapperInstance(Class<T> entityType, int offset) {
    TableMapping tableMapping = tableMappingProvider.getTableMapping(entityType);
    EntityRowMapper<T> rowMapper = new EntityRowMapper<>(tableMapping, conversionService, offset);
    if (logger.isDebugEnabled()) {
      logger.debug("EntityRowMapper: {}", rowMapper);
    }
    return rowMapper;
  }

  @SuppressWarnings("rawtypes")
  record EntityExtractor(
      Class<?> entityType,
      EntityRowMapper<?> rowMapper,
      List result,
      IdDetail idDetail,
      Set idSet) {}
}
