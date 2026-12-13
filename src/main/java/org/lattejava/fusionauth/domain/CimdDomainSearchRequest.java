/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainSearchRequestJSON;

@JSON
public record CimdDomainSearchRequest(
    CimdDomainSearchCriteria search) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainSearchRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainSearchRequestJSON.toJSONBytes(this);
  }
  
  public static CimdDomainSearchRequest fromJSON(String json) {
    return CimdDomainSearchRequestJSON.fromJSON(json);
  }
  
  public static CimdDomainSearchRequest fromJSONBytes(byte[] json) {
    return CimdDomainSearchRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdDomainSearchCriteria search;
    public Builder search(CimdDomainSearchCriteria search) { this.search = search; return this; }
    public CimdDomainSearchRequest build() { return new CimdDomainSearchRequest(search); }
  }
}
