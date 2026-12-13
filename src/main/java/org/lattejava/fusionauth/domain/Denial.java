/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.DenialJSON;

@JSON
public record Denial(
    String error_code,
    String error_description) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return DenialJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return DenialJSON.toJSONBytes(this);
  }
  
  public static Denial fromJSON(String json) {
    return DenialJSON.fromJSON(json);
  }
  
  public static Denial fromJSONBytes(byte[] json) {
    return DenialJSON.fromJSON(json);
  }

  public static final class Builder {
    private String error_code;
    private String error_description;
    public Builder error_code(String error_code) { this.error_code = error_code; return this; }
    public Builder error_description(String error_description) { this.error_description = error_description; return this; }
    public Denial build() { return new Denial(error_code, error_description); }
  }
}
