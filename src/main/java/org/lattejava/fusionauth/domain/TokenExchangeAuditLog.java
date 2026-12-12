/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogJSON;

@JSON
public record TokenExchangeAuditLog(
    String actChain,
    TokenExchangeDelegationSemantics delegationSemantics,
    UUID eventId,
    UUID exchangerClientId,
    String grantedAudience,
    String grantedScope,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant insertInstant,
    String intent,
    String issuedTokenJti,
    TokenExchangeOutcome outcome,
    TokenExchangePolicyDecision policyDecision,
    Integer policyDecisionDurationMs,
    TokenExchangePolicyEngine policyEngine,
    String requestedAudience,
    String subjectTokenIss,
    String subjectTokenJti,
    String subjectTokenSub,
    String subjectTokenType,
    SubjectTokenValidationStatus subjectTokenValidationStatus,
    UUID tenantId) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLog fromJSON(String json) {
    return TokenExchangeAuditLogJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLog fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogJSON.fromJSON(json);
  }

  public static final class Builder {
    private String actChain;
    private TokenExchangeDelegationSemantics delegationSemantics;
    private UUID eventId;
    private UUID exchangerClientId;
    private String grantedAudience;
    private String grantedScope;
    private Instant insertInstant;
    private String intent;
    private String issuedTokenJti;
    private TokenExchangeOutcome outcome;
    private TokenExchangePolicyDecision policyDecision;
    private Integer policyDecisionDurationMs;
    private TokenExchangePolicyEngine policyEngine;
    private String requestedAudience;
    private String subjectTokenIss;
    private String subjectTokenJti;
    private String subjectTokenSub;
    private String subjectTokenType;
    private SubjectTokenValidationStatus subjectTokenValidationStatus;
    private UUID tenantId;
    public Builder actChain(String actChain) { this.actChain = actChain; return this; }
    public Builder delegationSemantics(TokenExchangeDelegationSemantics delegationSemantics) { this.delegationSemantics = delegationSemantics; return this; }
    public Builder eventId(UUID eventId) { this.eventId = eventId; return this; }
    public Builder exchangerClientId(UUID exchangerClientId) { this.exchangerClientId = exchangerClientId; return this; }
    public Builder grantedAudience(String grantedAudience) { this.grantedAudience = grantedAudience; return this; }
    public Builder grantedScope(String grantedScope) { this.grantedScope = grantedScope; return this; }
    public Builder insertInstant(Instant insertInstant) { this.insertInstant = insertInstant; return this; }
    public Builder intent(String intent) { this.intent = intent; return this; }
    public Builder issuedTokenJti(String issuedTokenJti) { this.issuedTokenJti = issuedTokenJti; return this; }
    public Builder outcome(TokenExchangeOutcome outcome) { this.outcome = outcome; return this; }
    public Builder policyDecision(TokenExchangePolicyDecision policyDecision) { this.policyDecision = policyDecision; return this; }
    public Builder policyDecisionDurationMs(Integer policyDecisionDurationMs) { this.policyDecisionDurationMs = policyDecisionDurationMs; return this; }
    public Builder policyEngine(TokenExchangePolicyEngine policyEngine) { this.policyEngine = policyEngine; return this; }
    public Builder requestedAudience(String requestedAudience) { this.requestedAudience = requestedAudience; return this; }
    public Builder subjectTokenIss(String subjectTokenIss) { this.subjectTokenIss = subjectTokenIss; return this; }
    public Builder subjectTokenJti(String subjectTokenJti) { this.subjectTokenJti = subjectTokenJti; return this; }
    public Builder subjectTokenSub(String subjectTokenSub) { this.subjectTokenSub = subjectTokenSub; return this; }
    public Builder subjectTokenType(String subjectTokenType) { this.subjectTokenType = subjectTokenType; return this; }
    public Builder subjectTokenValidationStatus(SubjectTokenValidationStatus subjectTokenValidationStatus) { this.subjectTokenValidationStatus = subjectTokenValidationStatus; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public TokenExchangeAuditLog build() { return new TokenExchangeAuditLog(actChain, delegationSemantics, eventId, exchangerClientId, grantedAudience, grantedScope, insertInstant, intent, issuedTokenJti, outcome, policyDecision, policyDecisionDurationMs, policyEngine, requestedAudience, subjectTokenIss, subjectTokenJti, subjectTokenSub, subjectTokenType, subjectTokenValidationStatus, tenantId); }
  }
}
