package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.sql.DataSource;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.jdbc.core.BeanPropertyRowMapper;

import io.github.simplejdbcmapper.model.FullyQualifiedTableName;
import io.github.simplejdbcmapper.model.FullyQualifiedTableNameQuoted;
import io.github.simplejdbcmapper.model.NonDefaultNamingProduct;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.relationship.MethodHandleUtils;

@SpringBootTest
class SimpleJdbcMapperTest extends AbstractIntegrationTest {

  @Value("${spring.profiles.active}")
  private String profile;

  @Autowired private DataSource dataSource;

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenEntityWithNonDefaultNaming_whenUsingGetBeanFriendlySqlColumns_thenSuccess() {
    NonDefaultNamingProduct p = new NonDefaultNamingProduct();
    p.setId(9812);
    p.setProductName("test9812");
    p.setCost(10.25);
    this.sjm.insert(p);

    String sql =
        "SELECT "
            + this.sjm.getBeanFriendlySqlColumns(NonDefaultNamingProduct.class)
            + " FROM product WHERE name = ?";

    // Using JdbcClient api for the above sql
    List<NonDefaultNamingProduct> products =
        this.sjm
            .getJdbcClient()
            .sql(sql)
            .param("test9812")
            .query(NonDefaultNamingProduct.class)
            .list();

    assertEquals(1, products.size());
    assertEquals(10.25, products.get(0).getCost());
    assertEquals("test9812", products.get(0).getProductName());

    // Using JdbcTemplate api for the above sql
    List<NonDefaultNamingProduct> products2 =
        this.sjm
            .getJdbcTemplate()
            .query(
                sql, BeanPropertyRowMapper.newInstance(NonDefaultNamingProduct.class), "test9812");

    assertEquals(1, products2.size());
    assertEquals(10.25, products2.get(0).getCost());
    assertEquals("test9812", products2.get(0).getProductName());
  }

  @Test
  void
      givenEntityWithNonDefaultNaming_whenUsingGetBeanFriendlySqlColumnsWithTableAlias_thenSuccess() {
    NonDefaultNamingProduct p = new NonDefaultNamingProduct();
    p.setId(9900);
    p.setProductName("test9900");
    p.setCost(10.25);
    this.sjm.insert(p);

    String sql =
        "SELECT "
            + this.sjm.getBeanFriendlySqlColumns(NonDefaultNamingProduct.class, "t1")
            + " FROM product t1 WHERE t1.name = ?";

    // Using JdbcClient api for the above sql
    List<NonDefaultNamingProduct> products =
        this.sjm
            .getJdbcClient()
            .sql(sql)
            .param("test9900")
            .query(NonDefaultNamingProduct.class)
            .list();

    assertEquals(1, products.size());
    assertEquals(10.25, products.get(0).getCost());
    assertEquals("test9900", products.get(0).getProductName());

    // Using JdbcTemplate api for the above sql
    List<NonDefaultNamingProduct> products2 =
        this.sjm
            .getJdbcTemplate()
            .query(
                sql, BeanPropertyRowMapper.newInstance(NonDefaultNamingProduct.class), "test9900");

    assertEquals(1, products2.size());
    assertEquals(10.25, products2.get(0).getCost());
    assertEquals("test9900", products2.get(0).getProductName());
  }

