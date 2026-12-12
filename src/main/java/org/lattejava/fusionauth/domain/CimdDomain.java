/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainJSON;

@JSON
public record CimdDomain(
    Map<String, Object> data,
    Boolean allowLocalhostRedirectUris,
    List<String> authorizedResourceUris,
    OAuthScopeConsentMode consentMode,
    Boolean debug,
    String domain,
    Integer gracePeriodInSeconds,
    UUID id,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant insertInstant,
    UUID jwtPopulateLambdaId,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant lastUpdateInstant,
    Integer maxCacheTtlInSeconds,
    String name,
    ProvidedScopePolicy providedScopePolicy,
    UUID registrationLambdaId,
    List<CimdDomainOAuthScope> scopes,
    UUID tenantId) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainJSON.toJSONBytes(this);
  }
  
  public static CimdDomain fromJSON(String json) {
    return CimdDomainJSON.fromJSON(json);
  }
  
  public static CimdDomain fromJSONBytes(byte[] json) {
    return CimdDomainJSON.fromJSON(json);
  }

  public static final class Builder {
    private Map<String, Object> data;
    private Boolean allowLocalhostRedirectUris;
    private List<String> authorizedResourceUris;
    private OAuthScopeConsentMode consentMode;
    private Boolean debug;
    private String domain;
    private Integer gracePeriodInSeconds;
    private UUID id;
    private Instant insertInstant;
    private UUID jwtPopulateLambdaId;
    private Instant lastUpdateInstant;
    private Integer maxCacheTtlInSeconds;
    private String name;
    private ProvidedScopePolicy providedScopePolicy;
    private UUID registrationLambdaId;
    private List<CimdDomainOAuthScope> scopes;
    private UUID tenantId;
    public Builder data(Map<String, Object> data) { this.data = data; return this; }
    public Builder allowLocalhostRedirectUris(Boolean allowLocalhostRedirectUris) { this.allowLocalhostRedirectUris = allowLocalhostRedirectUris; return this; }
    public Builder authorizedResourceUris(List<String> authorizedResourceUris) { this.authorizedResourceUris = authorizedResourceUris; return this; }
    public Builder consentMode(OAuthScopeConsentMode consentMode) { this.consentMode = consentMode; return this; }
    public Builder debug(Boolean debug) { this.debug = debug; return this; }
    public Builder domain(String domain) { this.domain = domain; return this; }
    public Builder gracePeriodInSeconds(Integer gracePeriodInSeconds) { this.gracePeriodInSeconds = gracePeriodInSeconds; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder insertInstant(Instant insertInstant) { this.insertInstant = insertInstant; return this; }
    public Builder jwtPopulateLambdaId(UUID jwtPopulateLambdaId) { this.jwtPopulateLambdaId = jwtPopulateLambdaId; return this; }
    public Builder lastUpdateInstant(Instant lastUpdateInstant) { this.lastUpdateInstant = lastUpdateInstant; return this; }
    public Builder maxCacheTtlInSeconds(Integer maxCacheTtlInSeconds) { this.maxCacheTtlInSeconds = maxCacheTtlInSeconds; return this; }
    public Builder name(String name) { this.name = name; return this; }
    public Builder providedScopePolicy(ProvidedScopePolicy providedScopePolicy) { this.providedScopePolicy = providedScopePolicy; return this; }
    public Builder registrationLambdaId(UUID registrationLambdaId) { this.registrationLambdaId = registrationLambdaId; return this; }
    public Builder scopes(List<CimdDomainOAuthScope> scopes) { this.scopes = scopes; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public CimdDomain build() { return new CimdDomain(data, allowLocalhostRedirectUris, authorizedResourceUris, consentMode, debug, domain, gracePeriodInSeconds, id, insertInstant, jwtPopulateLambdaId, lastUpdateInstant, maxCacheTtlInSeconds, name, providedScopePolicy, registrationLambdaId, scopes, tenantId); }
  }
}
