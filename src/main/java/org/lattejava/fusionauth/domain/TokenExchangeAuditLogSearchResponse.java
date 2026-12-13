/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogSearchResponseJSON;

@JSON
public record TokenExchangeAuditLogSearchResponse(
    List<TokenExchangeAuditLog> tokenExchangeAuditLogs,
    Long total) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogSearchResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogSearchResponseJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLogSearchResponse fromJSON(String json) {
    return TokenExchangeAuditLogSearchResponseJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLogSearchResponse fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogSearchResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<TokenExchangeAuditLog> tokenExchangeAuditLogs;
    private Long total;
    public Builder tokenExchangeAuditLogs(List<TokenExchangeAuditLog> tokenExchangeAuditLogs) { this.tokenExchangeAuditLogs = tokenExchangeAuditLogs; return this; }
    public Builder total(Long total) { this.total = total; return this; }
    public TokenExchangeAuditLogSearchResponse build() { return new TokenExchangeAuditLogSearchResponse(tokenExchangeAuditLogs, total); }
  }
}
