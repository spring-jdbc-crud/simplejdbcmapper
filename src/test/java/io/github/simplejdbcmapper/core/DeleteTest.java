package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.InsertTest.PostCompositeidWithEnumId;
import io.github.simplejdbcmapper.model.Part;
import io.github.simplejdbcmapper.model.PostCompositeidWithEnum;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.StatusEnum;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DeleteTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  record PartId(String partNum, String partSuffix) {}

  record PartIdInvalidProperty(String ssss, String partSuffix) {}

  @Test
  void givenEntityWithCompositeIdWithEnum_whenDelete_thenSuccess() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    int cnt = this.sjm.delete(post);

    assertEquals(1, cnt);
  }

  @Test
  void givenEntityWithCompositeIdWithEnum_whenDeleteById_thenSuccess() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    var id = new PostCompositeidWithEnumId(StatusEnum.OPEN, post.getId());

    int cnt = this.sjm.deleteById(PostCompositeidWithEnum.class, id);

    assertEquals(1, cnt);
  }

  @Test
  void givenAnEntityWithCompositeId_whenDelete_thenDeleteSuccessfull() {
    Part part = new Part();
    part.setPartNum("dt-aaa");
    part.setPartSuffix("dt-aaa-suffix");
    part.setName("dt-aaa-name");
    part.setDescription("dt-aaa-description");

    this.sjm.insert(part);

    assertEquals(1, this.sjm.delete(part));
  }

  @Test
  void givenAnEntityWithCompositeId_whenDeleteById_thenDeleteSuccessfull() {
    Part part = new Part();
    part.setPartNum("dt-aaa");
    part.setPartSuffix("dt-aaa-suffix");
    part.setName("dt-aaa-name");
    part.setDescription("dt-aaa-description");

    this.sjm.insert(part);

    assertEquals(1, this.sjm.deleteById(Part.class, new PartId("dt-aaa", "dt-aaa-suffix")));
  }

  @Test
  void givenAnEntityWithCompositeId_whenDeleteByIdWithInvalidProperty_thenException() {
    Part part = new Part();
    part.setPartNum("dt-aaa");
    part.setPartSuffix("dt-aaa-suffix");
    part.setName("dt-aaa-name");
    part.setDescription("dt-aaa-description");

    this.sjm.insert(part);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.deleteById(Part.class, new PartIdInvalidProperty("dt-aaa", "dt-aaa-suffix"));
            });
    assertTrue(exception.getMessage().contains("is not part of composite id"));
  }

  @Test
  void givenAnExistingObjInDb_whenDeleteByObject_thenDeleteSuccessfull() {
    Product product = this.sjm.findById(Product.class, 4);
    int cnt = this.sjm.delete(product);
    assertEquals(1, cnt);

    Product product1 = this.sjm.findById(Product.class, 4);
    assertNull(product1);
  }

  @Test
  void givenNullObj_whenDeleting_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.delete(null);
            });
    assertTrue(exception.getMessage().contains("object must not be null"));
  }

  @Test
  void givenAnExistingObjectsId_whenDeletingThatObjWithId_thenDeleteSuccessfull() {
    int cnt = this.sjm.deleteById(Product.class, 5);
    assertEquals(1, cnt);

    Product product1 = this.sjm.findById(Product.class, 5);
    assertNull(product1);
  }

  @Test
  void GiveAnNullId_whenDeletingObjWithNullId_thenReturnedCountIsZero() {
    int cnt = this.sjm.deleteById(Product.class, null);
    assertEquals(0, cnt);
  }
}
