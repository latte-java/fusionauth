/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainOAuthScopeRequestJSON;

@JSON
public record CimdDomainOAuthScopeRequest(
    CimdDomainOAuthScope scope) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainOAuthScopeRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainOAuthScopeRequestJSON.toJSONBytes(this);
  }
  
  public static CimdDomainOAuthScopeRequest fromJSON(String json) {
    return CimdDomainOAuthScopeRequestJSON.fromJSON(json);
  }
  
  public static CimdDomainOAuthScopeRequest fromJSONBytes(byte[] json) {
    return CimdDomainOAuthScopeRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdDomainOAuthScope scope;
    public Builder scope(CimdDomainOAuthScope scope) { this.scope = scope; return this; }
    public CimdDomainOAuthScopeRequest build() { return new CimdDomainOAuthScopeRequest(scope); }
  }
}
