/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.IssuedTokenInfoJSON;

@JSON
public record IssuedTokenInfo(
    TokenExchangeDelegationSemantics delegationSemantics,
    List<String> grantedAudience,
    String grantedScope,
    String jti) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return IssuedTokenInfoJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return IssuedTokenInfoJSON.toJSONBytes(this);
  }
  
  public static IssuedTokenInfo fromJSON(String json) {
    return IssuedTokenInfoJSON.fromJSON(json);
  }
  
  public static IssuedTokenInfo fromJSONBytes(byte[] json) {
    return IssuedTokenInfoJSON.fromJSON(json);
  }

  public static final class Builder {
    private TokenExchangeDelegationSemantics delegationSemantics;
    private List<String> grantedAudience;
    private String grantedScope;
    private String jti;
    public Builder delegationSemantics(TokenExchangeDelegationSemantics delegationSemantics) { this.delegationSemantics = delegationSemantics; return this; }
    public Builder grantedAudience(List<String> grantedAudience) { this.grantedAudience = grantedAudience; return this; }
    public Builder grantedScope(String grantedScope) { this.grantedScope = grantedScope; return this; }
    public Builder jti(String jti) { this.jti = jti; return this; }
    public IssuedTokenInfo build() { return new IssuedTokenInfo(delegationSemantics, grantedAudience, grantedScope, jti); }
  }
}
