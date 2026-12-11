package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.exception.OptimisticLockingException;
import io.github.simplejdbcmapper.model.Customer;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.Part;
import io.github.simplejdbcmapper.model.Person;
import io.github.simplejdbcmapper.model.Product;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class UpdateTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  private SimpleJdbcMapperSupport sjmSupport;

  @BeforeEach
  void beforeMethod() {
    sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
  }

  @Test
  void givenAnEntityWithCompositeId_whenUpdate_thenSuccess() {
    Part part = new Part();
    part.setPartPrefix("ut-aaa-prefix");
    part.setPartNum("ut-aaa");
    part.setPartSuffix("ut-aaa-suffix");
    part.setName("ut-aaa-name");
    part.setDescription("ut-aaa-description");

    sjm.insert(part);
    part.setDescription("description updated");

    sjm.update(part);

    Part part2 =
        sjm.findByCompositeId(
            Part.class,
            Map.of(
                "partPrefix", "ut-aaa-prefix", "partNum", "ut-aaa", "partSuffix", "ut-aaa-suffix"));

    assertEquals("description updated", part2.getDescription());
  }

  @Test
  void givenAnEntityWithCompositeId_whenUpdateSpecificProperties_thenSuccess() {
    Part part = new Part();
    part.setPartPrefix("ut-bbb-prefix");
    part.setPartNum("ut-bbb");
    part.setPartSuffix("ut-bbb-suffix");
    part.setName("ut-bbb-name");
    part.setDescription("ut-bbb-description");

    sjm.insert(part);
    part.setName("name updated");

    sjm.updateSpecificProperties(part, "name");

    Part part2 =
        sjm.findByCompositeId(
            Part.class,
            Map.of(
                "partPrefix", "ut-bbb-prefix", "partNum", "ut-bbb", "partSuffix", "ut-bbb-suffix"));

    assertEquals("name updated", part2.getName());
  }

  @Test
  void givenAnEntity_whenUpdate_thenSuccess() throws Exception {
    Order order = sjm.findById(Order.class, 1l);
    LocalDateTime prevUpdatedOn = order.getUpdatedOn();

    Thread.sleep(1000); // provide interval so timestamps end up different

    order.setStatus("COMPLETE");
    sjm.update(order);

    // check if auto assigned properties have changed.
    assertEquals(2, order.getVersion());
    if (sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }

    // requery and check
    order = sjm.findById(Order.class, 1l);
    assertEquals("COMPLETE", order.getStatus());
    assertEquals(2, order.getVersion()); // version incremented
    if (sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }

    // reset status for later tests to work. Refactor
    order.setStatus("IN PROCESS");
    sjm.update(order);
  }

  @Test
  void givenAnEntityWithIdInteger_whenUpdate_thenSuccess() {
    Product product = sjm.findById(Product.class, 6);
    Product product1 = sjm.findById(Product.class, 6);
    product1.setName("xyz");
    sjm.update(product1);

    Product product2 = sjm.findById(Product.class, 6);

    assertEquals("xyz", product1.getName());
    assertTrue(product2.getVersion() > product.getVersion()); // version incremented
  }

  @Test
  void givenAnEntityWithIdString_whenUpdate_thenSuccess() {
    Person person = sjm.findById(Person.class, "person101");
    person.setLastName("new name");
    sjm.update(person);

    Person person1 = sjm.findById(Person.class, "person101");

    assertEquals("new name", person1.getLastName());
  }

  @Test
  void givenAnEntityWithVersioning_whenUpdateWithStaleVersion_thenOptimisticLockingException() {
    Order order = sjm.findById(Order.class, 2l);
    order.setVersion(order.getVersion() - 1);
    Assertions.assertThrows(
        OptimisticLockingException.class,
        () -> {
          sjm.update(order);
        });
  }

  @Test
  void givenAnEntityWithVersioning_whenUpdateWithNullVersion_thenException() {
    Order order = sjm.findById(Order.class, 2l);
    order.setVersion(null);
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              sjm.update(order);
            });

    assertTrue(exception.getMessage().contains("must not be null when updating"));
  }

  @Test
  void givenANullEntity_whenUpdate_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.update(null);
            });
    assertTrue(exception.getMessage().contains("object must not be null"));
  }

  @Test
  void givenAnEntity_whenUpdateWithNullId_thenIllegalArgumentException() {
    Customer customer = sjm.findById(Customer.class, 1);
    customer.setId(null);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.update(customer);
            });
    assertTrue(exception.getMessage().contains("Id should not have a null value"));
  }

  @Test
  void givenEntityWithNonDatabaseProperty_whenUpdate_thenSuccess() {
    Person person = sjm.findById(Person.class, "person101");
    person.setSomeNonDatabaseProperty("xyz");
    sjm.update(person);

    // requery
    Person person2 = sjm.findById(Person.class, "person101");

    assertNotNull(person2);
    assertNull(person2.getSomeNonDatabaseProperty());
  }

  @Test
  void givenAnEntity_whenUpdateSpecificPropertiesIncludesIdProperty_thenException() {
    Order order = sjm.findById(Order.class, 1l);

    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "id");
            });
    assertTrue(exception.getMessage().contains("cannot be updated"));
  }

  @Test
  void
      givenAnEntityWithAuditProperties_whenUpdateSpecificPropertiesIncludesAuditProperties_thenException() {
    Order order = sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "createdOn"); // @CreatedOn auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "createdBy"); // @CreatedBy auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "updatedOn"); // @UpdatedOn auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "updatedBy"); // @UpdatedBy auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "version"); // @Version auto assign
            });
    assertTrue(exception.getMessage().contains("cannot be updated using updateSpecificProperties"));
  }

  @Test
  void givenAnEntity_whenUpdateSpecificPropertiesWithNonExistantProperty_thenException() {
    Order order = sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "xyz");
            });
    assertTrue(exception.getMessage().contains("No mapping found for property"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              sjm.updateSpecificProperties(order, "status", null);
            });
    assertTrue(exception.getMessage().contains("must not be null"));
  }

  @Test
  void
      givenAnEntity_whenUpdateSpecificPropertiesWithArrayNullOrEmpty_thenIllegalArgumentException() {
    Order order = sjm.findById(Order.class, 1l);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order);
            });
    assertTrue(exception.getMessage().contains("propertyNames array must not be empty"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "status", null);
            });
    assertTrue(exception.getMessage().contains("property name must not be null in argument array"));
  }

  @Test
  void
      givenAnEntity_whenUpdateSpecificPropertiesWithDuplicatePropertyNames_thenIllegalArgumentException() {
    Order order = sjm.findById(Order.class, 1l);

    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.updateSpecificProperties(order, "status", "status");
            });
    assertTrue(exception.getMessage().contains("duplicate property name in argument array"));
  }

  @Test
  void givenAnEntity_whenUpdateSpecificProperties_thenSuccess() throws Exception {
    Customer customer = sjm.findById(Customer.class, 4);

    customer.setLastName("bbb");
    customer.setFirstName("aaa");
    sjm.updateSpecificProperties(customer, "lastName", "firstName");

    customer = sjm.findById(Customer.class, customer.getId());
    assertEquals("bbb", customer.getLastName());
    assertEquals("aaa", customer.getFirstName());

    Order order = new Order();
    order.setStatus("PENDING");
    sjm.insert(order);

    LocalDateTime prevUpdatedOn = order.getUpdatedOn();

    Thread.sleep(1000); // avoid timing issue.

    order.setStatus("DONE");
    sjm.updateSpecificProperties(order, "status");

    assertEquals("DONE", order.getStatus());
    // check if auto assigned properties have changed.
    assertEquals(2, order.getVersion());
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertTrue(order.getUpdatedOn().isAfter(prevUpdatedOn));
    }
    if (sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", order.getUpdatedBy());
    }
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(order.getUpdatedOn());
    }

    sjm.delete(order);
  }
}
