/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationJSON;

@JSON
public record CimdClientRegistration(
    Map<String, Object> data,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant cacheExpirationInstant,
    UUID cimdDomainId,
    String clientIdUrl,
    String clientName,
    String clientUri,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant graceExpirationInstant,
    UUID id,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant insertInstant,
    UUID jwtPopulateLambdaId,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant lastUpdateInstant,
    Map<String, CimdClientRegistrationResourceOverride> overridesByResource,
    List<String> redirectUris,
    UUID tenantId,
    CimdClientRegistrationState state) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistration fromJSON(String json) {
    return CimdClientRegistrationJSON.fromJSON(json);
  }
  
  public static CimdClientRegistration fromJSONBytes(byte[] json) {
    return CimdClientRegistrationJSON.fromJSON(json);
  }

  public static final class Builder {
    private Map<String, Object> data;
    private Instant cacheExpirationInstant;
    private UUID cimdDomainId;
    private String clientIdUrl;
    private String clientName;
    private String clientUri;
    private Instant graceExpirationInstant;
    private UUID id;
    private Instant insertInstant;
    private UUID jwtPopulateLambdaId;
    private Instant lastUpdateInstant;
    private Map<String, CimdClientRegistrationResourceOverride> overridesByResource;
    private List<String> redirectUris;
    private UUID tenantId;
    private CimdClientRegistrationState state;
    public Builder data(Map<String, Object> data) { this.data = data; return this; }
    public Builder cacheExpirationInstant(Instant cacheExpirationInstant) { this.cacheExpirationInstant = cacheExpirationInstant; return this; }
    public Builder cimdDomainId(UUID cimdDomainId) { this.cimdDomainId = cimdDomainId; return this; }
    public Builder clientIdUrl(String clientIdUrl) { this.clientIdUrl = clientIdUrl; return this; }
    public Builder clientName(String clientName) { this.clientName = clientName; return this; }
    public Builder clientUri(String clientUri) { this.clientUri = clientUri; return this; }
    public Builder graceExpirationInstant(Instant graceExpirationInstant) { this.graceExpirationInstant = graceExpirationInstant; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder insertInstant(Instant insertInstant) { this.insertInstant = insertInstant; return this; }
    public Builder jwtPopulateLambdaId(UUID jwtPopulateLambdaId) { this.jwtPopulateLambdaId = jwtPopulateLambdaId; return this; }
    public Builder lastUpdateInstant(Instant lastUpdateInstant) { this.lastUpdateInstant = lastUpdateInstant; return this; }
    public Builder overridesByResource(Map<String, CimdClientRegistrationResourceOverride> overridesByResource) { this.overridesByResource = overridesByResource; return this; }
    public Builder redirectUris(List<String> redirectUris) { this.redirectUris = redirectUris; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder state(CimdClientRegistrationState state) { this.state = state; return this; }
    public CimdClientRegistration build() { return new CimdClientRegistration(data, cacheExpirationInstant, cimdDomainId, clientIdUrl, clientName, clientUri, graceExpirationInstant, id, insertInstant, jwtPopulateLambdaId, lastUpdateInstant, overridesByResource, redirectUris, tenantId, state); }
  }
}
