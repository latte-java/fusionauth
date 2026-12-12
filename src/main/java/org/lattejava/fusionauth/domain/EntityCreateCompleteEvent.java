/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EntityCreateCompleteEventJSON;

@JSON
public record EntityCreateCompleteEvent(
    Entity entity) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EntityCreateCompleteEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EntityCreateCompleteEventJSON.toJSONBytes(this);
  }
  
  public static EntityCreateCompleteEvent fromJSON(String json) {
    return EntityCreateCompleteEventJSON.fromJSON(json);
  }
  
  public static EntityCreateCompleteEvent fromJSONBytes(byte[] json) {
    return EntityCreateCompleteEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private Entity entity;
    public Builder entity(Entity entity) { this.entity = entity; return this; }
    public EntityCreateCompleteEvent build() { return new EntityCreateCompleteEvent(entity); }
  }
}
