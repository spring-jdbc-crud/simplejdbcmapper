package io.github.simplejdbcmapper.model;

public enum StatusEnum {
  OPEN,
  CLOSED;

  @Override
  public String toString() {
    // just to make sure code use name() instead of toString()
    return this.name() + "x";
  }
}
