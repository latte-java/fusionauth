/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CimdDomainResponseJSON;

@JSON
public record CimdDomainResponse(
    CimdDomain domain,
    List<CimdDomain> domains) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CimdDomainResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CimdDomainResponseJSON.toJSONBytes(this);
  }
  
  public static CimdDomainResponse fromJSON(String json) {
    return CimdDomainResponseJSON.fromJSON(json);
  }
  
  public static CimdDomainResponse fromJSONBytes(byte[] json) {
    return CimdDomainResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private CimdDomain domain;
    private List<CimdDomain> domains;
    public Builder domain(CimdDomain domain) { this.domain = domain; return this; }
    public Builder domains(List<CimdDomain> domains) { this.domains = domains; return this; }
    public CimdDomainResponse build() { return new CimdDomainResponse(domain, domains); }
  }
}
