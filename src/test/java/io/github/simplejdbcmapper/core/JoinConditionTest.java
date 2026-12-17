package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.relationship.JoinCondition;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class JoinConditionTest extends AbstractIntegrationTest {

  @Test
  void givenLeftOperantIsNull_whenMatchConditionAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinCondition().add(null, "something");
            });
    assertTrue(exception.getMessage().contains("leftOperand cannot be null or blank"));
  }

  @Test
  void givenRightOperantIsNull_whenMatchConditionAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinCondition().add("something", null);
            });
    assertTrue(exception.getMessage().contains("rightOperand cannot be null or blank"));
  }

  @Test
  void givenAMatchCondition_whenAddWithDuplicateLeftOperand_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinCondition("x", "y").add("x", "z");
            });
    assertTrue(exception.getMessage().contains("duplicate leftOperand"));
  }

  @Test
  void givenAMatchCondition_whenAddWithDuplicateRightOperand_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinCondition("x", "y").add("z", "y");
            });
    assertTrue(exception.getMessage().contains("duplicate rightOperand"));
  }
}
