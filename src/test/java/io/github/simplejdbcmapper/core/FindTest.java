package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.InsertTest.PostCompositeidWithEnumId;
import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.model.Customer;
import io.github.simplejdbcmapper.model.NoDefaultConstructor;
import io.github.simplejdbcmapper.model.NoDefaultConverterProduct;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import io.github.simplejdbcmapper.model.Part;
import io.github.simplejdbcmapper.model.PersonView;
import io.github.simplejdbcmapper.model.PostCompositeidWithEnum;
import io.github.simplejdbcmapper.model.PostMultigeneratedids;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.ProductMismatchTypeWithDb;
import io.github.simplejdbcmapper.model.StatusEnum;
import io.github.simplejdbcmapper.model.TableNameWithSpace;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FindTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  @Value("${spring.profiles.active}")
  private String profile;

  record PartId(String partNum, String partSuffix) {}

  record PartIdInvalidProperty(String ssss, String partSuffix) {}

  record PartIdOneProperty(String partNum) {}

  record PartIdTypeMismatch(String partNum, Integer partSuffix) {}

  record PostMultigeneratedidsNameListMismatch(Long id, Integer userId) {}

  record TableNameWithSpaceId(Long id, StatusEnum groupEnum) {}

  @Test
  void givenEntityWithTableAndColumnsWithSpaces_whenFindById_thenSuccess() {
    if (!"oracle".equals(this.profile)) {
      var model = new TableNameWithSpace();
      model.setGroupEnum(StatusEnum.CLOSED);
      model.setColumnNameWithSpace("some thing");
      model.setColumnNameMixedCase("other thing");
      model.setUserName("some name");

      this.sjm.insert(model);

      var model2 =
          this.sjm.findById(
              TableNameWithSpace.class, new TableNameWithSpaceId(model.getId(), StatusEnum.CLOSED));

      assertEquals("some thing", model2.getColumnNameWithSpace());
      assertEquals("other thing", model2.getColumnNameMixedCase());
      assertEquals("some name", model2.getUserName());
    }
  }

  @Test
  void givenEntityWithCompositeIdWithEnum_whenFindById_thenSuccess() {
    var post = new PostCompositeidWithEnum();
    post.setGroupEnum(StatusEnum.OPEN);

    post.setTitle("some title");
    post.setMessage("some message");

    this.sjm.insert(post);

    var id = new PostCompositeidWithEnumId(StatusEnum.OPEN, post.getId());

    var post1 = this.sjm.findById(PostCompositeidWithEnum.class, id);
    assertEquals("some title", post1.getTitle());
  }

  @Test
  void givenEntityWithCompositeId_whenFindById_thenFindSuccessfull() {
    Part part = this.sjm.findById(Part.class, new PartId("part01", "part01-suffix"));
    assertNotNull(part.getDescription());
  }

  @Test
  void givenEntityWithCompositeId_whenFindByIdInvalidProperty_thenException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findById(Part.class, new PartIdInvalidProperty("part01", "part01-suffix"));
            });
    assertTrue(exception.getMessage().contains("is not an id property"));
  }

  @Test
  void givenEntityWithCompositeId_whenFindByIdPropertyNull_thenException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findById(Part.class, new PartId(null, "part01-suffix"));
            });
    assertTrue(exception.getMessage().contains("must not be null"));
  }

  @Test
  void givenEntityWithCompositeId_whenFindByIdTypeMismatch_thenException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findById(Part.class, new PartIdTypeMismatch("part01", 1));
            });
    assertTrue(exception.getMessage().contains("Type mismatch for id property"));
  }

  @Test
  void givenEntityWithCompositeId_whenFindByIdNameListMismatch_thenException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findById(
                  PostMultigeneratedids.class, new PostMultigeneratedidsNameListMismatch(1L, 1));
            });
    assertTrue(exception.getMessage().contains("id property names count mismatch"));
  }

  @Test
  void givenId_whenFindById_thenFindSuccessfull() {
    Order order = this.sjm.findById(Order.class, 1l);

    assertNotNull(order.getId());
    assertNotNull(order.getOrderDate());
    assertNotNull(order.getCreatedBy());
    assertNotNull(order.getCreatedOn());
    assertNotNull(order.getUpdatedBy());
    assertNotNull(order.getUpdatedOn());
    assertNotNull(order.getVersion());
  }

  @Test
  void givenNullId_whenFindById_thenNullReturned() {
    var val = this.sjm.findById(Order.class, null);
    assertNull(val);
  }

  @Test
  void givenExistingDbObjId_whenFindByIdFromView_thenObjectFound() {
    PersonView pv = this.sjm.findById(PersonView.class, "person101");

    assertNotNull(pv.getPersonId());
    assertNotNull(pv.getFirstName());
    assertNotNull(pv.getLastName());
  }

  @Test
  void givenAClass_whenFindAll_thenAllRecordsFound() {
    List<Order> orders = this.sjm.findAll(Order.class);
    assertTrue(orders.size() >= 2);

    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }
  }

  @Test
  void givenAClass_whenFindAllOrderedByDifferentSortAndColumns_thenAllRecordsCorrectlySorted() {
    List<Order> orders = this.sjm.findAll(Order.class, new SortBy("status"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }

    orders = this.sjm.findAll(Order.class, new SortBy("status", "ASC"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }

    orders = this.sjm.findAll(Order.class, new SortBy("status", "DESC"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }

    orders = this.sjm.findAll(Order.class, new SortBy("status"), new SortBy("id"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }

    orders = this.sjm.findAll(Order.class, new SortBy("status"), new SortBy("id", "DESC"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }

    orders = this.sjm.findAll(Order.class, new SortBy("status", "ASC"), new SortBy("id", "DESC"));
    assertTrue(orders.size() >= 2);
    for (int idx = 0; idx < orders.size(); idx++) {
      assertNotNull(orders.get(idx).getId());
      assertNotNull(orders.get(idx).getOrderDate());
    }
  }

  @Test
  void givenANonExistantSortProperty_whenFindAll_thenThrowIllegalArgumentException() {
    SortBy sb = new SortBy("xyz");
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findAll(Order.class, sb);
            });
    assertTrue(exception.getMessage().contains("is not a mapped property for class"));
  }

  @Test
  void givenAPropertyNameAndValue_whenFindByPropertyValue_thenSuccess() {
    List<OrderLine> orderLines = this.sjm.findByPropertyValue(OrderLine.class, "orderId", 1);
    assertEquals(2, orderLines.size());
  }

  @Test
  void givenASortProperty_whenFindByPropertyValue_thenSuccess() {
    List<OrderLine> orderLines =
        this.sjm.findByPropertyValue(OrderLine.class, "orderId", 1, new SortBy("productId"));
    assertEquals(2, orderLines.size());

    orderLines =
        this.sjm.findByPropertyValue(
            OrderLine.class,
            "orderId",
            1,
            new SortBy("productId", "asc"),
            new SortBy("numOfUnits", "deSC"));
    assertEquals(2, orderLines.size());
  }

  @Test
  void givenANonExistantSortProperty_whenFindByPropertyValue_thenIllegalArgmentException() {
    SortBy sortBy = new SortBy("xyz");
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValue(Order.class, "id", 1, sortBy);
            });
    assertTrue(exception.getMessage().contains("is not a mapped property for class"));
  }

  @Test
  void givenANullPropertyName_whenFindByPropertyValue_ThenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValue(OrderLine.class, null, 1);
            });
    assertTrue(exception.getMessage().contains("propertyName must not be null"));
  }

  @Test
  void giveANullClass_whenFindByPropertyValue_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValue(null, "orderId", 1);
            });
    assertTrue(exception.getMessage().contains("entityType must not be null"));
  }

  @Test
  void givenANullPropertyValue_whenFindByPropertyValue_thenNoRecordsReturned() {
    List<Customer> list = this.sjm.findByPropertyValue(Customer.class, "firstName", null);
    assertEquals(1, list.size());
  }

  @Test
  void givenNonExistantProperty_whenFindByPropertyValue_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              this.sjm.findByPropertyValue(OrderLine.class, "x", 1);
            });
    assertTrue(exception.getMessage().contains("does not have a mapping"));
  }

  @Test
  void givenArrayOfPropertyValues_whenFindByPropertyValues_thenSuccess() {
    Integer[] orderIds = {1, 2, 3};
    List<Order> orders = this.sjm.findByPropertyValues(Order.class, "id", Arrays.asList(orderIds));
    assertEquals(3, orders.size());
  }

  @Test
  void givenDifferentSortPropertyAndDirection_whenGetPropertyValues_thenSuccess() {
    Integer[] orderIds = {1, 2, 3};
    List<Order> orders =
        this.sjm.findByPropertyValues(
            Order.class, "id", Arrays.asList(orderIds), new SortBy("id", "DESC"));
    assertEquals(3, orders.size());

    orders =
        this.sjm.findByPropertyValues(
            Order.class,
            "id",
            Arrays.asList(orderIds),
            new SortBy("id", "DESC"),
            new SortBy("status", "ASC"));
    assertEquals(3, orders.size());
  }

  @Test
  void givenNonExistantSortProperty_whenFindByPropertyValues_thenMapperException() {
    Integer[] orderIds = {1, 2, 3};
    SortBy sb1 = new SortBy("id");
    SortBy sb2 = new SortBy("xyz");
    List<Integer> list = Arrays.asList(orderIds);
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValues(Order.class, "id", list, sb1, sb2);
            });
    assertTrue(exception.getMessage().contains("is not a mapped property for class"));
  }

  @Test
  void giveNullPropertyName_whenFindByPropertyValues_thenIllegalArgumentException() {
    Set<Integer> set = new HashSet<>();
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValues(OrderLine.class, null, set);
            });
    assertTrue(exception.getMessage().contains("propertyName must not be null"));
  }

  @Test
  void givenNullForPropertyValuesArray_whenFindByPropertyValues_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              this.sjm.findByPropertyValues(OrderLine.class, "orderId", null);
            });
    assertTrue(exception.getMessage().contains("propertyValues must not be null"));
  }

  @Test
  void givenEmptyPropertyValuesArray_whenFindByPropertyValues_thenNoRecordsReturned() {
    List<OrderLine> lines =
        this.sjm.findByPropertyValues(OrderLine.class, "orderId", new ArrayList<Integer>());
    assertEquals(0, lines.size());
  }

  @Test
  void
      givenPropertyValuesArrayWhichHaveSomeNulls_whenFindByPropertyValues_thenReturnsAppropriateRecords() {
    String[] descriptions = {null, "some description", null};
    List<Product> products =
        this.sjm.findByPropertyValues(
            Product.class, "description", new HashSet<String>(Arrays.asList(descriptions)));
    assertTrue(
        products.stream().filter(e -> "some description".equals(e.getDescription())).count() > 0);
    assertTrue(products.stream().filter(e -> e.getDescription() == null).count() > 0);
  }

  @Test
  void
      givePropertyValuesArrayWithOnlyOneValueWhichIsNull_whenFindByPropertyValues_thenNoRecordsReturned() {
    String[] descriptions = {null};
    List<Product> products =
        this.sjm.findByPropertyValues(Product.class, "description", Arrays.asList(descriptions));
    assertTrue(products.size() > 0);
  }

  @Test
  void givenNonExistantPropertyName_whenFindByPropertyValues_thenMapperExeption() {
    Integer[] orderIds = {1, 2, 3};

    List<Integer> list = Arrays.asList(orderIds);
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              this.sjm.findByPropertyValues(Order.class, "x", list);
            });
    assertTrue(exception.getMessage().contains("does not have a mapping"));
  }

  @Test
  void givenNoDefaultConverterForJavaPropertyType_whenFindById_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              this.sjm.findById(NoDefaultConverterProduct.class, 1);
            });
    assertTrue(exception.getMessage().contains("Failed to convert from type"));
  }

  @Test
  void givenClassWithNoDefaultConstructor_whenGetMapping_thenMapperException() {
    Exception exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              this.sjm.findById(NoDefaultConstructor.class, 1);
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
              this.sjm.findById(ProductMismatchTypeWithDb.class, 1);
            });
    assertTrue(exception.getMessage().contains("No converter found"));
  }
}
