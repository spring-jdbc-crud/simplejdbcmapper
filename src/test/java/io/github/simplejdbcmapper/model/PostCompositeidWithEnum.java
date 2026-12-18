package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.IdType;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "post_compositeid_with_enum")
public class PostCompositeidWithEnum {
  @Id(type = IdType.AUTO_GENERATED)
  private Long id;

  @Id private StatusEnum groupEnum;

  @Column private String title;

  @Column private String message;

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

  public String getTitle() {
    return this.title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getMessage() {
    return this.message;
  }

  public void setMessage(String message) {
    this.message = message;
  }
}
