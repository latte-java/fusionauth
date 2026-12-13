/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogSearchCriteriaJSON;

@JSON
public record TokenExchangeAuditLogSearchCriteria(
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant end,
    UUID exchangerClientId,
    TokenExchangeOutcome outcome,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant start,
    UUID tenantId,
    Integer numberOfResults,
    String orderBy,
    Integer startRow) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogSearchCriteriaJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogSearchCriteriaJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLogSearchCriteria fromJSON(String json) {
    return TokenExchangeAuditLogSearchCriteriaJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLogSearchCriteria fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogSearchCriteriaJSON.fromJSON(json);
  }

  public static final class Builder {
    private Instant end;
    private UUID exchangerClientId;
    private TokenExchangeOutcome outcome;
    private Instant start;
    private UUID tenantId;
    private Integer numberOfResults;
    private String orderBy;
    private Integer startRow;
    public Builder end(Instant end) { this.end = end; return this; }
    public Builder exchangerClientId(UUID exchangerClientId) { this.exchangerClientId = exchangerClientId; return this; }
    public Builder outcome(TokenExchangeOutcome outcome) { this.outcome = outcome; return this; }
    public Builder start(Instant start) { this.start = start; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder numberOfResults(Integer numberOfResults) { this.numberOfResults = numberOfResults; return this; }
    public Builder orderBy(String orderBy) { this.orderBy = orderBy; return this; }
    public Builder startRow(Integer startRow) { this.startRow = startRow; return this; }
    public TokenExchangeAuditLogSearchCriteria build() { return new TokenExchangeAuditLogSearchCriteria(end, exchangerClientId, outcome, start, tenantId, numberOfResults, orderBy, startRow); }
  }
}
