/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeEventJSON;

@JSON
public record TokenExchangeEvent(
    Map<String, Object> actChain,
    UUID exchangerClientId,
    String intent,
    IssuedTokenInfo issuedToken,
    TokenExchangeOutcome outcome,
    PolicyInfo policy,
    List<String> requestedAudience,
    SubjectTokenInfo subjectToken,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant createInstant,
    UUID id,
    EventInfo info,
    UUID tenantId,
    EventType type) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeEventJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeEvent fromJSON(String json) {
    return TokenExchangeEventJSON.fromJSON(json);
  }
  
  public static TokenExchangeEvent fromJSONBytes(byte[] json) {
    return TokenExchangeEventJSON.fromJSON(json);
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
    private Instant createInstant;
    private UUID id;
    private EventInfo info;
    private UUID tenantId;
    private EventType type;
    public Builder actChain(Map<String, Object> actChain) { this.actChain = actChain; return this; }
    public Builder exchangerClientId(UUID exchangerClientId) { this.exchangerClientId = exchangerClientId; return this; }
    public Builder intent(String intent) { this.intent = intent; return this; }
    public Builder issuedToken(IssuedTokenInfo issuedToken) { this.issuedToken = issuedToken; return this; }
    public Builder outcome(TokenExchangeOutcome outcome) { this.outcome = outcome; return this; }
    public Builder policy(PolicyInfo policy) { this.policy = policy; return this; }
    public Builder requestedAudience(List<String> requestedAudience) { this.requestedAudience = requestedAudience; return this; }
    public Builder subjectToken(SubjectTokenInfo subjectToken) { this.subjectToken = subjectToken; return this; }
    public Builder createInstant(Instant createInstant) { this.createInstant = createInstant; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder info(EventInfo info) { this.info = info; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder type(EventType type) { this.type = type; return this; }
    public TokenExchangeEvent build() { return new TokenExchangeEvent(actChain, exchangerClientId, intent, issuedToken, outcome, policy, requestedAudience, subjectToken, createInstant, id, info, tenantId, type); }
  }
}
