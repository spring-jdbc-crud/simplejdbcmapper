package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.exception.AnnotationException;
import io.github.simplejdbcmapper.model.ModelWithInheritedTableAnnotation;
import io.github.simplejdbcmapper.model.OrderInheritedAudit;
import io.github.simplejdbcmapper.model.OrderInheritedColumn;
import io.github.simplejdbcmapper.model.OrderInheritedId;
import io.github.simplejdbcmapper.model.OrderInheritedOverriddenId;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AnnotationInheritedTest extends AbstractIntegrationTest {

  @Autowired private SimpleJdbcMapper sjm;

  private SimpleJdbcMapperSupport sjmSupport;

  @BeforeEach
  void beforeMethod() {
    sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
  }

  @Test
  void GivenInheritedAnnotatedAuditProperties_WhenMapping_ThenMappingHasAuditProperties() {
    TableMapping tableMapping = sjmSupport.getTableMapping(OrderInheritedAudit.class);
    List<String> mappedProperties =
        Arrays.asList(
            "id",
            "orderDate",
            "customerId",
            "status",
            "createdOn",
            "createdBy",
            "updatedOn",
            "updatedBy",
            "version");
    for (String propertyName : mappedProperties) {
      assertNotNull(tableMapping.getPropertyMappingByPropertyName(propertyName));
    }
  }

  @Test
  void GivenInheritedAnnotatedAuditProperties_WhenInsert_ThenAuditPropertiesAreSaved() {
    OrderInheritedAudit obj = new OrderInheritedAudit();
    obj.setOrderDate(LocalDateTime.now());
    obj.setCustomerId(2);

    sjm.insert(obj);

    // check if auto assigned properties have been assigned.
    if (sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", obj.getCreatedBy());
      assertEquals("tester", obj.getUpdatedBy());
    }
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(obj.getCreatedOn());
      assertNotNull(obj.getUpdatedOn());
    }
    assertEquals(1, obj.getVersion());

    OrderInheritedAudit obj2 = sjm.findById(OrderInheritedAudit.class, obj.getId());
    assertNotNull(obj2.getId());
    assertNotNull(obj2.getOrderDate());
    if (sjmSupport.getRecordAuditedBySupplier() != null) {
      assertEquals("tester", obj.getCreatedBy());
      assertEquals("tester", obj.getUpdatedBy());
    }
    if (sjmSupport.getRecordAuditedOnSupplier() != null) {
      assertNotNull(obj.getCreatedOn());
      assertNotNull(obj.getUpdatedOn());
    }
    assertEquals(1, obj2.getVersion());
  }

  @Test
  void GivenPropertyWithColumnAnnotationIsInherited_WhenMapping_ThenMappingHasInheritedProperty() {
    TableMapping tableMapping = sjmSupport.getTableMapping(OrderInheritedColumn.class);
    List<String> mappedProperties = Arrays.asList("id", "orderDate", "customerId", "status");
    for (String propertyName : mappedProperties) {
      assertNotNull(tableMapping.getPropertyMappingByPropertyName(propertyName));
    }
  }

  @Test
  void GivenPropertyWithIdAnnotationIsInherited_WhenMapping_ThenMappingHasInheritedIdProperty() {
    TableMapping tableMapping = sjmSupport.getTableMapping(OrderInheritedId.class);
    List<String> mappedProperties = Arrays.asList("id", "orderDate", "customerId", "status");
    for (String propertyName : mappedProperties) {
      assertNotNull(tableMapping.getPropertyMappingByPropertyName(propertyName));
    }
  }

  @Test
  void
      GivenAnnotatedIdPropertyInBaseClassIsOveriddenInExtendedClassWithoutAnnotation_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjmSupport.getTableMapping(OrderInheritedOverriddenId.class);
            });
    assertTrue(exception.getMessage().contains("@Id annotation not found in class"));
  }

  @Test
  void GivenTableAnnotationIsInheritedFromBaseClass_WhenMapping_ThenMappingSucceeds() {
    Assertions.assertDoesNotThrow(
        () -> sjmSupport.getTableMapping(ModelWithInheritedTableAnnotation.class));
  }
}
