/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationSearchResponseJSON;

@JSON
public record CimdClientRegistrationSearchResponse(
    List<CimdClientRegistration> registrations,
    Long total) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationSearchResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationSearchResponseJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistrationSearchResponse fromJSON(String json) {
    return CimdClientRegistrationSearchResponseJSON.fromJSON(json);
  }
  
  public static CimdClientRegistrationSearchResponse fromJSONBytes(byte[] json) {
    return CimdClientRegistrationSearchResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<CimdClientRegistration> registrations;
    private Long total;
    public Builder registrations(List<CimdClientRegistration> registrations) { this.registrations = registrations; return this; }
    public Builder total(Long total) { this.total = total; return this; }
    public CimdClientRegistrationSearchResponse build() { return new CimdClientRegistrationSearchResponse(registrations, total); }
  }
}
