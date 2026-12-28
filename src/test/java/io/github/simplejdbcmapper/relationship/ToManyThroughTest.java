package io.github.simplejdbcmapper.relationship;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.simplejdbcmapper.core.AbstractIntegrationTest;
import io.github.simplejdbcmapper.core.MultiEntity;
import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import io.github.simplejdbcmapper.model.Employee;
import io.github.simplejdbcmapper.model.EmployeeSkill;
import io.github.simplejdbcmapper.model.EmployeeSkill2;
import io.github.simplejdbcmapper.model.EmployeeSkill3;
import io.github.simplejdbcmapper.model.Part;
import io.github.simplejdbcmapper.model.Skill;
import io.github.simplejdbcmapper.model.Vehicle;
import io.github.simplejdbcmapper.model.VehiclePart;
import io.github.simplejdbcmapper.model.VehiclePartWithDifferentPropertyName;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ToManyThroughTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  static Relationship vehicleToManyPartThrough =
      Relationship.type(Vehicle.class)
          .toMany(Part.class)
          .through(
              VehiclePart.class,
              new JoinProperties("model", "model").add("year", "year"),
              new JoinProperties("partNum", "partNum").add("partSuffix", "partSuffix"))
          .populate("parts");

  @Test
  void givenEntitesWithCompositeIds_whenOneToManyThroughWithQuery_thenSuccess() {

    MultiEntity multiEntity =
        new MultiEntity(Vehicle.class, "v").add(VehiclePart.class, "vp").add(Part.class, "p");
    String sql =
        """
          SELECT %s
          FROM vehicle v
          JOIN vehicle_part vp
              ON v.model = vp.model
              AND v.year = vp.year
          JOIN part p
              ON vp.part_num = p.part_num
              AND vp.part_suffix = p.part_suffix
          ORDER BY v.model, v.year, p.part_num, p.part_suffix
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper rm =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Vehicle> list = rm.assemble(vehicleToManyPartThrough).getList(Vehicle.class);

    assertEquals(4, list.get(0).getParts().size());
    assertEquals(2, list.get(1).getParts().size());

    assertEquals("f150", list.get(0).getModel());
    assertEquals("2026", list.get(0).getYear());
    assertEquals("ford truck", list.get(0).getDescription());
    assertEquals("mustang", list.get(1).getModel());
    assertEquals("2027", list.get(1).getYear());
    assertEquals("muscle car", list.get(1).getDescription());

    // f150 parts
    assertEquals("part01", list.get(0).getParts().get(0).getPartNum());
    assertEquals("part01-suffix", list.get(0).getParts().get(0).getPartSuffix());
    assertEquals("part04", list.get(0).getParts().get(3).getPartNum());
    assertEquals("part04-suffix", list.get(0).getParts().get(3).getPartSuffix());

    // mustang parts
    assertEquals("part04", list.get(1).getParts().get(0).getPartNum());
    assertEquals("part04-suffix", list.get(1).getParts().get(0).getPartSuffix());
    assertEquals("part05", list.get(1).getParts().get(1).getPartNum());
    assertEquals("part05-suffix", list.get(1).getParts().get(1).getPartSuffix());
  }

  @Test
  void givenEntitesWithCompositeIdsWithDifferentPropertyNames_whenOneToManyThrough_thenSuccess() {

    List<Vehicle> vList = new ArrayList<>();
    vList.add(new Vehicle("f150", "2020", "Ford truck"));

    List<VehiclePartWithDifferentPropertyName> vpList = new ArrayList<>();
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part01", "part01-suffix"));
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part02", "part02-suffix"));
    vpList.add(new VehiclePartWithDifferentPropertyName("f150", "2020", "part03", "part03-suffix"));

    List<Part> pList = new ArrayList<>();
    pList.add(new Part("part01", "part01-suffix", "part01-name", "part01-description"));
    pList.add(new Part("part02", "part02-suffix", "part02-name", "part02-description"));
    pList.add(new Part("part03", "part03-suffix", "part03-name", "part03-description"));

    RelationshipMapper rm = new RelationshipMapper();
    rm.addEntityResult(Vehicle.class, vList);
    rm.addEntityResult(VehiclePartWithDifferentPropertyName.class, vpList);
    rm.addEntityResult(Part.class, pList);

    Relationship vehicleToManyVehiclePart2 =
        Relationship.type(Vehicle.class)
            .toMany(Part.class)
            .through(
                VehiclePartWithDifferentPropertyName.class,
                new JoinProperties("model", "ymodel").add("year", "xyear"),
                new JoinProperties("partNum", "xpartNum").add("partSuffix", "ypartSuffix"))
            .populate("parts");

    List<Vehicle> list = rm.assemble(vehicleToManyVehiclePart2).getList(Vehicle.class);

    assertEquals(3, list.get(0).getParts().size());
  }

  @Test
  void givenInvalidThroughDetails_whenConstructingToManyThrough_thenException() {
    List<Employee> employees = this.sjm.findAll(Employee.class);
    List<Skill> skills = this.sjm.findAll(Skill.class);
    List<EmployeeSkill> employeeSkillList = this.sjm.findAll(EmployeeSkill.class);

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
                  .through(EmployeeSkill.class, null, "skillId");
            });
    assertTrue(exception.getMessage().contains("fkPropertyToMainObjId must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Employee.class)
                  .toMany(Skill.class)
                  .through(EmployeeSkill.class, "employeeId", null);
            });
    assertTrue(exception.getMessage().contains("fkPropertyToRelatedObjId must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Employee.class)
                      .toMany(Skill.class)
                      .through(EmployeeSkill.class, "x", "skillId")
                      .populate("skills"));
            });
    assertTrue(exception.getMessage().contains("does not exist for"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Employee.class)
                      .toMany(Skill.class)
                      .through(EmployeeSkill.class, "employeeId", "x")
                      .populate("skills"));
            });
    assertTrue(exception.getMessage().contains("does not exist for"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Employee.class)
                  .toMany(Skill.class)
                  .through(Employee.class, "employeeId", "skillId");
            });
    assertTrue(
        exception.getMessage().contains("throughType cannot be same as mainType or relatedType"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              Relationship.type(Employee.class)
                  .toMany(Skill.class)
                  .through(Skill.class, "employeeId", "skillId");
            });
    assertTrue(
        exception.getMessage().contains("throughType cannot be same as mainType or relatedType"));
  }

  @Test
  void givenInvalidPopulateDetails_whenConstructingToManyThrough_thenException() {
    List<Employee> employees = this.sjm.findAll(Employee.class);
    List<Skill> skills = this.sjm.findAll(Skill.class);
    List<EmployeeSkill> employeeSkillList = this.sjm.findAll(EmployeeSkill.class);

    RelationshipMapper relMapper = new RelationshipMapper();
    relMapper.addEntityResult(Employee.class, employees, "id");
    relMapper.addEntityResult(Skill.class, skills, "id");
    relMapper.addEntityResult(EmployeeSkill.class, employeeSkillList, "id");

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Employee.class)
                      .toMany(Skill.class)
                      .through(EmployeeSkill.class, "employeeId", "skillId")
                      .populate(null));
            });
    assertTrue(exception.getMessage().contains("mainObjPropertyToPopulate must not be null"));

    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Employee.class)
                      .toMany(Skill.class)
                      .through(EmployeeSkill.class, "employeeId", "skillId")
                      .populate("x"));
            });
    assertTrue(exception.getMessage().contains("Invalid argument. Property name"));

    // type mismatch ie property last name exits but its not a list
    exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper.assemble(
                  Relationship.type(Employee.class)
                      .toMany(Skill.class)
                      .through(EmployeeSkill.class, "employeeId", "skillId")
                      .populate("lastName"));
            });
    assertInstanceOf(ClassCastException.class, exception.getCause());
  }

  @Test
  void givenValidDetails_whenConstructingToManyThroughFromQueryResults_thenSuccess() {

    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        SELECT %s
        FROM employee emp
        LEFT JOIN employee_skill es ON emp.id = es.employee_id
        LEFT JOIN skill s ON es.skill_id = s.id
        WHERE emp.id <= 4
        ORDER BY emp.id, s.name
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Relationship empToManySkills =
        Relationship.type(Employee.class)
            .toMany(Skill.class)
            .through(EmployeeSkill.class, "employeeId", "skillId")
            .populate("skills");

    List<Employee> employees = relMapper.assemble(empToManySkills).getList(Employee.class);

    assertEquals(4, employees.size());
    assertEquals(2, employees.get(0).getSkills().size(), "emp 1 size failed");
    assertEquals(0, employees.get(1).getSkills().size(), "emp 2 size failed");
    assertEquals(3, employees.get(2).getSkills().size(), "emp 3 size failed");
    assertEquals(0, employees.get(3).getSkills().size(), "emp 4 size failed");

    assertEquals(
        "java", employees.get(0).getSkills().get(0).getName(), "emp id 1 first skill failed");

    assertEquals(
        "typescript", employees.get(2).getSkills().get(2).getName(), "emp id 2 last skill failed");
  }

  @Test
  void givenResultListsThatHaveNullEntries_whenAssemblingToManyThrough_thenStillSuccess() {

    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        SELECT %s
        FROM employee emp
        LEFT JOIN employee_skill es ON emp.id = es.employee_id
        LEFT JOIN skill s ON es.skill_id = s.id
        WHERE emp.id <= 4
        ORDER BY emp.id, s.id
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Employee> employees = relMapper.getList(Employee.class);
    employees.add(1, null);
    List<EmployeeSkill> employeeSkillList = relMapper.getList(EmployeeSkill.class);
    employeeSkillList.add(0, null);

    List<Skill> skills = relMapper.getList(Skill.class);
    skills.add(2, null);

    employees =
        relMapper
            .assemble(
                Relationship.type(Employee.class)
                    .toMany(Skill.class)
                    .through(EmployeeSkill.class, "employeeId", "skillId")
                    .populate("skills"))
            .getList(Employee.class);

    assertEquals("ruby", employees.get(3).getSkills().get(2).getName());
  }

  @Test
  void
      givenEntityResultListsWithUnInitializedEntities_whenAssemblingToManyThrough_thenStillSuccess() {

    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        	SELECT %s
        	FROM employee emp
        	LEFT JOIN employee_skill es ON emp.id = es.employee_id
        	LEFT JOIN skill s ON es.skill_id = s.id
        	WHERE emp.id <= 4 ORDER BY emp.id, s.id
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Employee> employees = relMapper.getList(Employee.class);
    employees.add(1, new Employee());
    List<EmployeeSkill> employeeSkillList = relMapper.getList(EmployeeSkill.class);
    employeeSkillList.add(0, new EmployeeSkill());

    List<Skill> skills = relMapper.getList(Skill.class);
    skills.add(2, new Skill());

    employees =
        relMapper
            .assemble(
                Relationship.type(Employee.class)
                    .toMany(Skill.class)
                    .through(EmployeeSkill.class, "employeeId", "skillId")
                    .populate("skills"))
            .getList(Employee.class);

    assertEquals("ruby", employees.get(3).getSkills().get(2).getName());
  }

  @Test
  void givenQueryThatReturnsEmptyList_whenAssemblingToManyThrough_thenStillSuccess() {

    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        SELECT %s
        FROM employee emp
        LEFT JOIN employee_skill es ON emp.id = es.employee_id
        LEFT JOIN skill s ON es.skill_id = s.id
        WHERE emp.id < 0 ORDER BY emp.id, s.id
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    List<Employee> employees = relMapper.getList(Employee.class);
    List<EmployeeSkill> employeeSkillList = relMapper.getList(EmployeeSkill.class);
    List<Skill> skills = relMapper.getList(Skill.class);

    assertEquals(0, employees.size());
    assertEquals(0, employeeSkillList.size());
    assertEquals(0, skills.size());

    Relationship empToManySkills =
        Relationship.type(Employee.class)
            .toMany(Skill.class)
            .through(EmployeeSkill.class, "employeeId", "skillId")
            .populate("skills");
    assertDoesNotThrow(() -> {
      relMapper.assemble(empToManySkills);
    });

    employees = relMapper.assemble(empToManySkills).getList(Employee.class);

    assertEquals(0, employees.size());
  }

  @Test
  void
      givenTypeMismatchBetweenMainObjIdAndThroughObjCorrespondingForeignKey_whenConstructingToManyThrough_thenException() {
    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill2.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        SELECT %s
        FROM employee emp
        LEFT JOIN employee_skill es ON emp.id = es.employee_id
        LEFT JOIN skill s ON es.skill_id = s.id
        WHERE emp.id <= 4
        ORDER BY emp.id, s.name
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper
                  .assemble(
                      Relationship.type(Employee.class)
                          .toMany(Skill.class)
                          .through(EmployeeSkill2.class, "employeeId", "skillId")
                          .populate("skills"))
                  .getList(Employee.class);
            });

    assertTrue(exception.getMessage().contains("Conflicting property types"));
  }

  @Test
  void
      givenTypeMismatchBetweenRelatedObjIdAndThroughObjCorrespondingForeignKey_whenConstructingToManyThrough_thenException() {
    MultiEntity multiEntity =
        new MultiEntity()
            .add(Employee.class, "emp")
            .add(EmployeeSkill3.class, "es")
            .add(Skill.class, "s");

    String sql =
        """
        SELECT %s
        FROM employee emp
        LEFT JOIN employee_skill es ON emp.id = es.employee_id
        LEFT JOIN skill s ON es.skill_id = s.id
        WHERE emp.id <= 4
        ORDER BY emp.id, s.name
        """
            .formatted(this.sjm.getSqlColumns(multiEntity));

    RelationshipMapper relMapper =
        this.sjm.getJdbcTemplate().query(sql, this.sjm.resultSetExtractor(multiEntity));

    Exception exception =
        Assertions.assertThrows(
            Exception.class,
            () -> {
              relMapper
                  .assemble(
                      Relationship.type(Employee.class)
                          .toMany(Skill.class)
                          .through(EmployeeSkill3.class, "employeeId", "skillId")
                          .populate("skills"))
                  .getList(Employee.class);
            });

    assertTrue(exception.getMessage().contains("Conflicting property types"));
  }
}
