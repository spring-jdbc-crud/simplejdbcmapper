package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class MultiEntityTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenEntityIsNull_whenMultiEntityAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(null, "t1");
            });
    assertTrue(exception.getMessage().contains("entityType must not be null"));
  }

  @Test
  void givenTableAliasIsNull_whenMultiEntityAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, null);
            });
    assertTrue(exception.getMessage().contains("tableAlias has no value"));
  }

  @Test
  void givenTableAliasIsBlank_whenMultiEntityAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, "  ");
            });
    assertTrue(exception.getMessage().contains("tableAlias has no value"));
  }

  @Test
  void givenTableAliasIsNotAphaNumericOrIncludeUnderscore_whenMultiEntityAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, "t.");
            });
    assertTrue(
        exception
            .getMessage()
            .contains("tableAlias should be alphanumberic and can include underscore"));
  }

  @Test
  void givenTableAliasStartsWithNumber_whenMultiEntityAdd_thenException() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, "1x");
            });
    assertTrue(
        exception.getMessage().contains("tableAlias should start with an alphabet or underscore"));
  }

  void
      givenMultipleEntitiesWithSameTableAlias_whenMultiEntityAdd_thenExceptionDueToDuplicationTableAlias() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, "t1").add(OrderLine.class, "t1");
            });
    assertTrue(exception.getMessage().contains("duplicate tableAlias"));
  }

  @Test
  void
      givenOnlyOneEntryInMultiEntity_whenGetSqlColumns_thenExceptionIndicationThereShouldBeAtLeast2Entities() {
    MultiEntity me = new MultiEntity().add(Order.class, "t1");
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              sjm.getSqlColumns(me);
            });
    assertTrue(
        exception.getMessage().contains("MultiEntity should have 2 or more entities configured"));
  }

  @Test
  void
      givenMultipleEntitiesWithSameClass_whenAddMultiEntity_thenExceptionIndicationDuplicateEntityType() {
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              new MultiEntity().add(Order.class, "t1").add(Order.class, "t2");
            });

    assertTrue(exception.getMessage().contains("duplicate entityType"));
  }

  @Test
  void GivenMultiEntityWithDifferentClassesAndValidTableAliases_whenMultiEntityAdd_thenSuccess() {
    assertDoesNotThrow(() -> {
      new MultiEntity().add(Order.class, "t1_").add(OrderLine.class, "_t2");
    });

    assertDoesNotThrow(() -> {
      new MultiEntity().add(Order.class, "t1_2").add(OrderLine.class, "__t2");
    });
  }
}
