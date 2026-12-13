/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainOAuthScopeJSON;

@JSON
public record CimdDomainOAuthScope(
    Map<String, Object> data,
    String defaultConsentDetail,
    String defaultConsentMessage,
    String description,
    UUID domainId,
    UUID id,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant insertInstant,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant lastUpdateInstant,
    String name,
    Boolean required) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainOAuthScopeJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainOAuthScopeJSON.toJSONBytes(this);
  }
  
  public static CimdDomainOAuthScope fromJSON(String json) {
    return CimdDomainOAuthScopeJSON.fromJSON(json);
  }
  
  public static CimdDomainOAuthScope fromJSONBytes(byte[] json) {
    return CimdDomainOAuthScopeJSON.fromJSON(json);
  }

  public static final class Builder {
    private Map<String, Object> data;
    private String defaultConsentDetail;
    private String defaultConsentMessage;
    private String description;
    private UUID domainId;
    private UUID id;
    private Instant insertInstant;
    private Instant lastUpdateInstant;
    private String name;
    private Boolean required;
    public Builder data(Map<String, Object> data) { this.data = data; return this; }
    public Builder defaultConsentDetail(String defaultConsentDetail) { this.defaultConsentDetail = defaultConsentDetail; return this; }
    public Builder defaultConsentMessage(String defaultConsentMessage) { this.defaultConsentMessage = defaultConsentMessage; return this; }
    public Builder description(String description) { this.description = description; return this; }
    public Builder domainId(UUID domainId) { this.domainId = domainId; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder insertInstant(Instant insertInstant) { this.insertInstant = insertInstant; return this; }
    public Builder lastUpdateInstant(Instant lastUpdateInstant) { this.lastUpdateInstant = lastUpdateInstant; return this; }
    public Builder name(String name) { this.name = name; return this; }
    public Builder required(Boolean required) { this.required = required; return this; }
    public CimdDomainOAuthScope build() { return new CimdDomainOAuthScope(data, defaultConsentDetail, defaultConsentMessage, description, domainId, id, insertInstant, lastUpdateInstant, name, required); }
  }
}
