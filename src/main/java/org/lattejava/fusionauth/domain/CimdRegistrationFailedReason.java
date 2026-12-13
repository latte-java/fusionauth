/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdRegistrationFailedReasonJSON;

@JSON
public record CimdRegistrationFailedReason(
    String code) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdRegistrationFailedReasonJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdRegistrationFailedReasonJSON.toJSONBytes(this);
  }
  
  public static CimdRegistrationFailedReason fromJSON(String json) {
    return CimdRegistrationFailedReasonJSON.fromJSON(json);
  }
  
  public static CimdRegistrationFailedReason fromJSONBytes(byte[] json) {
    return CimdRegistrationFailedReasonJSON.fromJSON(json);
  }

  public static final class Builder {
    private String code;
    public Builder code(String code) { this.code = code; return this; }
    public CimdRegistrationFailedReason build() { return new CimdRegistrationFailedReason(code); }
  }
}
