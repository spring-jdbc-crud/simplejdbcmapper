package io.github.simplejdbcmapper.model;

public enum StatusEnum {
  OPEN,
  CLOSED;

  @Override
  public String toString() {
    // just to make sure code uses name() and not toString()
    return this.name() + "x";
  }
}