  @Test
  void givenSomeInvalidValues_whenGetBeanFriendlySqlColumns_thenException() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getBeanFriendlySqlColumns(null);
        });

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getBeanFriendlySqlColumns(null, "t1");
        });
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getBeanFriendlySqlColumns(Product.class, null);
        });

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getBeanFriendlySqlColumns(Product.class, "   ");
        });
  }

  @Test
  void givenAnEntity_whenUsingGetSqlColumns_thenSuccessfull() {
    NonDefaultNamingProduct p = new NonDefaultNamingProduct();
    p.setId(5461);
    p.setProductName("test5461");
    p.setCost(10.25);
    this.sjm.insert(p);

    String sql =
        "SELECT "
            + this.sjm.getSqlColumns(NonDefaultNamingProduct.class)
            + " FROM product WHERE name = ?";

    // Using JdbcClient api for the above sql
    List<NonDefaultNamingProduct> products =
        this.sjm
            .getJdbcClient()
            .sql(sql)
            .param("test5461")
            .query(this.sjm.entityRowMapper(NonDefaultNamingProduct.class))
            .list();

    assertEquals(1, products.size());
    assertEquals(10.25, products.get(0).getCost());
    assertEquals("test5461", products.get(0).getProductName());

    // Using JdbcTemplate api for the above sql
    List<NonDefaultNamingProduct> products2 =
        this.sjm
            .getJdbcTemplate()
            .query(sql, this.sjm.entityRowMapper(NonDefaultNamingProduct.class), "test5461");

    assertEquals(1, products2.size());
    assertEquals(10.25, products2.get(0).getCost());
    assertEquals("test5461", products2.get(0).getProductName());
  }

  @Test
  void givenSomeInvalidValues_whenGetSqlColumns_thenException() {
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getSqlColumns((Class<?>) null);
        });

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getSqlColumns(null, "t1");
        });
    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getSqlColumns(Product.class, null);
        });

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.getSqlColumns(Product.class, "   ");
        });
  }

  @Test
  void givenAnEntity_whenUsingGetSqlColumnsWithAlias_thenSuccessfull() {
    NonDefaultNamingProduct p = new NonDefaultNamingProduct();
    p.setId(7190);
    p.setProductName("test7190");
    p.setCost(10.25);
    this.sjm.insert(p);

    String sql =
        "SELECT "
            + this.sjm.getSqlColumns(NonDefaultNamingProduct.class, "t1")
            + " FROM product t1 WHERE t1.name = ?";

    // Using JdbcClient api for the above sql
    List<NonDefaultNamingProduct> products =
        this.sjm
            .getJdbcClient()
            .sql(sql)
            .param("test7190")
            .query(this.sjm.entityRowMapper(NonDefaultNamingProduct.class))
            .list();

    assertEquals(1, products.size());
    assertEquals(10.25, products.get(0).getCost());
    assertEquals("test7190", products.get(0).getProductName());

    // Using JdbcTemplate api for the above sql
    List<NonDefaultNamingProduct> products2 =
        this.sjm
            .getJdbcTemplate()
            .query(sql, this.sjm.entityRowMapper(NonDefaultNamingProduct.class), "test7190");

    assertEquals(1, products2.size());
    assertEquals(10.25, products2.get(0).getCost());
    assertEquals("test7190", products2.get(0).getProductName());
  }

  @Test
  void
      givenSjmWithRecordAuditedBySupplierConfigured_whenResettingAuditedBySupplier_thenException() {
    SimpleJdbcMapper m = new SimpleJdbcMapper(this.dataSource);
    Supplier<String> supplier = () -> "tester";
    m.setRecordAuditedBySupplier(supplier);
    Assertions.assertThrows(
        IllegalStateException.class,
        () -> {
          m.setRecordAuditedBySupplier(supplier);
        });
  }

  @Test
  void givenSjm_whenIssueingAQueryAndThenSettingRecordAuditedBySupplier_thenException() {
    SimpleJdbcMapper m = new SimpleJdbcMapper(this.dataSource);
    m.findById(Product.class, 1);
    Supplier<String> supplier = () -> "tester";
    Exception ex =
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> {
              m.setRecordAuditedBySupplier(supplier);
            });

    assertTrue(
        ex.getMessage()
            .contains(
                "setRecordAuditedBySupplier() should be invoked during configuration of SimpleJdbcMapper"));
  }

  @Test
  void givenSjm_whenIssueingAqueryAndThenSettingRecordAuditedOnSupplier_thenException() {
    SimpleJdbcMapper m = new SimpleJdbcMapper(this.dataSource);
    m.findById(Product.class, 1);
    Supplier<LocalDateTime> supplier = LocalDateTime::now;
    Exception ex =
        Assertions.assertThrows(
            IllegalStateException.class,
            () -> {
              m.setRecordAuditedOnSupplier(supplier);
            });

    assertTrue(
        ex.getMessage()
            .contains(
                "setRecordAuditedOnSupplier() should be invoked during configuration of SimpleJdbcMapper"));
  }

  @Test
  void
      givenSjmWithRecordAuditedOnSupplierConfigured_whenResettingAuditedOnSupplier_thenException() {
    SimpleJdbcMapper m = new SimpleJdbcMapper(this.dataSource);
    Supplier<LocalDateTime> supplier = LocalDateTime::now;
    m.setRecordAuditedOnSupplier(supplier);
    Assertions.assertThrows(
        IllegalStateException.class,
        () -> {
          m.setRecordAuditedOnSupplier(supplier);
        });
  }

  @Test
  void givenSjmWithConversionServiceConfigured_whenResettingConversionService_thenException() {
    SimpleJdbcMapper m = new SimpleJdbcMapper(this.dataSource);
    DefaultConversionService dcs = new DefaultConversionService();
    m.setConversionService(dcs);
    Assertions.assertThrows(
        IllegalStateException.class,
        () -> {
          m.setConversionService(dcs);
        });
  }

  @Test
  void givenSjmConfiguredWithSchemaName_whenGetSchemaName_thenSchemaNameAccurate() {
    if (this.profile.contains("oracle")) {
      SimpleJdbcMapper sjm1 = new SimpleJdbcMapper(this.dataSource, "schema1");
      assertEquals("schema1", sjm1.getSchemaName());
    }
  }

  @Test
  void givenSjmConfiguredWithCatalogName_whenGetCatalogName_thenCatalogNameAccurate() {
    if (this.profile.contains("mysql")) {
      SimpleJdbcMapper sjm1 = new SimpleJdbcMapper(this.dataSource, null, "schema1");
      assertEquals("schema1", sjm1.getCatalogName());
    }
  }

  @Test
  void
      givenEntityConfiguredWithCatalogSchemaAndTable_whenGetFullyQualifiedTableName_thenFullyQualifiedNameIsAccurate() {
    assertEquals(
        "CATALOG1.SCHEMA2.company",
        this.sjm.getFullyQualifiedTableName(FullyQualifiedTableName.class));
  }

  @Test
  void
      givenEntityConfiguredWithCatalogSchemaAndTable_whenGetFullyQualifiedTableNameQuoted_thenNameIsAccurate() {
    if (!this.profile.equals("mysql")) {
      assertEquals(
          "\"CATALOG1\".\"SCHEMA2\".\"company\"",
          this.sjm.getFullyQualifiedTableName(FullyQualifiedTableNameQuoted.class));
    }
  }

  @Test
  void givenSjm_whenGetConversionService_thenAlwaysReturnsTheConversionService() {
    SimpleJdbcMapper sjm1 = new SimpleJdbcMapper(this.dataSource);
    assertNotNull(sjm1.getConversionService());
  }

  @Test
  void givenSjm_whenGetNameParameterJdbcTEmplate_thenAlwayReturnTheNamedParameterJdbcTemplate() {
    assertNotNull(this.sjm.getNamedParameterJdbcTemplate());
  }

  @Test
  void
      givenSjm_whenGetPropertyToColumnMappingsIsInvokedWithAnEntity_thenReturnsAMapWithPropertyAndDbColumnNames() {
    Map<String, String> map = this.sjm.getPropertyToColumnMappings(Product.class);
    assertEquals(10, map.size());
    assertTrue(map.containsKey("cost"));
  }

  // Commented out since this can only be run on its own and not with
  // other tests due to test ordering. Address later
  // @Test
  void givenSimpleJdbcMapper_whenSjmIsClosed_thenAllSjmReferencesAreSetToNull() {
    this.sjm.close();
    assertNull(TestUtils.getSimpleJdbcMapperSupport(this.sjm));
    assertNull(TestUtils.getFindOperation(this.sjm));
    assertNull(TestUtils.getInsertOperation(this.sjm));
    assertNull(TestUtils.getUpdateOperation(this.sjm));
    assertNull(TestUtils.getDeleteOperation(this.sjm));
    assertEquals(0, MethodHandleUtils.getCacheSize());
  }
}
