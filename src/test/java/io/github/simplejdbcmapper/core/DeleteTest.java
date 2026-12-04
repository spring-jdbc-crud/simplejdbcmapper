package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.model.Product;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DeleteTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void GivenAnExistingObjInDb_WhenDeleteByObject_TheDeleteSuccessfull() {
    Product product = sjm.findById(Product.class, 4);
    int cnt = sjm.delete(product);
    assertEquals(1, cnt);

    Product product1 = sjm.findById(Product.class, 4);
    assertNull(product1);
  }

  @Test
  void GivenNullObj_WhenDeleting_ThenThrowsIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              sjm.delete(null);
            });
    assertTrue(exception.getMessage().contains("object must not be null"));
  }

  @Test
  void GivenAnExistingObjectsId_WhenDeletingThatObjWithId_ThenDeleteSuccessfull() {
    int cnt = sjm.deleteById(Product.class, 5);
    assertEquals(1, cnt);

    Product product1 = sjm.findById(Product.class, 5);
    assertNull(product1);
  }

  @Test
  void GiveAnNullId_WhenDeletingObjWithNullId_ThenDeleteCountIsZero() {
    int cnt = sjm.deleteById(Product.class, null);
    assertEquals(0, cnt);
  }
}
