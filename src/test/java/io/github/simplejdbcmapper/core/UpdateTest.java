package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.FindTest.TableNameWithSpaceId;
import io.github.simplejdbcmapper.core.InsertTest.PostCompositeidWithEnumId;
import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.exception.OptimisticLockingException;
import io.github.simplejdbcmapper.model.Customer;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.Part;
import io.github.simplejdbcmapper.model.Person;
import io.github.simplejdbcmapper.model.PostCompositeidWithEnum;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.StatusEnum;
import io.github.simplejdbcmapper.model.TableNameWithSpace;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class UpdateTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  @Value("${spring.profiles.active}")
  private String profile;

  private SimpleJdbcMapperSupport sjmSupport;

  record PartId(String partNum, String partSuffix) {}

  @BeforeEach
  void beforeMethod() {
    this.sjmSupport = TestUtils.getSimpleJdbcMapperSupport(this.sjm);
  }

  record TableNameWithSpaceId(Long id, StatusEnum groupEnum) {}

  @Test
  void givenEntityWithTableAndColumnsWithSpaces_whenUpdate_thenSuccess() {
    if (!"oracle".equals(this.profile)) {
      var model = new TableNameWithSpace();
      model.setGroupEnum(StatusEnum.CLOSED);
      model.setColumnNameWithSpace("some thing");
      model.setColumnNameMixedCase("other thing");
      model.setUserName("some name");

      this.sjm.insert(model);

      model.setColumnNameWithSpace("updated some thing");
      model.setColumnNameMixedCase("updated other thing");
      model.setUserName("updated some name");

      this.sjm.update(model);

      var model2 =
          this.sjm.findById(
              TableNameWithSpace.class, new TableNameWithSpaceId(model.getId(), StatusEnum.CLOSED));

      assertEquals("updated some thing", model2.getColumnNameWithSpace());
      assertEquals("updated other thing", model2.getColumnNameMixedCase());
      assertEquals("updated some name", model2.getUserName());
    }
  }

  @Test
  void givenEntityWithTableAndColumnsWithSpaces_whenUpdateSpecificProperties_thenSuccess() {
    if (!"oracle".equals(this.profile)) {
      var model = new TableNameWithSpace();
      model.setGroupEnum(StatusEnum.CLOSED);
      model.setColumnNameWithSpace("some thing");
      model.setColumnNameMixedCase("other thing");
      model.setUserName("some name");

      this.sjm.insert(model);

      model.setColumnNameWithSpace("updated some thing");
      model.setColumnNameMixedCase("updated other thing");

      this.sjm.updateSpecificProperties(model, "columnNameWithSpace", "columnNameMixedCase");

      var model2 =
          this.sjm.findById(
              TableNameWithSpace.class, new TableNameWithSpaceId(model.getId(), StatusEnum.CLOSED));

      assertEquals("updated some thing", model2.getColumnNameWithSpace());
      assertEquals("updated other thing", model2.getColumnNameMixedCase());
      assertEquals("some name", model2.getUserName());
    }
  }

  @Test
  void givenEntityWithCompositeIdWithEnum_whenUpdate_thenSuccess() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    var id = new PostCompositeidWithEnumId(StatusEnum.OPEN, post.getId());

    var post1 = this.sjm.findById(PostCompositeidWithEnum.class, id);

    post1.setTitle("updated title");

    assertEquals(1, this.sjm.update(post1));
  }

  @Test
  void givenEntityWithCompositeIdWithEnum_whenUpdateSpecificProperties_thenSuccess() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    var id = new PostCompositeidWithEnumId(StatusEnum.OPEN, post.getId());

    var post1 = this.sjm.findById(PostCompositeidWithEnum.class, id);

    post1.setMessage("updated message");

    assertEquals(1, this.sjm.updateSpecificProperties(post1, "message"));
  }

  @Test
  void givenEntityWithCompositeId_whenUpdateSpecificPropertiesIncludeIdProperties_thenException() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    var id = new PostCompositeidWithEnumId(StatusEnum.OPEN, post.getId());

    var post1 = this.sjm.findById(PostCompositeidWithEnum.class, id);

    Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> {
          this.sjm.updateSpecificProperties(post1, "groupEnum");
        });
  }

  @Test
  void givenAnEntityWithCompositeId_whenUpdate_thenSuccess() {
    Part part = new Part();
    part.setPartNum("ut-aaa");
    part.setPartSuffix("ut-aaa-suffix");
    part.setName("ut-aaa-name");
    part.setDescription("ut-aaa-description");

    this.sjm.insert(part);
    part.setDescription("description updated");

    this.sjm.update(part);

    Part part2 = this.sjm.findById(Part.class, new PartId("ut-aaa", "ut-aaa-suffix"));

    assertEquals("description updated", part2.getDescription());
  }

  @Test
  void givenAnEntityWithCompositeId_whenUpdateSpecificProperties_thenSuccess() {
    Part part = new Part();
    part.setPartNum("ut-bbb");
    part.setPartSuffix("ut-bbb-suffix");
    part.setName("ut-bbb-name");
    part.setDescription("ut-bbb-description");

    this.sjm.insert(part);
    part.setName("name updated");

    this.sjm.updateSpecificProperties(part, "name");

    Part part2 = this.sjm.findById(Part.class, new PartId("ut-bbb", "ut-bbb-suffix"));

    assertEquals("name updated", part2.getName());
  }

  @Test
  void givenAnEntity_whenUpdate_thenSuccess() throws Exception {
    Order order = this.sjm.findById(Order.class, 1l);
    LocalDateTime prevUpdatedOn = order.getUpdatedOn();

    Thread.sleep(1000); // provide interval so timestamps end up different

    order.setStatus("COMPLETE");
    this.sjm.update(order);

    // check if auto assigned properties have changed.
    assertEquals(2, order.getVersion());
    if (this.sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (this.sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }

    // requery and check
    order = this.sjm.findById(Order.class, 1l);
    assertEquals("COMPLETE", order.getStatus());
    assertEquals(2, order.getVersion()); // version incremented
    if (this.sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (this.sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }

    // reset status for later tests to work. Refactor
    order.setStatus("IN PROCESS");
    this.sjm.update(order);
  }

  @Test
  void givenAnEntityWithIdInteger_whenUpdate_thenSuccess() {
    Product product = this.sjm.findById(Product.class, 6);
    Product product1 = this.sjm.findById(Product.class, 6);
    product1.setName("xyz");
    this.sjm.update(product1);

    Product product2 = this.sjm.findById(Product.class, 6);

    assertEquals("xyz", product1.getName());
    assertTrue(product2.getVersion() > product.getVersion()); // version incremented
  }

  @Test
  void givenAnEntityWithIdString_whenUpdate_thenSuccess() {
    Person person = this.sjm.findById(Person.class, "person101");
    person.setLastName("new name");
    this.sjm.update(person);

    Person person1 = this.sjm.findById(Person.class, "person101");

    assertEquals("new name", person1.getLastName());
  }

  @Test
  void givenAnEntityWithVersioning_whenUpdateWithStaleVersion_thenOptimisticLockingException() {
    Order order = this.sjm.findById(Order.class, 2l);
    order.setVersion(order.getVersion() - 1);
    Assertions.assertThrows(
        OptimisticLockingException.class,
        () -> {
          this.sjm.update(order);
        });
  }

  @Test
  void givenAnEntityWithVersioning_whenUpdateWithNullVersion_thenException() {
    Order order = this.sjm.findById(Order.class, 2l);
    order.setVersion(null);
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              this.sjm.update(order);
            });

    assertTrue(exception.getMessage().contains("must not be null when updating"));
  }

  @Test
  void givenANullEntity_whenUpdate_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.update(null);
            });
    assertTrue(exception.getMessage().contains("object must not be null"));
  }

  @Test
  void givenAnEntity_whenUpdateWithNullId_thenIllegalArgumentException() {
    Customer customer = this.sjm.findById(Customer.class, 1);
    customer.setId(null);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.update(customer);
            });
    assertTrue(exception.getMessage().contains("Id must not have a null value"));
  }

  @Test
  void givenEntityWithNonDatabaseProperty_whenUpdate_thenSuccess() {
    Person person = this.sjm.findById(Person.class, "person101");
    person.setSomeNonDatabaseProperty("xyz");
    this.sjm.update(person);

    // requery
    Person person2 = this.sjm.findById(Person.class, "person101");

    assertNotNull(person2);
    assertNull(person2.getSomeNonDatabaseProperty());
  }

  @Test
  void givenAnEntity_whenUpdateSpecificPropertiesIncludesIdProperty_thenException() {
    Order order = this.sjm.findById(Order.class, 1l);

    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "id");
            });
    assertTrue(exception.getMessage().contains("cannot be updated"));
  }

  @Test
  void
      givenAnEntityWithAuditProperties_whenUpdateSpecificPropertiesIncludesAuditProperties_thenException() {
    Order order = this.sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "createdOn"); // @CreatedOn auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "createdBy"); // @CreatedBy auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "updatedOn"); // @UpdatedOn auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "updatedBy"); // @UpdatedBy auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "version"); // @Version auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));
  }

  @Test
  void givenAnEntity_whenUpdateSpecificPropertiesWithNonExistantProperty_thenException() {
    Order order = this.sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "xyz");
            });
    assertTrue(exception.getMessage().contains("No mapping found for property"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "status", null);
            });
    assertTrue(exception.getMessage().contains("must not be null"));
  }

  @Test
  void
      givenAnEntity_whenUpdateSpecificPropertiesWithArrayNullOrEmpty_thenIllegalArgumentException() {
    Order order = this.sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order);
            });
    assertTrue(exception.getMessage().contains("propertyNames array must not be empty"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "status", null);
            });
    assertTrue(exception.getMessage().contains("property name must not be null in argument array"));
  }

  @Test
  void
      givenAnEntity_whenUpdateSpecificPropertiesWithDuplicatePropertyNames_thenIllegalArgumentException() {
    Order order = this.sjm.findById(Order.class, 1l);

    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.updateSpecificProperties(order, "status", "status");
            });
    assertTrue(exception.getMessage().contains("duplicate property name in argument array"));
  }

  @Test
  void givenAnEntity_whenUpdateSpecificProperties_thenSuccess() throws Exception {
    Customer customer = this.sjm.findById(Customer.class, 4);

    customer.setLastName("bbb");
    customer.setFirstName("aaa");
    this.sjm.updateSpecificProperties(customer, "lastName", "firstName");

    customer = this.sjm.findById(Customer.class, customer.getId());
    assertEquals("bbb", customer.getLastName());
    assertEquals("aaa", customer.getFirstName());

    Order order = new Order();
    order.setStatus("PENDING");
    this.sjm.insert(order);

    LocalDateTime prevUpdatedOn = order.getUpdatedOn();

    Thread.sleep(1000); // avoid timing issue.

    order.setStatus("DONE");
    this.sjm.updateSpecificProperties(order, "status");

    assertEquals("DONE", order.getStatus());
    // check if auto assigned properties have changed.
    assertEquals(2, order.getVersion());
    if (this.sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }
    if (this.sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (this.sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
    }

    this.sjm.delete(order);
  }
}
