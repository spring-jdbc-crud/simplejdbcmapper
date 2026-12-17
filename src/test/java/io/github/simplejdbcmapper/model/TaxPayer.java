package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "tax_payer")
public class TaxPayer {
  @Id private Integer companyId;
  @Id private Integer employeeId;
  @Column private String fullName;

  private TaxProfile taxProfile;

  public Integer getCompanyId() {
    return this.companyId;
  }

  public void setCompanyId(Integer companyId) {
    this.companyId = companyId;
  }

  public Integer getEmployeeId() {
    return this.employeeId;
  }

  public void setEmployeeId(Integer employeeId) {
    this.employeeId = employeeId;
  }

  public String getFullName() {
    return this.fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public TaxProfile getTaxProfile() {
    return this.taxProfile;
  }

  public void setTaxProfile(TaxProfile taxProfile) {
    this.taxProfile = taxProfile;
  }
}
