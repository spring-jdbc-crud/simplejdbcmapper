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
import io.github.simplejdbcmapper.query.QueryFluent;
import io.github.simplejdbcmapper.query.Select;
import io.github.simplejdbcmapper.relationship.RelationshipMapper;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * Support class for SimpleJdbcMapper
 *
 * @author Antony Joseph
 */
class SimpleJdbcMapperSupport {
  private static final Logger logger = LoggerFactory.getLogger(SimpleJdbcMapperSupport.class);
  private final DataSource dataSource;
  private final String schemaName;
  private final String catalogName;
  private final JdbcTemplate jdbcTemplate;
  private final NamedParameterJdbcTemplate npJdbcTemplate;
  private final TableMappingProvider tableMappingProvider;
  private final SqlColumnsProvider sqlColumnsProvider;
  private final QuotedIdentifier quotedIdentifier;

  private JdbcClient jdbcClient;
  // Using Spring's DefaultConversionService as conversionService for
  // SimpleJdbcMapper
  private ConversionService conversionService = new DefaultConversionService();
  private Supplier<?> recordAuditedOnSupplier;
  private Supplier<?> recordAuditedBySupplier;
  private boolean conversionServiceManuallySet = false;

  /**
   * Constructor.
   *
   * @param jdbcClient The jdbcClient
   * @param schemaName database schema name.
   * @param catalogName database catalog name.
   */
  public SimpleJdbcMapperSupport(DataSource dataSource, String schemaName, String catalogName) {
    Assert.notNull(dataSource, "dataSource must not be null");
    this.dataSource = dataSource;
    this.schemaName = schemaName;
    this.catalogName = catalogName;
    this.npJdbcTemplate = new NamedParameterJdbcTemplate(dataSource);
    this.jdbcTemplate = this.npJdbcTemplate.getJdbcTemplate();
    this.jdbcClient = JdbcClient.create(this.npJdbcTemplate, this.conversionService);

    this.quotedIdentifier = getQuotedIdentifierFromDbMetaData();
    this.tableMappingProvider =
        new TableMappingProvider(schemaName, catalogName, this.quotedIdentifier);
    this.sqlColumnsProvider = new SqlColumnsProvider(this.tableMappingProvider);
  }

  public DataSource getDataSource() {
    return this.dataSource;
  }

  public JdbcClient getJdbcClient() {
    return this.jdbcClient;
  }

  public JdbcTemplate getJdbcTemplate() {
    return this.jdbcTemplate;
  }

  public NamedParameterJdbcTemplate getNamedParameterJdbcTemplate() {
    return this.npJdbcTemplate;
  }

  public <T> void setRecordAuditedBySupplier(Supplier<T> supplier) {
    if (this.tableMappingProvider.hasCacheEntries()) {
      throw new IllegalStateException(
          "setRecordAuditedBySupplier() should be invoked during configuration of SimpleJdbcMapper");
    }
    if (this.recordAuditedBySupplier == null) {
      this.recordAuditedBySupplier = supplier;
    } else {
      throw new IllegalStateException(
          "recordAuditedBySupplier was already set and cannot be changed.");
    }
  }

  public <T> void setRecordAuditedOnSupplier(Supplier<T> supplier) {
    if (this.tableMappingProvider.hasCacheEntries()) {
      throw new IllegalStateException(
          "setRecordAuditedOnSupplier() should be invoked during configuration of SimpleJdbcMapper");
    }
    if (this.recordAuditedOnSupplier == null) {
      this.recordAuditedOnSupplier = supplier;
    } else {
      throw new IllegalStateException(
          "recordAuditedOnSupplier was already set and cannot be changed.");
    }
  }

  public ConversionService getConversionService() {
    return this.conversionService;
  }

  public String getSchemaName() {
    return this.schemaName;
  }

  public String getCatalogName() {
    return this.catalogName;
  }

  public String getFullyQualifiedTableName(Class<?> entityType) {
    TableMapping tableMapping = this.tableMappingProvider.getTableMapping(entityType);
    return tableMapping.fullyQualifiedTableName();
  }

  public String getSqlColumns(Class<?> entityType) {
    return this.sqlColumnsProvider.getSqlColumns(entityType);
  }

  public String getSqlColumns(Class<?> entityType, String tableAlias) {
    return this.sqlColumnsProvider.getSqlColumns(entityType, tableAlias);
  }

  public String getSqlColumns(MultiEntity multiEntity) {
    return this.sqlColumnsProvider.getSqlColumns(multiEntity);
  }

  public QueryFluent.Query select(MultiEntity multiEntity) {
    return new Select(getSqlColumns(multiEntity));
  }

  public QueryFluent.Query select(Class<?> entityType) {
    return new Select(getSqlColumns(entityType));
  }

  public QueryFluent.Query select(Class<?> entityType, String tableAlias) {
    return new Select(getSqlColumns(entityType, tableAlias));
  }

  public <T> EntityRowMapper<T> entityRowMapper(Class<T> entityType) {
    TableMapping tableMapping = getTableMapping(entityType);
    return new EntityRowMapper<>(tableMapping, this.conversionService, 1);
  }

  public ResultSetExtractor<RelationshipMapper> resultSetExtractor(MultiEntity multiEntity) {
    return new RelationshipMapperExtractor(
        multiEntity, this.tableMappingProvider, this.conversionService);
  }

  TableMapping getTableMapping(Class<?> entityType) {
    return this.tableMappingProvider.getTableMapping(entityType);
  }

  @SuppressWarnings("rawtypes")
  Supplier getRecordAuditedBySupplier() {
    return this.recordAuditedBySupplier;
  }

  @SuppressWarnings("rawtypes")
  Supplier getRecordAuditedOnSupplier() {
    return this.recordAuditedOnSupplier;
  }

  private QuotedIdentifier getQuotedIdentifierFromDbMetaData() {
    try {
      DatabaseMetaData databaseMetaData = InternalUtils.getDatabaseMetaData(this.dataSource);
      String quoteString = databaseMetaData.getIdentifierQuoteString();
      if (!StringUtils.hasText(quoteString)) {
        logger.warn(
            "DatabaseMetaData.getIdentifierQuoteString() returned blank. Proceeding with no quotes");
        quoteString = "";
      }
      QuotedIdentifier qIdentifier =
          new QuotedIdentifier(quoteString, databaseMetaData.storesUpperCaseIdentifiers(), false);
      logger.info("Initial quoted identifier information: {}", qIdentifier);
      return qIdentifier;
    } catch (SQLException e) {
      throw new MapperException("Failed to get quoted indentifier information", e);
    }
  }

  /**
   * @deprecated Not needed anymore. See AttributeConverter
   * @param conversionService
   */
  @Deprecated(since = "2.5.0", forRemoval = true)
  public void setConversionService(ConversionService conversionService) {
    Assert.notNull(conversionService, "conversionService must not be null");
    if (this.conversionServiceManuallySet) {
      throw new IllegalStateException("conversionService was already set and cannot be changed.");
    } else {
      this.conversionService = conversionService;
      this.jdbcClient = JdbcClient.create(this.npJdbcTemplate, conversionService);
      this.conversionServiceManuallySet = true;
    }
  }
}
