/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityUpdateEventJSON;

@JSON
public record EntityUpdateEvent(
    Entity original,
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityUpdateEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityUpdateEventJSON.toJSONBytes(this);
  }
  
  public static EntityUpdateEvent fromJSON(String json) {
    return EntityUpdateEventJSON.fromJSON(json);
  }
  
  public static EntityUpdateEvent fromJSONBytes(byte[] json) {
    return EntityUpdateEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity original;
    private Entity entity;
    public Builder original(Entity original) { this.original = original; return this; }
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityUpdateEvent build() { return new EntityUpdateEvent(original, entity); }
  }
}
