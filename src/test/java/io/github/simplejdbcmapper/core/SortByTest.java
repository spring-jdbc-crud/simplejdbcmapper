package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SortByTest extends AbstractIntegrationTest {

  @Test
  void givenValidInputs_whenSortByConstructed_thenSuccess() {
    Assertions.assertDoesNotThrow(() -> new SortBy("someProperty"));
    Assertions.assertDoesNotThrow(() -> new SortBy("someProperty", "ASC"));
    Assertions.assertDoesNotThrow(() -> new SortBy("someProperty", "DESC"));
  }

  @Test
  void givenInvalidInputs_whenSortByConstructed_thenIllegalArgumentException() {
    Exception exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              new SortBy(null);
            });
    assertTrue(exception.getMessage().contains("propertyName must not be null"));

    exception =
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> {
              new SortBy("someProperty", "xyz");
            });
    assertTrue(exception.getMessage().contains("direction should be ASC or DESC"));
  }
}
