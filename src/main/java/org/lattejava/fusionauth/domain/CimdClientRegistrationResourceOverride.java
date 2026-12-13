/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationResourceOverrideJSON;

@JSON
public record CimdClientRegistrationResourceOverride(
    ProvidedScopePolicy providedScopePolicy,
    List<ApplicationOAuthScope> scopes) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationResourceOverrideJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationResourceOverrideJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistrationResourceOverride fromJSON(String json) {
    return CimdClientRegistrationResourceOverrideJSON.fromJSON(json);
  }
  
  public static CimdClientRegistrationResourceOverride fromJSONBytes(byte[] json) {
    return CimdClientRegistrationResourceOverrideJSON.fromJSON(json);
  }

  public static final class Builder {
    private ProvidedScopePolicy providedScopePolicy;
    private List<ApplicationOAuthScope> scopes;
    public Builder providedScopePolicy(ProvidedScopePolicy providedScopePolicy) { this.providedScopePolicy = providedScopePolicy; return this; }
    public Builder scopes(List<ApplicationOAuthScope> scopes) { this.scopes = scopes; return this; }
    public CimdClientRegistrationResourceOverride build() { return new CimdClientRegistrationResourceOverride(providedScopePolicy, scopes); }
  }
}
