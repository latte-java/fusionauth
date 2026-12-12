/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityDeleteCompleteEventJSON;

@JSON
public record EntityDeleteCompleteEvent(
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityDeleteCompleteEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityDeleteCompleteEventJSON.toJSONBytes(this);
  }
  
  public static EntityDeleteCompleteEvent fromJSON(String json) {
    return EntityDeleteCompleteEventJSON.fromJSON(json);
  }
  
  public static EntityDeleteCompleteEvent fromJSONBytes(byte[] json) {
    return EntityDeleteCompleteEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity entity;
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityDeleteCompleteEvent build() { return new EntityDeleteCompleteEvent(entity); }
  }
}
