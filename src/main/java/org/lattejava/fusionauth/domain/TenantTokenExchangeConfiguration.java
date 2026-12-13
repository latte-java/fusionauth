/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TenantTokenExchangeConfigurationJSON;

@JSON
public record TenantTokenExchangeConfiguration(
    List<String> allowedIssuers,
    Boolean debug,
    Integer maxClaimDepth,
    TokenExchangePolicyEngine policyEngine,
    UUID policyEngineLambdaId,
    UUID populateLambdaId,
    Boolean enabled) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TenantTokenExchangeConfigurationJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TenantTokenExchangeConfigurationJSON.toJSONBytes(this);
  }
  
  public static TenantTokenExchangeConfiguration fromJSON(String json) {
    return TenantTokenExchangeConfigurationJSON.fromJSON(json);
  }
  
  public static TenantTokenExchangeConfiguration fromJSONBytes(byte[] json) {
    return TenantTokenExchangeConfigurationJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<String> allowedIssuers;
    private Boolean debug;
    private Integer maxClaimDepth;
    private TokenExchangePolicyEngine policyEngine;
    private UUID policyEngineLambdaId;
    private UUID populateLambdaId;
    private Boolean enabled;
    public Builder allowedIssuers(List<String> allowedIssuers) { this.allowedIssuers = allowedIssuers; return this; }
    public Builder debug(Boolean debug) { this.debug = debug; return this; }
    public Builder maxClaimDepth(Integer maxClaimDepth) { this.maxClaimDepth = maxClaimDepth; return this; }
    public Builder policyEngine(TokenExchangePolicyEngine policyEngine) { this.policyEngine = policyEngine; return this; }
    public Builder policyEngineLambdaId(UUID policyEngineLambdaId) { this.policyEngineLambdaId = policyEngineLambdaId; return this; }
    public Builder populateLambdaId(UUID populateLambdaId) { this.populateLambdaId = populateLambdaId; return this; }
    public Builder enabled(Boolean enabled) { this.enabled = enabled; return this; }
    public TenantTokenExchangeConfiguration build() { return new TenantTokenExchangeConfiguration(allowedIssuers, debug, maxClaimDepth, policyEngine, policyEngineLambdaId, populateLambdaId, enabled); }
  }
}
