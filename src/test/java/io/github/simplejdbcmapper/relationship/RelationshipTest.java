package io.github.simplejdbcmapper.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.AbstractIntegrationTest;
import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import io.github.simplejdbcmapper.model.Employee;
import io.github.simplejdbcmapper.model.EmployeeSkill;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.Skill;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RelationshipTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenEntityIsNull_whenConstructingToOne_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(null).toOne(OrderLine.class);
            });
    assertTrue(exception.getMessage().contains("type must not be null"));
  }

  @Test
  void givenJoinOnOrPopulatePropertiesDoNotExist_whenConstructingToOne_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class).toOne(Product.class).joinOn("x", "id");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class).toOne(Product.class).joinOn("productId", "x");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class)
                  .toOne(Product.class)
                  .joinOn("productId", "id")
                  .populate("x");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));
  }

  @Test
  void givenInvalidRelatedObj_whenConstructingAndAssemblingToOne_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class).toOne(null);
            });
    assertTrue(exception.getMessage().contains("relatedType must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class).toOne(OrderLine.class);
            });
    assertTrue(exception.getMessage().contains("mainType and relatedType cannot be same"));

    List<OrderLine> orderLines = sjm.findAll(OrderLine.class);
    List<Product> products = sjm.findAll(Product.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(OrderLine.class, orderLines, "orderLineId");
    relMapper.addEntityResult(Product.class, products, "id");

    Relationship rel =
        Relationship.type(OrderLine.class)
            .toOne(Employee.class)
            .joinOn("orderLineId", "id")
            .populate("product");
    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(rel);
            });
    assertTrue(exception.getMessage().contains("was not part of the query results"));
  }

  @Test
  void givenJoinOnOrPopulatePropertiesDoNotExist_whenConstructingToMany_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn("x", "id");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(OrderLine.class).joinOn("orderLineId", "x");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class)
                  .toMany(OrderLine.class)
                  .joinOn("orderLineId", "id")
                  .populate("x");
            });
    assertTrue(exception.getMessage().contains("Invalid argument."));
  }

  @Test
  void givenInvalidRelatedObj_whenConstructingAndAssemblingToMany_thenExceptions() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(OrderLine.class).toMany(null);
            });
    assertTrue(exception.getMessage().contains("relatedType must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Order.class).toMany(Order.class);
            });
    assertTrue(exception.getMessage().contains("mainType and relatedType cannot be same"));

    List<Order> orders = sjm.findAll(Order.class);
    List<OrderLine> orderLines = sjm.findAll(OrderLine.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Order.class, orders, "id");
    relMapper.addEntityResult(OrderLine.class, orderLines, "orderLineId");

    Relationship rel =
        Relationship.type(Employee.class)
            .toMany(EmployeeSkill.class)
            .joinOn("id", "employeeId")
            .populate("skills");
    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(rel);
            });
    assertTrue(exception.getMessage().contains("was not part of the query results"));
  }

  @Test
  void givenThroughTypeEntityClassIsNull_whenConstuctingToManyThrough_thenException() {
    List<Employee> employees = sjm.findAll(Employee.class);
    List<Skill> skills = sjm.findAll(Skill.class);
    List<EmployeeSkill> employeeSkillList = sjm.findAll(EmployeeSkill.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Employee.class, employees, "id");
    relMapper.addEntityResult(Skill.class, skills, "id");
    relMapper.addEntityResult(EmployeeSkill.class, employeeSkillList, "id");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Employee.class)
                  .toMany(Skill.class)
                  .through(null, Map.of("id", "employeeId"), Map.of("id", "skillId"));
            });
    assertTrue(exception.getMessage().contains("throughType must not be null"));
  }

  @Test
  void givenEntityTypeNotInQueryResults_whenAssemblingToManyWithThatEntity_thenException() {
    List<Employee> employees = sjm.findAll(Employee.class);
    List<Skill> skills = sjm.findAll(Skill.class);
    List<EmployeeSkill> employeeSkillList = sjm.findAll(EmployeeSkill.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Employee.class, employees, "id");
    relMapper.addEntityResult(Skill.class, skills, "id");
    relMapper.addEntityResult(EmployeeSkill.class, employeeSkillList, "id");

    Relationship empToManySkill =
        Relationship.type(Employee.class)
            .toMany(Skill.class)
            .through(Order.class, Map.of("id", "employeeId"), Map.of("id", "skillId"))
            .populate("skills");
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(empToManySkill);
            });
    assertTrue(exception.getMessage().contains("was not part of the query results"));
  }
}
