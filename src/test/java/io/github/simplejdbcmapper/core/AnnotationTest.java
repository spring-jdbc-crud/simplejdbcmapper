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
  void givenTableAnnotationMissing_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(TableAnnotationMissing.class, 1);
            });
    assertTrue(exception.getMessage().contains("does not have the @Table annotation"));
  }

  @Test
  void givenTableDoesNotExistInDb_whenAnyCrud_thenException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(TableDoesNotExistsInDb.class, 1);
        });
  }

  @Test
  void givenTableAnnotationNameIsBlank_whenMapping_thenAnnotationExeception() {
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
  void givenTableAnnotationNameHasWhitespace_whenMapping_thenAnnotationException() {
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
  void givenColumnAnnotationNameIsBlank_whenMapping_thenAnnotationException() {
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
  void givenColumnAnnotationNameHasWhitespace_whenMapping_thenAnnotationException() {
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
  void givenIdAnnotationMissing_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(IdAnnotationMissing.class, 1);
            });
    assertTrue(exception.getMessage().contains("@Id annotation not found"));
  }

  @Test
  void givenIdColumnNameDoesNotExistInTable_whenAnyCrud_thenException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(IdColumnNameDoesNotExistInTable.class, 1);
        });
  }

  @Test
  void givenColumnNameDoesNotExistInTable_whenAnyCrud_thenException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          sjm.findById(ColumnNameDoesNotExistInTable.class, 1);
        });
  }

  @Test
  void givenMultipleIdAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleIdAnnotion.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @Id annotations"));
  }

  @Test
  void givenMultipleVersionAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleVersionAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @Version annotations"));
  }

  @Test
  void givenMultipleCreatedOnAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleCreatedOnAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @CreatedOn annotations"));
  }

  @Test
  void givenMultipleCreatedByAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleCreatedByAnnotaition.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @CreatedBy annotations"));
  }

  @Test
  void givenMultipleUpdatedOnAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleUpdatedOnAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @UpdatedOn annotations"));
  }

  @Test
  void givenMultipleUpdatedByAnnotations_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(MultipleUpdatedByAnnotation.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple @UpdatedBy annotations"));
  }

  @Test
  void givenIdPropertyWithConflictingAnnotationsIdAndVersion_whenMapping_thenAnnotationException() {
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
      givenPropertyWithConflictingAnnotationsCreatedOnAndUpdatedOn_whenMapping_thenAnnotationException() {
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
      givenPropertyWithConflictingAnnotationsCreatedByAndUpdatedBy_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(PropertyWithConflictingAnnotationsCreatedByAndUpdatedBy.class, 1);
            });
    assertTrue(exception.getMessage().contains("has multiple annotations that conflict"));
  }

  @Test
  void givenAnnotationVersionPropertyNotInteger_whenMapping_thenAnnotationException() {
    Exception exception =
        Assertions.assertThrows(
            AnnotationException.class,
            () -> {
              sjm.findById(AnnotationVersionNotInteger.class, 1);
            });
    assertTrue(exception.getMessage().contains("to be Integer"));
  }

  @Test
  void givenIdPropertyIsPrimitive_whenMapping_thenAnnotationException() {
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
  void givenPrimitivePropertyWhichHasColumnAnnotation_whenMapping_thenAnnotationException() {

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
  void givenPrimitivePropertyWhichHasCreatedByAnnotation_whenMapping_thenAnnotationException() {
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
  void givenAnnotatedJavaTypeBlob_whenMapping_thenAnnotatedException() {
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
  void givenAnnotatedJavaTypeClob_whenMapping_thenAnnotatedException() {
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
      givenStringPropertySqlTypeOverriddenByLONGVARCHAR_whenMapping_thenMappingSqlTypeSetToLONGVARCHAR() {
    if (profile.contains("postgres")) {
      SimpleJdbcMapperSupport sjmSupport = TestUtils.getSimpleJdbcMapperSupport(sjm);
      TableMapping tm = sjmSupport.getTableMapping(TypeCheckPostgres.class);
      assertEquals(
          Types.LONGVARCHAR, tm.getPropertyMappingByPropertyName("clobData").getColumnSqlType());
    }
  }
}
