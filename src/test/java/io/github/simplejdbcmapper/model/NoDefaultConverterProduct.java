package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "product")
public class NoDefaultConverterProduct {
  @Id private Integer id;

  // There is no converter for char[]
  @Column private char[] name;

  public Integer getId() {
    return this.id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public char[] getName() {
    return this.name;
  }

  public void setName(char[] name) {
    this.name = name;
  }
}
