/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogChainResponseJSON;

@JSON
public record TokenExchangeAuditLogChainResponse(
    List<TokenExchangeAuditLog> tokenExchangeAuditLogs) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogChainResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogChainResponseJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLogChainResponse fromJSON(String json) {
    return TokenExchangeAuditLogChainResponseJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLogChainResponse fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogChainResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<TokenExchangeAuditLog> tokenExchangeAuditLogs;
    public Builder tokenExchangeAuditLogs(List<TokenExchangeAuditLog> tokenExchangeAuditLogs) { this.tokenExchangeAuditLogs = tokenExchangeAuditLogs; return this; }
    public TokenExchangeAuditLogChainResponse build() { return new TokenExchangeAuditLogChainResponse(tokenExchangeAuditLogs); }
  }
}
