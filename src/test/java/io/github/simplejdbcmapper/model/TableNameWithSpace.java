package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.IdType;
import io.github.simplejdbcmapper.annotation.Table;
import java.util.List;

@Table(name = "tableName with space", quoted = true)
public class TableNameWithSpace {
  @Column(name = "id with space")
  @Id(type = IdType.AUTO_GENERATED)
  private Long id;

  @Id private StatusEnum groupEnum;

  @Column(name = "columnName with space")
  private String columnNameWithSpace;

  @Column(name = "columnNameMixedCase")
  String columnNameMixedCase;

  @Column String userName;

  List<RelatedToTablenamewithspace> relations;

  public Long getId() {
    return this.id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public StatusEnum getGroupEnum() {
    return this.groupEnum;
  }

  public void setGroupEnum(StatusEnum groupEnum) {
    this.groupEnum = groupEnum;
  }

  public String getColumnNameWithSpace() {
    return this.columnNameWithSpace;
  }

  public void setColumnNameWithSpace(String columnNameWithSpace) {
    this.columnNameWithSpace = columnNameWithSpace;
  }

  public String getColumnNameMixedCase() {
    return this.columnNameMixedCase;
  }

  public void setColumnNameMixedCase(String columnNameMixedCase) {
    this.columnNameMixedCase = columnNameMixedCase;
  }

  public String getUserName() {
    return this.userName;
  }

  public void setUserName(String userName) {
    this.userName = userName;
  }

  public List<RelatedToTablenamewithspace> getRelations() {
    return this.relations;
  }

  public void setRelations(List<RelatedToTablenamewithspace> relations) {
    this.relations = relations;
  }
}
