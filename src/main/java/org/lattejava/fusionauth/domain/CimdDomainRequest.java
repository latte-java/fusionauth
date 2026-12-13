/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainRequestJSON;

@JSON
public record CimdDomainRequest(
    CimdDomain domain) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainRequestJSON.toJSONBytes(this);
  }
  
  public static CimdDomainRequest fromJSON(String json) {
    return CimdDomainRequestJSON.fromJSON(json);
  }
  
  public static CimdDomainRequest fromJSONBytes(byte[] json) {
    return CimdDomainRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdDomain domain;
    public Builder domain(CimdDomain domain) { this.domain = domain; return this; }
    public CimdDomainRequest build() { return new CimdDomainRequest(domain); }
  }
}
