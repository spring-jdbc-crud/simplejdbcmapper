package io.github.simplejdbcmapper.relationship;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.AbstractIntegrationTest;
import io.github.simplejdbcmapper.core.MultiEntity;
import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import io.github.simplejdbcmapper.model.Customer;
import io.github.simplejdbcmapper.model.Employee;
import io.github.simplejdbcmapper.model.EmployeeSkill;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.Skill;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RelationshipMapperTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void given2RelatedEntityClasses_whenAddingEachEntityResultToRelationshipMapper_thenSuccess() {
    List<OrderLine> orderLines = sjm.findAll(OrderLine.class);
    List<Product> products = sjm.findAll(Product.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    assertDoesNotThrow(() -> {
      relMapper.addEntityResult(OrderLine.class, orderLines, "orderLineId");
    });

    assertDoesNotThrow(() -> {
      relMapper.addEntityResult(Product.class, products, "id");
    });
  }

  @Test
  void givenARelationshipMapper_whenAddingSameEntityClassMultipleTimes_thenDuplicateFailure() {
    List<Product> products = new ArrayList<>();

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Product.class, products, "id");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.addEntityResult(Product.class, products, "id");
            });
    assertTrue(exception.getMessage().contains("duplicate entityType"));
  }

  @Test
  void givenNullEntityClass_whenAddingItToRelationshipMapper_thenException() {
    RelationshipMapper relMapper = new RelationshipMapper();
    List<OrderLine> orderLines = new ArrayList<>();
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.addEntityResult(null, orderLines, "id");
            });
    assertTrue(exception.getMessage().contains("entityType must not be null"));
  }

  @Test
  void givenNullForEntityResultList_whenAddingItToRelationshipMapper_thenException() {
    RelationshipMapper relMapper = new RelationshipMapper();
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.addEntityResult(OrderLine.class, null, "id");
            });
    assertTrue(exception.getMessage().contains("list must not be null"));
  }

  // TODO check if we need this
  // @Test
  void givenNullIdPropertyName_whenAddingItToRelationshipMapper_thenException() {
    RelationshipMapper relMapper = new RelationshipMapper();
    List<OrderLine> orderLines = new ArrayList<>();
    String val = null;
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.addEntityResult(OrderLine.class, orderLines, val);
            });
    assertTrue(exception.getMessage().contains("idPropertyName must not be null"));
  }

  @Test
  void givenValidDetails_whenAssemblingToOneFromQueryResults_thenSuccess() {
    MultiEntity multiEntity =
        new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol").add(Product.class, "p");

    String sql =
        """
        		SELECT %s
        		FROM orders o
        		LEFT JOIN order_line ol ON o.id = ol.order_id
        		LEFT JOIN product p ON ol.product_id = p.id
        		WHERE o.id <= 4 ORDER BY o.id, ol.order_line_id
        """
            .formatted(sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        sjm.getJdbcTemplate().query(sql, sjm.resultSetExtractor(multiEntity));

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

    assertDoesNotThrow(() -> {
      relMapper.assemble(orderToManyOrderLine, orderLineToOneProduct);
    });
  }

  @Test
  void givenInvalidDetails_whenAssemblingRelationships_thenException() {
    MultiEntity multiEntity =
        new MultiEntity()
            .add(Order.class, "o")
            .add(OrderLine.class, "ol")
            .add(Product.class, "p")
            .add(Customer.class, "c");

    String sql =
        """
        		SELECT %s
        		FROM orders o
        		LEFT JOIN customer c ON o.customer_id = c.id
        		LEFT JOIN order_line ol ON o.id = ol.order_id
        		LEFT JOIN product p ON ol.product_id = p.id
        		WHERE o.id <= 4 ORDER BY o.id, ol.order_line_id
        """
            .formatted(sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        sjm.getJdbcTemplate().query(sql, sjm.resultSetExtractor(multiEntity));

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

    Relationship orderToOneCustomer =
        Relationship.type(Order.class)
            .toOne(Customer.class)
            .joinOn("customerId", "id")
            .populate("customer");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble();
            });
    assertTrue(exception.getMessage().contains("relationships array must not be empty"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(orderLineToOneProduct, null);
            });
    assertTrue(exception.getMessage().contains("relationship must not be null in argument array"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(orderLineToOneProduct, orderLineToOneProduct);
            });
    assertTrue(exception.getMessage().contains("You cannot have multiple relationships between"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(orderToManyOrderLine, orderToManyOrderLine);
            });
    assertTrue(exception.getMessage().contains("You cannot have multiple relationships between"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(orderLineToOneProduct, null, orderToManyOrderLine);
            });
    assertTrue(exception.getMessage().contains("relationship must not be null"));

    Relationship empToManySkills =
        Relationship.type(Employee.class)
            .toMany(Skill.class)
            .through(EmployeeSkill.class, Map.of("id", "employeeId"), Map.of("id", "skillId"))
            .populate("skills");

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(orderLineToOneProduct, empToManySkills);
            });
    assertTrue(exception.getMessage().contains("was not part of the query result"));

    Assertions.assertDoesNotThrow(
        () -> relMapper.assemble(orderToManyOrderLine, orderToOneCustomer));
  }

  /*
  @Test
  void
      givenAnEntityNotInQueryResults_whenTryingToGetPropertyIdOfItFromRelationshipMapper_thenException() {
    MultiEntity multiEntity = new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol");

    String sql =
        """
        		SELECT %s
        		FROM orders o
        		LEFT JOIN order_line ol ON o.id = ol.order_id
        """
            .formatted(sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        sjm.getJdbcTemplate().query(sql, sjm.resultSetExtractor(multiEntity));

    assertEquals("id", relMapper.getIdPropertyName(Order.class));

    assertEquals("orderLineId", relMapper.getIdPropertyName(OrderLine.class));

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.getIdPropertyName(Employee.class);
            });
    assertTrue(exception.getMessage().contains("was not part of the query result"));
  }
  */
}
