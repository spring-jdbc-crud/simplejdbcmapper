package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.model.ConvertorMissingProduct;
import io.github.simplejdbcmapper.model.NoDefaultConstructor;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.PersonView;
import io.github.simplejdbcmapper.model.ProductMismatchType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FindTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenId_whenFindById_thenFindSuccessfull() {
    Order order = sjm.findById(Order.class, 1l);

    assertNotNull(order.getId());
    assertNotNull(order.getOrderDate());
    assertNotNull(order.getCreatedBy());
    assertNotNull(order.getCreatedOn());
    assertNotNull(order.getUpdatedBy());
    assertNotNull(order.getUpdatedOn());
    assertNotNull(order.getVersion());
  }

  @Test
  void givenNullId_whenFindById_thenIllegalArgumentException() {

    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              Order order = sjm.findById(Order.class, null);
            });
    assertTrue(exception.getMessage().contains("id should not be null"));
  }

  @Test
  void givenExistingDbObjId_whenFindByIdFromView_thenObjectFound() {
    PersonView pv = sjm.findById(PersonView.class, "person101");

    assertNotNull(pv.getPersonId());
    assertNotNull(pv.getFirstName());
    assertNotNull(pv.getLastName());
  }

  @Test
  void givenConvertorMissingForJavaPropertyType_whenGetMapping_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              sjm.findById(ConvertorMissingProduct.class, 1);
            });
    assertTrue(exception.getMessage().contains("Failed to convert from type"));
  }

  @Test
  void givenClassWithNoDefaultConstructor_whenGetMapping_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              sjm.findById(NoDefaultConstructor.class, 1);
            });
    assertTrue(exception.getMessage().contains("Failed to instantiate"));
  }

  @Test
  void
      givenAPropertyWhoseJavaTypeDoesNotMatchDatabaseColumnType_whenFindById_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              sjm.findById(ProductMismatchType.class, 1);
            });
    assertTrue(exception.getMessage().contains("No converter found"));
  }
}
