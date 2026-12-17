package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.relationship.JoinProperties;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class JoinPropertiesTest extends AbstractIntegrationTest {

  @Test
  void givenLeftOperantIsNull_whenConstructingJoinProperties_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties(null, "something");
            });
    assertTrue(exception.getMessage().contains("leftOperand cannot be null or blank"));
  }

  @Test
  void givenRightOperantIsNull_whenConstructionJoinProperties_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("something", null);
            });
    assertTrue(exception.getMessage().contains("rightOperand cannot be null or blank"));
  }

  @Test
  void givenJoinProperties_whenAddWithDuplicateLeftOperand_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("x", "y").add("x", "z");
            });
    assertTrue(exception.getMessage().contains("duplicate leftOperand"));
  }

  @Test
  void givenJoinProperties_whenAddWithDuplicateRightOperand_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("x", "y").add("z", "y");
            });
    assertTrue(exception.getMessage().contains("duplicate rightOperand"));
  }
}
