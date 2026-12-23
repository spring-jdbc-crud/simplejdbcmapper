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
    assertTrue(exception.getMessage().contains("leftProperty cannot be null or blank"));
  }

  @Test
  void givenRightOperantIsNull_whenConstructionJoinProperties_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("something", null);
            });
    assertTrue(exception.getMessage().contains("rightProperty cannot be null or blank"));
  }

  @Test
  void givenJoinProperties_whenAddWithDuplicateLeftProperty_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("x", "y").add("x", "z");
            });
    assertTrue(exception.getMessage().contains("duplicate leftProperty"));
  }

  @Test
  void givenJoinProperties_whenAddWithDuplicateRightProperty_thenException() {

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new JoinProperties("x", "y").add("z", "y");
            });
    assertTrue(exception.getMessage().contains("duplicate rightProperty"));
  }
}
