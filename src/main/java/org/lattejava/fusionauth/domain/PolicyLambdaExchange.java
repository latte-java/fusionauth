/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.PolicyLambdaExchangeJSON;

@JSON
public record PolicyLambdaExchange(
    String clientId,
    List<String> requestedAudiencesAndResources,
    List<String> requestedScopes,
    Map<String, Object> subjectTokenClaims,
    SubjectTokenValidationStatus subjectTokenValidationStatus) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return PolicyLambdaExchangeJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return PolicyLambdaExchangeJSON.toJSONBytes(this);
  }
  
  public static PolicyLambdaExchange fromJSON(String json) {
    return PolicyLambdaExchangeJSON.fromJSON(json);
  }
  
  public static PolicyLambdaExchange fromJSONBytes(byte[] json) {
    return PolicyLambdaExchangeJSON.fromJSON(json);
  }

  public static final class Builder {
    private String clientId;
    private List<String> requestedAudiencesAndResources;
    private List<String> requestedScopes;
    private Map<String, Object> subjectTokenClaims;
    private SubjectTokenValidationStatus subjectTokenValidationStatus;
    public Builder clientId(String clientId) { this.clientId = clientId; return this; }
    public Builder requestedAudiencesAndResources(List<String> requestedAudiencesAndResources) { this.requestedAudiencesAndResources = requestedAudiencesAndResources; return this; }
    public Builder requestedScopes(List<String> requestedScopes) { this.requestedScopes = requestedScopes; return this; }
    public Builder subjectTokenClaims(Map<String, Object> subjectTokenClaims) { this.subjectTokenClaims = subjectTokenClaims; return this; }
    public Builder subjectTokenValidationStatus(SubjectTokenValidationStatus subjectTokenValidationStatus) { this.subjectTokenValidationStatus = subjectTokenValidationStatus; return this; }
    public PolicyLambdaExchange build() { return new PolicyLambdaExchange(clientId, requestedAudiencesAndResources, requestedScopes, subjectTokenClaims, subjectTokenValidationStatus); }
  }
}
