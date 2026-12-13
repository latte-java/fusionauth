/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityUpdateCompleteEventJSON;

@JSON
public record EntityUpdateCompleteEvent(
    Entity original,
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityUpdateCompleteEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityUpdateCompleteEventJSON.toJSONBytes(this);
  }
  
  public static EntityUpdateCompleteEvent fromJSON(String json) {
    return EntityUpdateCompleteEventJSON.fromJSON(json);
  }
  
  public static EntityUpdateCompleteEvent fromJSONBytes(byte[] json) {
    return EntityUpdateCompleteEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity original;
    private Entity entity;
    public Builder original(Entity original) { this.original = original; return this; }
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityUpdateCompleteEvent build() { return new EntityUpdateCompleteEvent(original, entity); }
  }
}
