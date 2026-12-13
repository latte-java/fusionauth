/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationResponseJSON;

@JSON
public record CimdClientRegistrationResponse(
    CimdClientRegistration registration) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationResponseJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistrationResponse fromJSON(String json) {
    return CimdClientRegistrationResponseJSON.fromJSON(json);
  }
  
  public static CimdClientRegistrationResponse fromJSONBytes(byte[] json) {
    return CimdClientRegistrationResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdClientRegistration registration;
    public Builder registration(CimdClientRegistration registration) { this.registration = registration; return this; }
    public CimdClientRegistrationResponse build() { return new CimdClientRegistrationResponse(registration); }
  }
}
