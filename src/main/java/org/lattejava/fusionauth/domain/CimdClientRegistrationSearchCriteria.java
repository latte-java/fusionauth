/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationSearchCriteriaJSON;

@JSON
public record CimdClientRegistrationSearchCriteria(
    UUID cimdDomainId,
    String clientId,
    UUID tenantId,
    Integer numberOfResults,
    String orderBy,
    Integer startRow) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationSearchCriteriaJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationSearchCriteriaJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistrationSearchCriteria fromJSON(String json) {
    return CimdClientRegistrationSearchCriteriaJSON.fromJSON(json);
  }
  
  public static CimdClientRegistrationSearchCriteria fromJSONBytes(byte[] json) {
    return CimdClientRegistrationSearchCriteriaJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID cimdDomainId;
    private String clientId;
    private UUID tenantId;
    private Integer numberOfResults;
    private String orderBy;
    private Integer startRow;
    public Builder cimdDomainId(UUID cimdDomainId) { this.cimdDomainId = cimdDomainId; return this; }
    public Builder clientId(String clientId) { this.clientId = clientId; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder numberOfResults(Integer numberOfResults) { this.numberOfResults = numberOfResults; return this; }
    public Builder orderBy(String orderBy) { this.orderBy = orderBy; return this; }
    public Builder startRow(Integer startRow) { this.startRow = startRow; return this; }
    public CimdClientRegistrationSearchCriteria build() { return new CimdClientRegistrationSearchCriteria(cimdDomainId, clientId, tenantId, numberOfResults, orderBy, startRow); }
  }
}
