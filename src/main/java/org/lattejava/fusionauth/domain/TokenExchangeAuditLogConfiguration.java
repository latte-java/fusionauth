/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TokenExchangeAuditLogConfigurationJSON;

@JSON
public record TokenExchangeAuditLogConfiguration(
    Integer numberOfDaysToRetain) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TokenExchangeAuditLogConfigurationJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TokenExchangeAuditLogConfigurationJSON.toJSONBytes(this);
  }
  
  public static TokenExchangeAuditLogConfiguration fromJSON(String json) {
    return TokenExchangeAuditLogConfigurationJSON.fromJSON(json);
  }
  
  public static TokenExchangeAuditLogConfiguration fromJSONBytes(byte[] json) {
    return TokenExchangeAuditLogConfigurationJSON.fromJSON(json);
  }

  public static final class Builder {
    private Integer numberOfDaysToRetain;
    public Builder numberOfDaysToRetain(Integer numberOfDaysToRetain) { this.numberOfDaysToRetain = numberOfDaysToRetain; return this; }
    public TokenExchangeAuditLogConfiguration build() { return new TokenExchangeAuditLogConfiguration(numberOfDaysToRetain); }
  }
}
