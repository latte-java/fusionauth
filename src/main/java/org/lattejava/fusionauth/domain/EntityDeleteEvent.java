/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityDeleteEventJSON;

@JSON
public record EntityDeleteEvent(
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityDeleteEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityDeleteEventJSON.toJSONBytes(this);
  }
  
  public static EntityDeleteEvent fromJSON(String json) {
    return EntityDeleteEventJSON.fromJSON(json);
  }
  
  public static EntityDeleteEvent fromJSONBytes(byte[] json) {
    return EntityDeleteEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity entity;
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityDeleteEvent build() { return new EntityDeleteEvent(entity); }
  }
}
