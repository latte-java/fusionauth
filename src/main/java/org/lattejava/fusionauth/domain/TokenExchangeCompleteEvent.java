/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeCompleteEventJSON;

@JSON
public record TokenExchangeCompleteEvent(
    Map<String, Object> actChain,
    UUID exchangerClientId,
    String intent,
    IssuedTokenInfo issuedToken,
    TokenExchangeOutcome outcome,
    PolicyInfo policy,
    List<String> requestedAudience,
    SubjectTokenInfo subjectToken) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeCompleteEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeCompleteEventJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeCompleteEvent fromJSON(String json) {
    return TokenExchangeCompleteEventJSON.fromJSON(json);
  }
  
  public static TokenExchangeCompleteEvent fromJSONBytes(byte[] json) {
    return TokenExchangeCompleteEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Map<String, Object> actChain;
    private UUID exchangerClientId;
    private String intent;
    private IssuedTokenInfo issuedToken;
    private TokenExchangeOutcome outcome;
    private PolicyInfo policy;
    private List<String> requestedAudience;
    private SubjectTokenInfo subjectToken;
    public Builder actChain(Map<String, Object> actChain) { this.actChain = actChain; return this; }
    public Builder exchangerClientId(UUID exchangerClientId) { this.exchangerClientId = exchangerClientId; return this; }
    public Builder intent(String intent) { this.intent = intent; return this; }
    public Builder issuedToken(IssuedTokenInfo issuedToken) { this.issuedToken = issuedToken; return this; }
    public Builder outcome(TokenExchangeOutcome outcome) { this.outcome = outcome; return this; }
    public Builder policy(PolicyInfo policy) { this.policy = policy; return this; }
    public Builder requestedAudience(List<String> requestedAudience) { this.requestedAudience = requestedAudience; return this; }
    public Builder subjectToken(SubjectTokenInfo subjectToken) { this.subjectToken = subjectToken; return this; }
    public TokenExchangeCompleteEvent build() { return new TokenExchangeCompleteEvent(actChain, exchangerClientId, intent, issuedToken, outcome, policy, requestedAudience, subjectToken); }
  }
}
