/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogSearchRequestJSON;

@JSON
public record TokenExchangeAuditLogSearchRequest(
    TokenExchangeAuditLogSearchCriteria search) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogSearchRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogSearchRequestJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLogSearchRequest fromJSON(String json) {
    return TokenExchangeAuditLogSearchRequestJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLogSearchRequest fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogSearchRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private TokenExchangeAuditLogSearchCriteria search;
    public Builder search(TokenExchangeAuditLogSearchCriteria search) { this.search = search; return this; }
    public TokenExchangeAuditLogSearchRequest build() { return new TokenExchangeAuditLogSearchRequest(search); }
  }
}
