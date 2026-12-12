/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdRegistrationSuccessEventJSON;

@JSON
public record CimdRegistrationSuccessEvent(
    UUID cimdClientRegistrationId,
    UUID cimdDomainId,
    String clientId,
    String clientName,
    String resource,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant createInstant,
    UUID id,
    EventInfo info,
    UUID tenantId,
    EventType type) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdRegistrationSuccessEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdRegistrationSuccessEventJSON.toJSONBytes(this);
  }
  
  public static CimdRegistrationSuccessEvent fromJSON(String json) {
    return CimdRegistrationSuccessEventJSON.fromJSON(json);
  }
  
  public static CimdRegistrationSuccessEvent fromJSONBytes(byte[] json) {
    return CimdRegistrationSuccessEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID cimdClientRegistrationId;
    private UUID cimdDomainId;
    private String clientId;
    private String clientName;
    private String resource;
    private Instant createInstant;
    private UUID id;
    private EventInfo info;
    private UUID tenantId;
    private EventType type;
    public Builder cimdClientRegistrationId(UUID cimdClientRegistrationId) { this.cimdClientRegistrationId = cimdClientRegistrationId; return this; }
    public Builder cimdDomainId(UUID cimdDomainId) { this.cimdDomainId = cimdDomainId; return this; }
    public Builder clientId(String clientId) { this.clientId = clientId; return this; }
    public Builder clientName(String clientName) { this.clientName = clientName; return this; }
    public Builder resource(String resource) { this.resource = resource; return this; }
    public Builder createInstant(Instant createInstant) { this.createInstant = createInstant; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder info(EventInfo info) { this.info = info; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder type(EventType type) { this.type = type; return this; }
    public CimdRegistrationSuccessEvent build() { return new CimdRegistrationSuccessEvent(cimdClientRegistrationId, cimdDomainId, clientId, clientName, resource, createInstant, id, info, tenantId, type); }
  }
}
