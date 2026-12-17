package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "vehicle_part")
public class VehiclePart {
  @Id private String model;
  @Id private String year;

  @Id private String partNum;
  @Id private String partSuffix;

  @Column private Integer quantity;

  public VehiclePart() {}

  public VehiclePart(
      String model, String year, String partNum, String partSuffix, Integer quantity) {
    this.model = model;
    this.year = year;
    this.partNum = partNum;
    this.partSuffix = partSuffix;
    this.quantity = quantity;
  }

  public String getModel() {
    return this.model;
  }

  public void setModel(String model) {
    this.model = model;
  }

  public String getYear() {
    return this.year;
  }

  public void setYear(String year) {
    this.year = year;
  }

  public String getPartNum() {
    return this.partNum;
  }

  public void setPartNum(String partNum) {
    this.partNum = partNum;
  }

  public String getPartSuffix() {
    return this.partSuffix;
  }

  public void setPartSuffix(String partSuffix) {
    this.partSuffix = partSuffix;
  }

  public Integer getQuantity() {
    return this.quantity;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }
}
