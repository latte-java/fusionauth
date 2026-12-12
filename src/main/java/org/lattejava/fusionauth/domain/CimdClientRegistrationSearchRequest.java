/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdClientRegistrationSearchRequestJSON;

@JSON
public record CimdClientRegistrationSearchRequest(
    CimdClientRegistrationSearchCriteria search) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdClientRegistrationSearchRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdClientRegistrationSearchRequestJSON.toJSONBytes(this);
  }
  
  public static CimdClientRegistrationSearchRequest fromJSON(String json) {
    return CimdClientRegistrationSearchRequestJSON.fromJSON(json);
  }
  
  public static CimdClientRegistrationSearchRequest fromJSONBytes(byte[] json) {
    return CimdClientRegistrationSearchRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdClientRegistrationSearchCriteria search;
    public Builder search(CimdClientRegistrationSearchCriteria search) { this.search = search; return this; }
    public CimdClientRegistrationSearchRequest build() { return new CimdClientRegistrationSearchRequest(search); }
  }
}
