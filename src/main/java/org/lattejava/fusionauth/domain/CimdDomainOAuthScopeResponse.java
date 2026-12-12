/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainOAuthScopeResponseJSON;

@JSON
public record CimdDomainOAuthScopeResponse(
    CimdDomainOAuthScope scope) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainOAuthScopeResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainOAuthScopeResponseJSON.toJSONBytes(this);
  }
  
  public static CimdDomainOAuthScopeResponse fromJSON(String json) {
    return CimdDomainOAuthScopeResponseJSON.fromJSON(json);
  }
  
  public static CimdDomainOAuthScopeResponse fromJSONBytes(byte[] json) {
    return CimdDomainOAuthScopeResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdDomainOAuthScope scope;
    public Builder scope(CimdDomainOAuthScope scope) { this.scope = scope; return this; }
    public CimdDomainOAuthScopeResponse build() { return new CimdDomainOAuthScopeResponse(scope); }
  }
}
