/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.StatusHealthCheckJSON;

@JSON
public record StatusHealthCheck(
    Boolean healthy,
    String message) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return StatusHealthCheckJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return StatusHealthCheckJSON.toJSONBytes(this);
  }
  
  public static StatusHealthCheck fromJSON(String json) {
    return StatusHealthCheckJSON.fromJSON(json);
  }
  
  public static StatusHealthCheck fromJSONBytes(byte[] json) {
    return StatusHealthCheckJSON.fromJSON(json);
  }

  public static final class Builder {
    private Boolean healthy;
    private String message;
    public Builder healthy(Boolean healthy) { this.healthy = healthy; return this; }
    public Builder message(String message) { this.message = message; return this; }
    public StatusHealthCheck build() { return new StatusHealthCheck(healthy, message); }
  }
}
