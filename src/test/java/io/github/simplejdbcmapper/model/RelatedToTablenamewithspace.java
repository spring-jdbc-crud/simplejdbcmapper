package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.IdType;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "related_to_tablenamewithspace")
public class RelatedToTablenamewithspace {
  @Id(type = IdType.AUTO_GENERATED)
  Long id;

  @Column Long tablenamewithspaceId;
  @Column StatusEnum groupEnum;
  @Column String description;

  public Long getId() {
    return this.id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getTablenamewithspaceId() {
    return this.tablenamewithspaceId;
  }

  public void setTablenamewithspaceId(Long tablenamewithspaceId) {
    this.tablenamewithspaceId = tablenamewithspaceId;
  }

  public StatusEnum getGroupEnum() {
    return this.groupEnum;
  }

  public void setGroupEnum(StatusEnum groupEnum) {
    this.groupEnum = groupEnum;
  }

  public String getDescription() {
    return this.description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}
