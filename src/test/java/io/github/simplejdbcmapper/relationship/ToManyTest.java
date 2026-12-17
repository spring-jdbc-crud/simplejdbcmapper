package io.github.simplejdbcmapper.relationship;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.AbstractIntegrationTest;
import io.github.simplejdbcmapper.core.MultiEntity;
import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import io.github.simplejdbcmapper.exception.MapperException;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import io.github.simplejdbcmapper.model.OrderLineOrderIdInteger;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.Vehicle;
import io.github.simplejdbcmapper.model.VehiclePart;
import io.github.simplejdbcmapper.model.VehiclePartWithDifferentPropertyName;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ToManyTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenEntitiesWithCompositeIds_whenOneToManyWithQuery_thenSuccess() {
    MultiEntity multiEntity = new MultiEntity(Vehicle.class, "v").add(VehiclePart.class, "vp");
    String sql =
        """
          SELECT %s
          FROM vehicle v
          JOIN vehicle_part vp
              ON v.model = vp.model
              AND v.year = vp.year
          ORDER BY v.model, v.year
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    Relationship vehicleToManyVehiclePart =
        Relationship.type(Vehicle.class)
            .toMany(VehiclePart.class)
            .joinOn(new JoinCondition("model", "model").add("year", "year"))
            .populate("vehicleParts");

    RelationshipMapper rm =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Vehicle> list = rm.assemble(vehicleToManyVehiclePart).getList(Vehicle.class);

    assertEquals(4, list.get(0).getVehicleParts().size());
    assertEquals(2, list.get(1).getVehicleParts().size());

    assertEquals("f150", list.get(0).getModel());
    assertEquals("2026", list.get(0).getYear());
    assertEquals("ford truck", list.get(0).getDescription());
    assertEquals("mustang", list.get(1).getModel());
    assertEquals("2027", list.get(1).getYear());
    assertEquals("muscle car", list.get(1).getDescription());

    assertEquals("f150", list.get(0).getVehicleParts().get(0).getModel());
    assertEquals("2026", list.get(0).getVehicleParts().get(0).getYear());
    assertEquals("part01", list.get(0).getVehicleParts().get(0).getPartNum());
    assertEquals("part01-suffix", list.get(0).getVehicleParts().get(0).getPartSuffix());
    assertEquals(1, list.get(0).getVehicleParts().get(0).getQuantity());

    assertEquals("f150", list.get(0).getVehicleParts().get(3).getModel());
    assertEquals("2026", list.get(0).getVehicleParts().get(3).getYear());
    assertEquals("part04", list.get(0).getVehicleParts().get(3).getPartNum());
    assertEquals("part04-suffix", list.get(0).getVehicleParts().get(3).getPartSuffix());
    assertEquals(4, list.get(0).getVehicleParts().get(3).getQuantity());

    assertEquals("mustang", list.get(1).getVehicleParts().get(0).getModel());
    assertEquals("2027", list.get(1).getVehicleParts().get(0).getYear());
    assertEquals("part04", list.get(1).getVehicleParts().get(0).getPartNum());
    assertEquals("part04-suffix", list.get(1).getVehicleParts().get(0).getPartSuffix());
    assertEquals(4, list.get(1).getVehicleParts().get(0).getQuantity());

    assertEquals("mustang", list.get(1).getVehicleParts().get(1).getModel());
    assertEquals("2027", list.get(1).getVehicleParts().get(1).getYear());
    assertEquals("part05", list.get(1).getVehicleParts().get(1).getPartNum());
    assertEquals("part05-suffix", list.get(1).getVehicleParts().get(1).getPartSuffix());
    assertEquals(5, list.get(1).getVehicleParts().get(1).getQuantity());
  }

  @Test
  void givenEntitesWithCompositeIdsWithDifferentPropertyNames_whenOneToMany_thenSuccess() {
    List<Vehicle> vList = new ArrayList<>();
    vList.add(new Vehicle("f150", "2020", "Ford truck"));
    vList.add(new Vehicle("mustang", "2021", "muscle car"));

    List<VehiclePartWithDifferentPropertyName> vpList = new ArrayList<>();
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part01", "part01-suffix"));
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part02", "part02-suffix"));
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part03", "part03-suffix"));
    vpList.add(
        new VehiclePartWithDifferentPropertyName("mustang", "2021", "part04", "part04-suffix"));
    vpList.add(
        new VehiclePartWithDifferentPropertyName("mustang", "2021", "part01", "part01-suffix"));

    RelationshipMapper rm = new RelationshipMapper();
    rm.addEntityResult(Vehicle.class, vList);
    rm.addEntityResult(VehiclePartWithDifferentPropertyName.class, vpList);

    Relationship vehicleToManyVehiclePart2 =
        Relationship.type(Vehicle.class)
            .toMany(VehiclePartWithDifferentPropertyName.class)
            .joinOn(new JoinCondition().add("model", "ymodel").add("year", "xyear"))
            .populate("vehicleParts");

    List<Vehicle> list = rm.assemble(vehicleToManyVehiclePart2).getList(Vehicle.class);

    assertEquals(3, list.get(0).getVehicleParts().size());
    assertEquals(2, list.get(1).getVehicleParts().size());
  }

  @Test
  void givenEntitesWithCompositeIds_whenOneToManyWithNullJoinCondition_thenSuccess() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Vehicle.class)
                  .toMany(VehiclePart.class)
                  .joinOn(null)
                  .populate("vehicleParts");
            });
    assertTrue(exception.getMessage().contains("joinCondition must not be null"));
  }

  @Test
  void givenEntitesWithCompositeIds_whenOneToManyWithEmptyJoinCondition_thenSuccess() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Vehicle.class)
                  .toMany(VehiclePart.class)
                  .joinOn(new JoinCondition())
                  .populate("vehicleParts");
            });
    assertTrue(exception.getMessage().contains("joinCondition must not be empty"));
  }

  @Test
  void givenEntitesWithCompositeIds_whenOneToManyWithEmptyInvalid2ndJoinCondition_thenSuccess() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Vehicle.class)
                  .toMany(VehiclePart.class)
                  .joinOn(new JoinCondition().add("model", "model").add("yearx", "year"))
                  .populate("vehicleParts");
            });
    assertTrue(exception.getMessage().contains("Invalid argument"));
  }

  @Test
  void givenInvalidJoinOnDetails_whenConstructingToMany_thenExceptions() {
    List<Order> orders = this.sjm.findAll(Order.class);
    List<OrderLine> orderLines = this.sjm.findAll(OrderLine.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Order.class, orders, "id");
    relMapper.addEntityResult(OrderLine.class, orderLines, "orderLineId");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn(null, "orderId");
            });
    assertTrue(exception.getMessage().contains("mainObjIdProperty must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn("orderId", null);
            });
    assertTrue(exception.getMessage().contains("relatedObjFkProperty must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn("x", "orderId");
            });
    assertTrue(exception.getMessage().contains("does not exist for"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn("orderId", "x");
            });
    assertTrue(exception.getMessage().contains("does not exist for"));
  }

  @Test
  void givenJoinOnPropertyTypesNotSame_whenConstructingToMany_thenException() {
    List<Order> orders = this.sjm.findAll(Order.class);
    List<OrderLineOrderIdInteger> orderLines = new ArrayList<>();

    orderLines.add(new OrderLineOrderIdInteger());

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Order.class, orders, "id");
    relMapper.addEntityResult(OrderLineOrderIdInteger.class, orderLines, "orderLineId");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class)
                  .toMany(OrderLineOrderIdInteger.class)
                  .joinOn("id", "orderId")
                  .populate("orderLines");
            });
    assertTrue(exception.getMessage().contains("Conflicting property types."));
  }

  @Test
  void givenInvalidPopulateDetails_whenConstructingToMany_thenException() {

    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                  FROM orders o
                  LEFT JOIN order_line ol ON o.id =ol.order_id
                  WHERE o.id <= 4
                  ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class)
                  .toMany(OrderLine.class)
                  .joinOn("id", "orderId")
                  .populate(null);
            });
    assertTrue(exception.getMessage().contains("mainObjPropertyToPopulate must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Order.class)
                      .toMany(OrderLine.class)
                      .joinOn("id", "orderId")
                      .populate("x"));
            });
    assertTrue(exception.getMessage().contains("Invalid argument. Property name"));

    exception =
        Assertions.assertThrows(
            MapperException.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Order.class)
                      .toMany(OrderLine.class)
                      .joinOn("id", "orderId")
                      .populate("customerId"));
            });

    assertTrue(exception.getMessage().contains("argument type mismatch"));
  }

  @Test
  void givenValidDetails_whenConstructingToManyFromQueryResults_thenSuccess() {

    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                  FROM orders o
                  LEFT JOIN order_line ol ON o.id = ol.order_id
                  WHERE o.id <= 4
                  ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Relationship orderToManyOrderLines =
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines");
    List<Order> orders = relMapper.assemble(orderToManyOrderLines).getList(Order.class);

    assertEquals(4, orders.size());
    assertEquals(2, orders.get(0).getOrderLines().size(), "ord 1 lines count failed");
    assertEquals(0, orders.get(2).getOrderLines().size(), "ord 3 lines count failed");
    assertEquals(1, orders.get(3).getOrderLines().size(), "ord 4 lines count failed");

    assertEquals(
        5,
        orders.get(0).getOrderLines().get(1).getNumOfUnits(),
        "ord 1 OrderLine 2 num_of_units failed");

    assertEquals(
        1,
        orders.get(1).getOrderLines().get(0).getNumOfUnits(),
        "ord 2 OrderLine 3 num_of_units failed");
  }

  @Test
  void givenMultiEntityArrayOrderIsSwitched_whenAssemblingToMany_thenSuccess() {

    // OrderLine first then Order
    MultiEntity multiEntity = new MultiEntity().add(OrderLine.class, "ol").add(Order.class, "o");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                  FROM orders o
                  LEFT JOIN order_line ol ON o.id = ol.order_id
                  WHERE o.id <= 4
                  ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Relationship orderToManyOrderLines =
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines");

    List<Order> orders = relMapper.assemble(orderToManyOrderLines).getList(Order.class);

    assertEquals(4, orders.size());
    assertEquals(2, orders.get(0).getOrderLines().size(), "ord 1 lines count failed");
    assertEquals(0, orders.get(2).getOrderLines().size(), "ord 3 lines count failed");
    assertEquals(1, orders.get(3).getOrderLines().size(), "ord 4 lines count failed");

    assertEquals(
        5,
        orders.get(0).getOrderLines().get(1).getNumOfUnits(),
        "ord 1 OrderLine 2 num_of_units failed");

    assertEquals(
        1,
        orders.get(1).getOrderLines().get(0).getNumOfUnits(),
        "ord 2 OrderLine 3 num_of_units failed");
  }

  @Test
  void givenQueryReturnsNoResults_whenAssemblingToMany_thenStillSuccess() {

    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                FROM orders o
                LEFT JOIN order_line ol ON o.id = ol.order_id
                WHERE o.id <= 0
                ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    assertEquals(0, relMapper.getList(Order.class).size());
    assertEquals(0, relMapper.getList(Order.class).size());

    Relationship orderToManyOrderLines =
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines");

    assertDoesNotThrow(() -> {
      relMapper.assemble(orderToManyOrderLines);
    });

    List<Order> orders = relMapper.assemble(orderToManyOrderLines).getList(Order.class);
    assertEquals(0, orders.size());
  }

  @Test
  void givenEntityResultListsHaveNullEntries_whenAssemblingToMany_thenStillSuccess() {

    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                FROM orders o
                LEFT JOIN order_line ol ON o.id = ol.order_id
                WHERE o.id <= 4
                ORDER BY o.id, ol.order_line_id
                """);
    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Order> orders = relMapper.getList(Order.class);
    List<OrderLine> orderLines = relMapper.getList(OrderLine.class);

    orders.add(1, null);

    orderLines.add(1, null);

    relMapper.assemble(
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines"));

    assertEquals(5, orders.get(0).getOrderLines().get(1).getNumOfUnits());

    assertEquals(1, orders.get(2).getOrderLines().get(0).getNumOfUnits());
  }

  @Test
  void givenEntityResultListsWithUnInitializedEntities_whenAssemblingToMany_thenStillSuccess() {

    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                FROM orders o
                LEFT JOIN order_line ol ON o.id = ol.order_id
                WHERE o.id <= 4
                ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Order> orders = relMapper.getList(Order.class);
    List<OrderLine> orderLines = relMapper.getList(OrderLine.class);

    orders.add(1, new Order());

    orderLines.add(1, new OrderLine());

    Relationship orderToManyOrderLines =
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines");

    orders = relMapper.assemble(orderToManyOrderLines).getList(Order.class);

    assertEquals(5, orders.get(0).getOrderLines().get(1).getNumOfUnits());

    assertEquals(1, orders.get(2).getOrderLines().get(0).getNumOfUnits());
  }

  @Test
  void givenValidDetails_whenAssemblingToManyAndToOneRelationshipsFromQueryResults_thenSuccess() {
    MultiEntity multiEntity =
        new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol").add(Product.class, "p");

    String sql =
        this.sjm
            .select(multiEntity)
            .clauses(
                """
                FROM orders o
                LEFT JOIN order_line ol ON o.id = ol.order_id
                LEFT JOIN product p ON ol.product_id = p.id
                WHERE o.id <= 4 ORDER BY o.id, ol.order_line_id
                """);

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Relationship orderLineToOneProduct =
        Relationship.type(OrderLine.class)
            .toOne(Product.class)
            .joinOn("productId", "id")
            .populate("product");

    Relationship orderToManyOrderLine =
        Relationship.type(Order.class)
            .toMany(OrderLine.class)
            .joinOn("id", "orderId")
            .populate("orderLines");

    List<Order> orders =
        relMapper.assemble(orderToManyOrderLine, orderLineToOneProduct).getList(Order.class);

    assertEquals(4, orders.size());
    assertEquals(2, orders.get(0).getOrderLines().size(), "ord 1 lines count failed");
    assertEquals(0, orders.get(2).getOrderLines().size(), "ord 3 lines count failed");
    assertEquals(1, orders.get(3).getOrderLines().size(), "ord 4 lines count failed");

    assertNull(
        orders.get(3).getOrderLines().get(0).getProduct(),
        "ord 4 first orderline product should be null failed");

    assertEquals(
        "shoes",
        orders.get(0).getOrderLines().get(0).getProduct().getName(),
        "ord 1 ordline 1 product name failed");

    assertEquals(
        4.55,
        orders.get(0).getOrderLines().get(1).getProduct().getCost(),
        "ord 1 ordLine 2 product cost ");
  }
}
