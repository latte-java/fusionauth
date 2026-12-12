/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.PolicyLambdaResultJSON;

@JSON
public record PolicyLambdaResult(
    TokenExchangePolicyDecision decision,
    Denial denial,
    Granted granted) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return PolicyLambdaResultJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return PolicyLambdaResultJSON.toJSONBytes(this);
  }
  
  public static PolicyLambdaResult fromJSON(String json) {
    return PolicyLambdaResultJSON.fromJSON(json);
  }
  
  public static PolicyLambdaResult fromJSONBytes(byte[] json) {
    return PolicyLambdaResultJSON.fromJSON(json);
  }

  public static final class Builder {
    private TokenExchangePolicyDecision decision;
    private Denial denial;
    private Granted granted;
    public Builder decision(TokenExchangePolicyDecision decision) { this.decision = decision; return this; }
    public Builder denial(Denial denial) { this.denial = denial; return this; }
    public Builder granted(Granted granted) { this.granted = granted; return this; }
    public PolicyLambdaResult build() { return new PolicyLambdaResult(decision, denial, granted); }
  }
}
