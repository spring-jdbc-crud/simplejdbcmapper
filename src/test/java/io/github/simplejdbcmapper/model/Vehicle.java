package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;
import java.util.ArrayList;
import java.util.List;

@Table(name = "vehicle")
public class Vehicle {
  @Id private String model;
  @Id private String year;

  @Column private String description;

  // this is for toMany test
  List<VehiclePart> vehicleParts = new ArrayList<>();

  // this is for toManyThrough test
  List<Part> parts = new ArrayList<>();

  public Vehicle() {}

  public Vehicle(String model, String year, String description) {
    this.model = model;
    this.year = year;
    this.description = description;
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

  public String getDescription() {
    return this.description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public List<VehiclePart> getVehicleParts() {
    return this.vehicleParts;
  }

  public void setVehicleParts(List<VehiclePart> vehicleParts) {
    this.vehicleParts = vehicleParts;
  }

  public List<Part> getParts() {
    return this.parts;
  }

  public void setParts(List<Part> parts) {
    this.parts = parts;
  }
}
