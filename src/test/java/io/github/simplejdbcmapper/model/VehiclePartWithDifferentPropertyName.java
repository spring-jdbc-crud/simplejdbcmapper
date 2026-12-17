package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "anything")
public class VehiclePartWithDifferentPropertyName {
  @Id private String ymodel;
  @Id private String xyear;

  @Id private String xpartNum;
  @Id private String ypartSuffix;

  @Column private Integer quantity;

  public VehiclePartWithDifferentPropertyName() {}

  public VehiclePartWithDifferentPropertyName(
      String model, String year, String partNum, String partSuffix) {
    this.ymodel = model;
    this.xyear = year;
    this.xpartNum = partNum;
    this.ypartSuffix = partSuffix;
  }

  public String getYmodel() {
    return this.ymodel;
  }

  public void setYmodel(String ymodel) {
    this.ymodel = ymodel;
  }

  public String getXyear() {
    return this.xyear;
  }

  public void setXyear(String xyear) {
    this.xyear = xyear;
  }

  public String getXpartNum() {
    return this.xpartNum;
  }

  public void setXpartNum(String xpartNum) {
    this.xpartNum = xpartNum;
  }

  public String getYpartSuffix() {
    return this.ypartSuffix;
  }

  public void setYpartSuffix(String ypartSuffix) {
    this.ypartSuffix = ypartSuffix;
  }

  public Integer getQuantity() {
    return this.quantity;
  }

  public void setQuantity(Integer quantity) {
    this.quantity = quantity;
  }
}
