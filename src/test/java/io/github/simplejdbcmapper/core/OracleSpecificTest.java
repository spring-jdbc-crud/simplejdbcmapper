package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.model.ClobErr;
import io.github.simplejdbcmapper.model.RelatedToTablenamewithspace;
import io.github.simplejdbcmapper.model.StatusEnum;
import io.github.simplejdbcmapper.model.TableNameWithSpaceOracle;
import io.github.simplejdbcmapper.model.TypeCheckOracle;
import io.github.simplejdbcmapper.relationship.JoinProperties;
import io.github.simplejdbcmapper.relationship.Relationship;
import io.github.simplejdbcmapper.relationship.RelationshipMapper;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OracleSpecificTest extends AbstractIntegrationTest {

  @Autowired private DataSource dataSource;

  @Value("${spring.profiles.active}")
  private String profile;

  @Autowired private SimpleJdbcMapper sjm;

  @BeforeEach
  void beforeMethod() {
    // tests will only run if oracle
    if (!this.profile.contains("oracle")) {
      Assumptions.assumeTrue(false);
    }
  }

  @Test
  void givenEntityWithTableAndColumnsWithSpaces_whenFindById_thenSuccess() {
    // Version of Oracle used for testing does not like quoted schema names with
    // auto generated id. So we are doing the quoted tests without schemas.
    SimpleJdbcMapper sjmLocal = new SimpleJdbcMapper(this.dataSource);

    var model = new TableNameWithSpaceOracle();
    model.setGroupEnum(StatusEnum.CLOSED);
    model.setColumnNameWithSpace("some thing");
    model.setColumnNameMixedCase("other thing");
    model.setUserName("some name");

    sjmLocal.insert(model);

    record TableNameWithSpaceId(Long id, StatusEnum groupEnum) {}

    var model2 =
        sjmLocal.findById(
            TableNameWithSpaceOracle.class,
            new TableNameWithSpaceId(model.getId(), StatusEnum.CLOSED));

    assertEquals("some thing", model2.getColumnNameWithSpace());
    assertEquals("other thing", model2.getColumnNameMixedCase());
    assertEquals("some name", model2.getUserName());
  }

  @Test
  void givenEntityWithTableAndColumnsWithSpaces_whenInsert_thenSuccess() {
    // Version of Oracle used for testing does not like quoted schema names with
    // auto generated id. So we are doing the quoted tests without schemas.
    SimpleJdbcMapper sjmLocal = new SimpleJdbcMapper(this.dataSource);

    var model = new TableNameWithSpaceOracle();
    model.setGroupEnum(StatusEnum.CLOSED);
    model.setColumnNameWithSpace("some thing");
    model.setColumnNameMixedCase("other thing");
    model.setUserName("some name");

    sjmLocal.insert(model);

    assertNotNull(model.getId());
  }

  @Test
  void givenEntitiesWithOneQuotedAndAnotherNOTquoted_whenOneToMany_thenSuccess() {
    SimpleJdbcMapper sjmLocal = new SimpleJdbcMapper(this.dataSource);

    var model = new TableNameWithSpaceOracle();
    model.setGroupEnum(StatusEnum.CLOSED);
    model.setColumnNameWithSpace("1 ColumnNameWithSpace");
    model.setColumnNameMixedCase("1 ColumnNameMixedCase");
    model.setUserName("1 UserName");
    sjmLocal.insert(model);

    var r1 = new RelatedToTablenamewithspace();
    r1.setTablenamewithspaceId(model.getId());
    r1.setGroupEnum(StatusEnum.CLOSED);
    r1.setDescription("1 description");
    sjmLocal.insert(r1);

    var model2 = new TableNameWithSpaceOracle();
    model2.setGroupEnum(StatusEnum.OPEN);
    model2.setColumnNameWithSpace("2 ColumnNameWithSpace");
    model2.setColumnNameMixedCase("2 ColumnNameMixedCase");
    model2.setUserName("2 UserName");
    sjmLocal.insert(model2);

    var r2 = new RelatedToTablenamewithspace();
    r2.setTablenamewithspaceId(model2.getId());
    r2.setGroupEnum(StatusEnum.OPEN);
    r2.setDescription("2 description");
    sjmLocal.insert(r2);

    var r3 = new RelatedToTablenamewithspace();
    r3.setTablenamewithspaceId(model2.getId());
    r3.setGroupEnum(StatusEnum.OPEN);
    r3.setDescription("3 description");
    sjmLocal.insert(r3);

    MultiEntity multiEntity =
        new MultiEntity(TableNameWithSpaceOracle.class, "t1")
            .add(RelatedToTablenamewithspace.class, "t2");

    String sql =
        """
          SELECT %s
          FROM "TABLENAME WITH SPACE" t1
          JOIN related_to_tablenamewithspace t2
              ON t1.ID = t2.tablenamewithspace_id
              AND t1.group_enum = t2.group_enum
          ORDER BY t1.ID, t2.id
        """
            .formatted(sjmLocal.getSqlColumns(multiEntity));

    Relationship oneToMany =
        Relationship.type(TableNameWithSpaceOracle.class)
            .toMany(RelatedToTablenamewithspace.class)
            .joinOn(new JoinProperties("id", "tablenamewithspaceId").add("groupEnum", "groupEnum"))
            .populate("relations");

    RelationshipMapper rm =
        sjmLocal.getJdbcTemplate().query(sql, sjmLocal.resultSetExtractor(multiEntity));

    List<TableNameWithSpaceOracle> mainList =
        rm.assemble(oneToMany).getList(TableNameWithSpaceOracle.class);

    assertEquals(1, mainList.get(0).getRelations().size());
    assertEquals(2, mainList.get(1).getRelations().size());

    assertEquals("1 ColumnNameWithSpace", mainList.get(0).getColumnNameWithSpace());
    assertEquals("2 ColumnNameMixedCase", mainList.get(1).getColumnNameMixedCase());

    assertEquals("1 description", mainList.get(0).getRelations().get(0).getDescription());

    assertEquals("3 description", mainList.get(1).getRelations().get(1).getDescription());
  }

  @Test
  void givenOracleSpecificDbColumns_whenInsert_thenSuccess() {
    TypeCheckOracle iObj = new TypeCheckOracle();
    var localDateVal = LocalDate.now();
    iObj.setLocalDateData(localDateVal);

    var dateVal = new Date();
    iObj.setJavaUtilDateData(dateVal);

    var localDateTimeVal = LocalDateTime.now();
    iObj.setLocalDateTimeData(localDateTimeVal);

    var bigDecimalVal = new BigDecimal("10.23");
    iObj.setBigDecimalData(bigDecimalVal);

    iObj.setJavaUtilDateTsData(new Date());

    iObj.setImage(new byte[] {10, 20, 30});

    iObj.setStatus(StatusEnum.OPEN);

    var offsetVal = OffsetDateTime.now();
    iObj.setOffsetDateTimeData(offsetVal);

    iObj.setClobData("123456789");

    iObj.setClobDataStr("123456789");

    iObj.setNclobData("nclob123456789");

    this.sjm.insert(iObj);

    TypeCheckOracle tc = this.sjm.findById(TypeCheckOracle.class, iObj.getId());

    assertNotNull(tc.getJavaUtilDateTsData());

    SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd");
    assertEquals(localDateVal, tc.getLocalDateData());

    assertEquals(fmt.format(dateVal), fmt.format(tc.getJavaUtilDateData()));

    DateTimeFormatter ldtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    assertEquals(ldtFmt.format(localDateTimeVal), ldtFmt.format(tc.getLocalDateTimeData()));

    assertEquals(0, tc.getBigDecimalData().compareTo(iObj.getBigDecimalData()));

    assertArrayEquals(iObj.getImage(), tc.getImage());

    assertEquals(StatusEnum.OPEN, tc.getStatus());

    assertEquals(
        offsetVal.toInstant().truncatedTo(ChronoUnit.MILLIS),
        tc.getOffsetDateTimeData().toInstant().truncatedTo(ChronoUnit.MILLIS));

    assertNotNull(tc.getImage());
    assertNotNull(tc.getClobData());
    assertNotNull(tc.getClobDataStr());
    assertNotNull(tc.getNclobData());
  }

  @Test
  void givenEntityWithAutoGeneratedId_whenInsert_thenSuccess() {
    TypeCheckOracle iObj = new TypeCheckOracle();
    this.sjm.insert(iObj);
    assertNotNull(iObj.getId());
  }

  @Test
  void givenEntityWithBlobClobNull_whenInsert_thenSuccess() {
    TypeCheckOracle obj = new TypeCheckOracle();
    obj.setImage(null);
    obj.setClobData(null);
    obj.setClobDataStr(null);
    obj.setNclobData(null);
    Assertions.assertDoesNotThrow(() -> {
      this.sjm.insert(obj);
    });
  }

  @Test
  void
      givenEntityPropertyJavaTypeForClobAsCharArray_whenInsert_thenExceptionIndicatingClobShouldBeMappedToString() {
    ClobErr obj = new ClobErr();
    char[] charArray = {'J', 'a', 'v', 'a'};
    obj.setClobData(charArray);
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              this.sjm.insert(obj);
            });
    assertTrue(exception.getMessage().contains("java type has to be String for a CLOB mapping"));
  }

  @Test
  void givenOracleSpecificDbColumns_whenUpdate_thenSuccess() {
    TypeCheckOracle iObj = new TypeCheckOracle();
    this.sjm.insert(iObj);

    TypeCheckOracle uObj = this.sjm.findById(TypeCheckOracle.class, iObj.getId());

    var localDateVal = LocalDate.now();
    uObj.setLocalDateData(localDateVal);

    var dateVal = new Date();
    uObj.setJavaUtilDateData(dateVal);

    var localDateTimeVal = LocalDateTime.now();
    uObj.setLocalDateTimeData(localDateTimeVal);

    var bigDecimalVal = new BigDecimal("10.23");
    uObj.setBigDecimalData(bigDecimalVal);

    uObj.setJavaUtilDateTsData(new Date());

    uObj.setImage(new byte[] {10, 20, 30});

    uObj.setStatus(StatusEnum.OPEN);

    var offsetVal = OffsetDateTime.now();
    uObj.setOffsetDateTimeData(offsetVal);

    uObj.setClobData("123456789");
    uObj.setClobDataStr("123456789");
    uObj.setNclobData("nclob123456789");

    this.sjm.update(uObj);

    TypeCheckOracle tc = this.sjm.findById(TypeCheckOracle.class, iObj.getId());

    assertNotNull(tc.getJavaUtilDateTsData());

    SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd");
    assertEquals(localDateVal, tc.getLocalDateData());

    assertEquals(fmt.format(dateVal), fmt.format(tc.getJavaUtilDateData()));

    DateTimeFormatter ldtFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    assertEquals(ldtFmt.format(localDateTimeVal), ldtFmt.format(tc.getLocalDateTimeData()));

    assertEquals(0, tc.getBigDecimalData().compareTo(uObj.getBigDecimalData()));

    assertArrayEquals(uObj.getImage(), tc.getImage());

    assertEquals(StatusEnum.OPEN, tc.getStatus());

    assertEquals(
        offsetVal.toInstant().truncatedTo(ChronoUnit.MILLIS),
        tc.getOffsetDateTimeData().toInstant().truncatedTo(ChronoUnit.MILLIS));

    assertNotNull(tc.getImage());
    assertNotNull(tc.getClobData());
    assertNotNull(tc.getClobDataStr());
    assertNotNull(tc.getNclobData());
  }

  @Test
  void givenEntityWithBlobClobNull_whenUpdate_thenSuccess() {
    TypeCheckOracle obj = new TypeCheckOracle();
    this.sjm.insert(obj);

    TypeCheckOracle tc = this.sjm.findById(TypeCheckOracle.class, obj.getId());

    tc.setImage(null);

    tc.setClobData(null);

    tc.setNclobData(null);

    Assertions.assertDoesNotThrow(() -> {
      this.sjm.update(tc);
    });
  }

  @Test
  void
      givenEntityPropertyJavaTypeForClobAsCharArray_whenUpdate_thenExceptionIndicatingClobShouldBeMappedToString() {
    ClobErr obj = new ClobErr();
    obj.setId(1);
    char[] charArray = {'J', 'a', 'v', 'a'};
    obj.setClobData(charArray);
    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              this.sjm.update(obj);
            });
    assertTrue(exception.getMessage().contains("java type has to be String for a CLOB mapping"));
  }
}
