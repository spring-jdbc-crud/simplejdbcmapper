package io.github.simplejdbcmapper.model;

import io.github.simplejdbcmapper.annotation.Column;
import io.github.simplejdbcmapper.annotation.Id;
import io.github.simplejdbcmapper.annotation.Table;

@Table(name = "tax_profile")
public class TaxProfile {

  @Id private Integer companyId;
  @Id private Integer employeeId;
  @Column private String taxCode;
  @Column private String filingStatus;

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

  public String getTaxCode() {
    return this.taxCode;
  }

  public void setTaxCode(String taxCode) {
    this.taxCode = taxCode;
  }

  public String getFilingStatus() {
    return this.filingStatus;
  }

  public void setFilingStatus(String filingStatus) {
    this.filingStatus = filingStatus;
  }
}
