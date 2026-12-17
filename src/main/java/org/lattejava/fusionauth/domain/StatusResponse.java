/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.StatusResponseJSON;

@JSON
public record StatusResponse(
    Map<String, StatusHealthCheck> healthChecks,
    Map<String, Object> metrics,
    String status,
    String version) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return StatusResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return StatusResponseJSON.toJSONBytes(this);
  }
  
  public static StatusResponse fromJSON(String json) {
    return StatusResponseJSON.fromJSON(json);
  }
  
  public static StatusResponse fromJSONBytes(byte[] json) {
    return StatusResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private Map<String, StatusHealthCheck> healthChecks;
    private Map<String, Object> metrics;
    private String status;
    private String version;
    public Builder healthChecks(Map<String, StatusHealthCheck> healthChecks) { this.healthChecks = healthChecks; return this; }
    public Builder metrics(Map<String, Object> metrics) { this.metrics = metrics; return this; }
    public Builder status(String status) { this.status = status; return this; }
    public Builder version(String version) { this.version = version; return this; }
    public StatusResponse build() { return new StatusResponse(healthChecks, metrics, status, version); }
  }
}
