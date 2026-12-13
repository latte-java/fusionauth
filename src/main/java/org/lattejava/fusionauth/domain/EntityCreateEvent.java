/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityCreateEventJSON;

@JSON
public record EntityCreateEvent(
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityCreateEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityCreateEventJSON.toJSONBytes(this);
  }
  
  public static EntityCreateEvent fromJSON(String json) {
    return EntityCreateEventJSON.fromJSON(json);
  }
  
  public static EntityCreateEvent fromJSONBytes(byte[] json) {
    return EntityCreateEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity entity;
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityCreateEvent build() { return new EntityCreateEvent(entity); }
  }
}
