/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.PolicyInfoJSON;

@JSON
public record PolicyInfo(
    TokenExchangePolicyDecision decision,
    Integer decisionDurationMs,
    TokenExchangePolicyEngine engine) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return PolicyInfoJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return PolicyInfoJSON.toJSONBytes(this);
  }
  
  public static PolicyInfo fromJSON(String json) {
    return PolicyInfoJSON.fromJSON(json);
  }
  
  public static PolicyInfo fromJSONBytes(byte[] json) {
    return PolicyInfoJSON.fromJSON(json);
  }

  public static final class Builder {
    private TokenExchangePolicyDecision decision;
    private Integer decisionDurationMs;
    private TokenExchangePolicyEngine engine;
    public Builder decision(TokenExchangePolicyDecision decision) { this.decision = decision; return this; }
    public Builder decisionDurationMs(Integer decisionDurationMs) { this.decisionDurationMs = decisionDurationMs; return this; }
    public Builder engine(TokenExchangePolicyEngine engine) { this.engine = engine; return this; }
    public PolicyInfo build() { return new PolicyInfo(decision, decisionDurationMs, engine); }
  }
}
