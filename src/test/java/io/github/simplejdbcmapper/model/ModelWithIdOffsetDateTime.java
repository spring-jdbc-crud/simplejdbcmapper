package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;
import java.sql.Types;
import java.time.OffsetDateTime;

@Table(name = "id_offsetdatetime")
public class ModelWithIdOffsetDateTime {

  @Id
  @Column(sqlType = Types.TIMESTAMP_WITH_TIMEZONE)
  private OffsetDateTime id;

  @Column private String comments;

  public OffsetDateTime getId() {
    return id;
  }

  public void setId(OffsetDateTime id) {
    this.id = id;
  }

  public String getComments() {
    return comments;
  }

  public void setComments(String comments) {
    this.comments = comments;
  }
}
