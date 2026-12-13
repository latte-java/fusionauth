/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdRegistrationFailedReasonCodeJSON;

@JSON
public record CimdRegistrationFailedReasonCode() {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdRegistrationFailedReasonCodeJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdRegistrationFailedReasonCodeJSON.toJSONBytes(this);
  }
  
  public static CimdRegistrationFailedReasonCode fromJSON(String json) {
    return CimdRegistrationFailedReasonCodeJSON.fromJSON(json);
  }
  
  public static CimdRegistrationFailedReasonCode fromJSONBytes(byte[] json) {
    return CimdRegistrationFailedReasonCodeJSON.fromJSON(json);
  }

  public static final class Builder {
    public CimdRegistrationFailedReasonCode build() { return new CimdRegistrationFailedReasonCode(); }
  }
}
