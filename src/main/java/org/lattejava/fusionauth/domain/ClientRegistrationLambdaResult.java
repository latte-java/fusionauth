/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.ClientRegistrationLambdaResultJSON;

@JSON
public record ClientRegistrationLambdaResult(
    CimdClientRegistrationDecision decision,
    UUID jwtPopulateLambdaId,
    ProvidedScopePolicy providedScopePolicy,
    List<CimdDomainOAuthScope> scopes,
    Integer ttlInSeconds) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return ClientRegistrationLambdaResultJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return ClientRegistrationLambdaResultJSON.toJSONBytes(this);
  }
  
  public static ClientRegistrationLambdaResult fromJSON(String json) {
    return ClientRegistrationLambdaResultJSON.fromJSON(json);
  }
  
  public static ClientRegistrationLambdaResult fromJSONBytes(byte[] json) {
    return ClientRegistrationLambdaResultJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdClientRegistrationDecision decision;
    private UUID jwtPopulateLambdaId;
    private ProvidedScopePolicy providedScopePolicy;
    private List<CimdDomainOAuthScope> scopes;
    private Integer ttlInSeconds;
    public Builder decision(CimdClientRegistrationDecision decision) { this.decision = decision; return this; }
    public Builder jwtPopulateLambdaId(UUID jwtPopulateLambdaId) { this.jwtPopulateLambdaId = jwtPopulateLambdaId; return this; }
    public Builder providedScopePolicy(ProvidedScopePolicy providedScopePolicy) { this.providedScopePolicy = providedScopePolicy; return this; }
    public Builder scopes(List<CimdDomainOAuthScope> scopes) { this.scopes = scopes; return this; }
    public Builder ttlInSeconds(Integer ttlInSeconds) { this.ttlInSeconds = ttlInSeconds; return this; }
    public ClientRegistrationLambdaResult build() { return new ClientRegistrationLambdaResult(decision, jwtPopulateLambdaId, providedScopePolicy, scopes, ttlInSeconds); }
  }
}
