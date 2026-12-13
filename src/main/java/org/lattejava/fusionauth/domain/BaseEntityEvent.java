/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.BaseEntityEventJSON;

@JSON
public record BaseEntityEvent(
    Entity entity,
    @JSONField(instant = InstantFormat.EPOCH_MILLIS) Instant createInstant,
    UUID id,
    EventInfo info,
    UUID tenantId,
    EventType type) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return BaseEntityEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return BaseEntityEventJSON.toJSONBytes(this);
  }
  
  public static BaseEntityEvent fromJSON(String json) {
    return BaseEntityEventJSON.fromJSON(json);
  }
  
  public static BaseEntityEvent fromJSONBytes(byte[] json) {
    return BaseEntityEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity entity;
    private Instant createInstant;
    private UUID id;
    private EventInfo info;
    private UUID tenantId;
    private EventType type;
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public Builder createInstant(Instant createInstant) { this.createInstant = createInstant; return this; }
    public Builder id(UUID id) { this.id = id; return this; }
    public Builder info(EventInfo info) { this.info = info; return this; }
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public Builder type(EventType type) { this.type = type; return this; }
    public BaseEntityEvent build() { return new BaseEntityEvent(entity, createInstant, id, info, tenantId, type); }
  }
}
