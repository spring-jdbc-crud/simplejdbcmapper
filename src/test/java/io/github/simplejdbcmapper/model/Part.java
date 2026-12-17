package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "part")
public class Part {
  @Id private String partNum;
  @Id private String partSuffix;
  @Column private String name;
  @Column private String description;

  public Part() {}

  public Part(String partNum, String partSuffix, String name, String description) {
    this.partNum = partNum;
    this.partSuffix = partSuffix;
    this.name = name;
    this.description = description;
  }

  public String getPartNum() {
    return partNum;
  }

  public void setPartNum(String partNum) {
    this.partNum = partNum;
  }

  public String getPartSuffix() {
    return partSuffix;
  }

  public void setPartSuffix(String partSuffix) {
    this.partSuffix = partSuffix;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }
}
