/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.ClientRiskJSON;

@JSON
public record ClientRisk(
    String status) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return ClientRiskJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return ClientRiskJSON.toJSONBytes(this);
  }
  
  public static ClientRisk fromJSON(String json) {
    return ClientRiskJSON.fromJSON(json);
  }
  
  public static ClientRisk fromJSONBytes(byte[] json) {
    return ClientRiskJSON.fromJSON(json);
  }

  public static final class Builder {
    private String status;
    public Builder status(String status) { this.status = status; return this; }
    public ClientRisk build() { return new ClientRisk(status); }
  }
}
