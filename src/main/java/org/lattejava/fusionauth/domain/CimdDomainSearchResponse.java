/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainSearchResponseJSON;

@JSON
public record CimdDomainSearchResponse(
    List<CimdDomain> domains,
    Long total) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainSearchResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainSearchResponseJSON.toJSONBytes(this);
  }
  
  public static CimdDomainSearchResponse fromJSON(String json) {
    return CimdDomainSearchResponseJSON.fromJSON(json);
  }
  
  public static CimdDomainSearchResponse fromJSONBytes(byte[] json) {
    return CimdDomainSearchResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<CimdDomain> domains;
    private Long total;
    public Builder domains(List<CimdDomain> domains) { this.domains = domains; return this; }
    public Builder total(Long total) { this.total = total; return this; }
    public CimdDomainSearchResponse build() { return new CimdDomainSearchResponse(domains, total); }
  }
}
