/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.PolicyLambdaContextJSON;

@JSON
public record PolicyLambdaContext(
    UUID tenantId) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return PolicyLambdaContextJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return PolicyLambdaContextJSON.toJSONBytes(this);
  }
  
  public static PolicyLambdaContext fromJSON(String json) {
    return PolicyLambdaContextJSON.fromJSON(json);
  }
  
  public static PolicyLambdaContext fromJSONBytes(byte[] json) {
    return PolicyLambdaContextJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID tenantId;
    public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
    public PolicyLambdaContext build() { return new PolicyLambdaContext(tenantId); }
  }
}
