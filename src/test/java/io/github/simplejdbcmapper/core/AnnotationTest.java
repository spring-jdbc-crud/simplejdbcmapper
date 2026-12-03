package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.exception.AnnotationException;
import io.github.simplejdbcmapper.model.AnnotationVersionNotInteger;
import io.github.simplejdbcmapper.model.ColumnAnnotationNameHasWhitespace;
import io.github.simplejdbcmapper.model.ColumnAnnotationNameIsBlank;
import io.github.simplejdbcmapper.model.ColumnNameDoesNotExistInTable;
import io.github.simplejdbcmapper.model.IdAnnotationMissing;
import io.github.simplejdbcmapper.model.IdColumnNameDoesNotExistInTable;
import io.github.simplejdbcmapper.model.IdPropertyWithConflictingAnnotationsIdAndVersion;
import io.github.simplejdbcmapper.model.JavaBlobTypePropertyWhichIsAnnotated;
import io.github.simplejdbcmapper.model.JavaClobTypePropertyWhichIsAnnotated;
import io.github.simplejdbcmapper.model.MultipleCreatedByAnnotaition;
import io.github.simplejdbcmapper.model.MultipleCreatedOnAnnotation;
import io.github.simplejdbcmapper.model.MultipleIdAnnotion;
import io.github.simplejdbcmapper.model.MultipleUpdatedByAnnotation;
import io.github.simplejdbcmapper.model.MultipleUpdatedOnAnnotation;
import io.github.simplejdbcmapper.model.MultipleVersionAnnotation;
import io.github.simplejdbcmapper.model.PersonPrimitivePropertyWhichHasColumnAnnotation;
import io.github.simplejdbcmapper.model.PersonPropertyPrimitiveWithCreatedByAnnotation;
import io.github.simplejdbcmapper.model.PersonWithPrimitiveId;
import io.github.simplejdbcmapper.model.PropertyWithConflictingAnnotationsCreatedByAndUpdatedBy;
import io.github.simplejdbcmapper.model.PropertyWithConflictingAnnotationsCreatedOnAndUpdatedOn;
import io.github.simplejdbcmapper.model.TableAnnotationMissing;
import io.github.simplejdbcmapper.model.TableAnnotationNameHasWhitespace;
import io.github.simplejdbcmapper.model.TableAnnotationNameIsBlank;
import io.github.simplejdbcmapper.model.TableDoesNotExistsInDb;
import io.github.simplejdbcmapper.model.TypeCheckPostgres;
import java.sql.Types;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AnnotationTest extends AbstractIntegrationTest {

  @Value("${spring.profiles.active}")
  private String profile;

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void GivenTableAnnotationMissing_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(TableAnnotationMissing.class, 1);
            });
    assertTrue(exception.getMessage().contains("does not have the @Table annotation"));
  }

  @Test
  void GivenTableDoesNotExistInDb_WhenAnyCrud_ThenThrowException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(TableDoesNotExistsInDb.class, 1);
        });
  }

  @Test
  void GivenTableAnnotationNameIsBlank_WhenMapping_ThenThrowAnnotationExeception() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(TableAnnotationNameIsBlank.class, 1);
            });
    assertTrue(
        exception.getMessage().contains("@Table annotation: table name should not be blank."));
  }

  @Test
  void GivenTableAnnotationNameHasWhitespace_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(TableAnnotationNameHasWhitespace.class, 1);
            });
    assertTrue(
        exception
            .getMessage()
            .contains("@Table annotation: no support for table names with spaces"));
  }

  @Test
  void GivenColumnAnnotationNameIsBlank_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(ColumnAnnotationNameIsBlank.class, 1);
            });
    assertTrue(
        exception.getMessage().contains("@Column annotation: column name should not be blank"));
  }

  @Test
  void GivenColumnAnnotationNameHasWhitespace_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(ColumnAnnotationNameHasWhitespace.class, 1);
            });
    assertTrue(
        exception
            .getMessage()
            .contains("@Column annotation: no support for column names with spaces"));
  }

  @Test
  void GivenIdAnnotationMissing_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(IdAnnotationMissing.class, 1);
            });
    assertTrue(exception.getMessage().contains("@Id annotation not found"));
  }

  @Test
  void GivenIdColumnNameDoesNotExistInTable_WhenAnyCrud_ThenThrowException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(IdColumnNameDoesNotExistInTable.class, 1);
        });
  }

  @Test
  void GivenColumnNameDoesNotExistInTable_WhenAnyCrud_ThenThrowException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(ColumnNameDoesNotExistInTable.class, 1);
        });
  }

  @Test
  void GivenMultipleIdAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleIdAnnotion.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @Id annotations"));
  }

  @Test
  void GivenMultipleVersionAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleVersionAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @Version annotations"));
  }

  @Test
  void GivenMultipleCreatedOnAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleCreatedOnAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @CreatedOn annotations"));
  }

  @Test
  void GivenMultipleCreatedByAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleCreatedByAnnotaition.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @CreatedBy annotations"));
  }

  @Test
  void GivenMultipleUpdatedOnAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleUpdatedOnAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @UpdatedOn annotations"));
  }

  @Test
  void GivenMultipleUpdatedByAnnotations_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleUpdatedByAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @UpdatedBy annotations"));
  }

  @Test
  void
      GivenIdPropertyWithConflictingAnnotationsIdAndVersion_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(IdPropertyWithConflictingAnnotationsIdAndVersion.class, 1);
            });
    assertTrue(exception.getMessage().contains("id has multiple annotations that conflict"));
  }

  @Test
  void
      GivenPropertyWithConflictingAnnotationsCreatedOnAndUpdatedOn_WhenMapping_ThenThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(PropertyWithConflictingAnnotationsCreatedOnAndUpdatedOn.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple annotations that conflict"));
  }

  @Test
  void
      GivenPropertyWithConflictingAnnotationsCreatedByAndUpdatedBy_WhenMapping_TheyThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(PropertyWithConflictingAnnotationsCreatedByAndUpdatedBy.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple annotations that conflict"));
  }

  @Test
  void GivenAnnotationVersionPropertyNotInteger_WhenMapping_ThrowAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(AnnotationVersionNotInteger.class, 1);
            });
    assertTrue(exception.getMessage().contains("to be Integer"));
  }

  @Test
  void GivenIdPropertyIsPrimitive_WhenMapping_ThenThrowAnnotationException() {
    var person = new PersonWithPrimitiveId();
    person.setLastName("john");
    person.setFirstName("doe");

    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.insert(person);
            });

    assertTrue(
        exception
            .getMessage()
            .contains("is a primitive. Mapper does not support primitive types."));
  }

  @Test
  void GivenPrimitivePropertyWhichHasColumnAnnotation_WhenMapping_ThenThrowAnnotationException() {

    var person = new PersonPrimitivePropertyWhichHasColumnAnnotation();
    person.setLastName("john");
    person.setFirstName("doe");
    person.setBoolProperty(false);

    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.insert(person);
            });

    assertTrue(
        exception
            .getMessage()
            .contains("is a primitive. Mapper does not support primitive types."));
  }

  @Test
  void
      GivenPrimitivePropertyWhichHasCreatedByAnnotation_WhenMapping_ThenThrowAnnotationException() {
    var person = new PersonPropertyPrimitiveWithCreatedByAnnotation();
    person.setLastName("john");
    person.setFirstName("doe");
    person.setCreatedBy(1);

    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.insert(person);
            });

    assertTrue(
        exception
            .getMessage()
            .contains("is a primitive. Mapper does not support primitive types."));
  }

  @Test
  void GivenAnnotatedJavaTypeBlob_WhenMapping_ThenThrowAnnotatedException() {
    var obj = new JavaBlobTypePropertyWhichIsAnnotated();
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.insert(obj);
            });
    assertTrue(exception.getMessage().contains("is of type java.sql.Blob and is not supported"));
  }

  @Test
  void GivenAnnotatedJavaTypeClob_WhenMapping_ThenThrowAnnotatedException() {
    var obj = new JavaClobTypePropertyWhichIsAnnotated();
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.insert(obj);
            });
    assertTrue(exception.getMessage().contains("is of type java.sql.Clob and is not supported"));
  }

  @Test
  void
      GivenStringPropertySqlTypeOverriddenByLONGVARCHAR_WhenMapping_ThenMappingSqlTypeSetToLONGVARCHAR() {
    if (profile.contains("postgres")) {
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(TypeCheckPostgres.class);
      assertEquals(
          Types.LONGVARCHAR, tm.getPropertyMappingByPropertyName("clobData").getColumnSqlType());
    }
  }
}
