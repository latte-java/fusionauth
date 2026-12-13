/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdRegistrationFailedEventJSON;

@JSON
public record CimdRegistrationFailedEvent(
    UUID cimdDomainId,
    String clientId,
    CimdRegistrationFailedReason reason,
    String resource,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant createInstant,
    UUID id,
    EventInfo info,
    UUID tenantId,
    EventType type) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdRegistrationFailedEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdRegistrationFailedEventJSON.toJSONBytes(this);
  }
  
  public static CimdRegistrationFailedEvent fromJSON(String json) {
    return CimdRegistrationFailedEventJSON.fromJSON(json);
  }
  
  public static CimdRegistrationFailedEvent fromJSONBytes(byte[] json) {
    return CimdRegistrationFailedEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID cimdDomainId;
    private String clientId;
    private CimdRegistrationFailedReason reason;
    private String resource;
    private Instant createInstant;
    private UUID id;
    private EventInfo info;
    private UUID tenantId;
    private EventType type;
    public Builder cimdDomainId(UUID cimdDomainId) { this.cimdDomainId = cimdDomainId; return this; }
    public Builder clientId(String clientId) { this.clientId = clientId; return this; }
    public Builder reason(CimdRegistrationFailedReason reason) { this.reason = reason; return this; }
    public Builder resource(String resource) { this.resource = resource; return this; }
    public Builder createInstant(Instant createInstant) { this.createInstant = createInstant; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder info(EventInfo info) { this.info = info; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder type(EventType type) { this.type = type; return this; }
    public CimdRegistrationFailedEvent build() { return new CimdRegistrationFailedEvent(cimdDomainId, clientId, reason, resource, createInstant, id, info, tenantId, type); }
  }
}
