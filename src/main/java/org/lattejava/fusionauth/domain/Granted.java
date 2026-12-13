/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.GrantedJSON;

@JSON
public record Granted(
    List<String> aud,
    Integer expires_in,
    List<String> scope) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return GrantedJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return GrantedJSON.toJSONBytes(this);
  }
  
  public static Granted fromJSON(String json) {
    return GrantedJSON.fromJSON(json);
  }
  
  public static Granted fromJSONBytes(byte[] json) {
    return GrantedJSON.fromJSON(json);
  }

  public static final class Builder {
    private List<String> aud;
    private Integer expires_in;
    private List<String> scope;
    public Builder aud(List<String> aud) { this.aud = aud; return this; }
    public Builder expires_in(Integer expires_in) { this.expires_in = expires_in; return this; }
    public Builder scope(List<String> scope) { this.scope = scope; return this; }
    public Granted build() { return new Granted(aud, expires_in, scope); }
  }
}
