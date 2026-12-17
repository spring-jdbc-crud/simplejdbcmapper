package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.simplejdbcmapper.model.CompanyCatalogSchema2;
import io.github.simplejdbcmapper.model.CompanySchema2;
import io.github.simplejdbcmapper.model.CustomerCatalogSchema1;
import io.github.simplejdbcmapper.model.CustomerSchema1;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.Product;
import java.sql.Types;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TableMappingTest extends AbstractIntegrationTest {
  @Autowired private DataSource dataSource;

  @Value("${spring.profiles.active}")
  private String profile;

  @Test
  void
      givenSjmWithSchemaConfigured_whenEntityConfiguredWithNoSchema_thenTableMappingHasSjmSchema() {
    if (!profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(Order.class);
      assertEquals("schema1", tm.getSchemaName());
    }
  }

  @Test
  void
      givenSjmWithoutSchemaConfigured_whenEntityConfiguredWithSchema_thenTableMappingHasEntitySchema() {
    if (!profile.contains("mysql") && !profile.contains("oracle")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource);
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);

      TableMapping tm = sjmSupport.getTableMapping(CustomerSchema1.class);
      assertEquals("schema1", tm.getSchemaName());
    }
  }

  @Test
  void
      givenSjmWithSchemaConfigured_whenEntityConfiguredWithAnotherSchema_thenTableMappingHasEntitySchema() {
    if (!profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);

      TableMapping tm = sjmSupport.getTableMapping(CompanySchema2.class);
      assertEquals("SCHEMA2", tm.getSchemaName());
    }
  }

  @Test
  void
      givenSjmWithCatalogConfigured_whenEntityConfiguredWithNoCatalog_thenTableMappingHasSjmCatalog() {
    if (profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, null, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(Order.class);
      assertEquals("schema1", tm.getCatalogName());
    }
  }

  @Test
  void
      givenSjmWithoutCatalogConfigured_whenEntityConfiguredWithCatalog_thenTableMappingHasEntityCatalog() {
    if (profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource);
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(CustomerCatalogSchema1.class);
      assertEquals("schema1", tm.getCatalogName());
    }
  }

  @Test
  void
      givenSjmCatalogConfigured_whenEntityConfiguredWithAnotherCatalog_thenTableMappingHasEntityCatalog() {
    if (profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, null, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(CompanyCatalogSchema2.class);
      assertEquals("schema2", tm.getCatalogName());
    }
  }

  @Test
  void givenEntityWithIntegerId_whenGetTableMapping_thenIdColumnSqlTypeIsInteger() {
    if (profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, null, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(Product.class);
      assertEquals(Types.INTEGER, tm.getIdDetail().getPropertyMappings().get(0).getColumnSqlType());
    }
  }

  @Test
  void givenAnEntity_whenGettingPropertyMappingByColumnName_thenSuccessful() {
    if (profile.contains("mysql")) {
      SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, null, "schema1");
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(Product.class);
      assertNotNull(tm.getPropertyMappingByColumnName("id"));
    }
  }

  @Test
  void givenSjm_whenSjmSupportGetDataSource_thenDataSourceRetrievalSuccessful() {
    SimpleJdbcMapper sjm = new SimpleJdbcMapper(dataSource, null, "schema1");
    SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
    assertNotNull(sjmSupport.getDataSource());
  }
}
