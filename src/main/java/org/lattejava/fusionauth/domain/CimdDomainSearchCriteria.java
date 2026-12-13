/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainSearchCriteriaJSON;

@JSON
public record CimdDomainSearchCriteria(
    String domain,
    String name,
    UUID tenantId,
    Integer numberOfResults,
    String orderBy,
    Integer startRow) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainSearchCriteriaJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainSearchCriteriaJSON.toJSONBytes(this);
  }
  
  public static CimdDomainSearchCriteria fromJSON(String json) {
    return CimdDomainSearchCriteriaJSON.fromJSON(json);
  }
  
  public static CimdDomainSearchCriteria fromJSONBytes(byte[] json) {
    return CimdDomainSearchCriteriaJSON.fromJSON(json);
  }

  public static final class Builder {
    private String domain;
    private String name;
    private UUID tenantId;
    private Integer numberOfResults;
    private String orderBy;
    private Integer startRow;
    public Builder domain(String domain) { this.domain = domain; return this; }
    public Builder name(String name) { this.name = name; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder numberOfResults(Integer numberOfResults) { this.numberOfResults = numberOfResults; return this; }
    public Builder orderBy(String orderBy) { this.orderBy = orderBy; return this; }
    public Builder startRow(Integer startRow) { this.startRow = startRow; return this; }
    public CimdDomainSearchCriteria build() { return new CimdDomainSearchCriteria(domain, name, tenantId, numberOfResults, orderBy, startRow); }
  }
}
