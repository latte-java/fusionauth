/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CreateIntrospectRequestJSON;

@JSON
public record CreateIntrospectRequest(
    String token,
    String client_id,
    String client_secret,
    String token_type_hint) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CreateIntrospectRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CreateIntrospectRequestJSON.toJSONBytes(this);
  }
  
  public static CreateIntrospectRequest fromJSON(String json) {
    return CreateIntrospectRequestJSON.fromJSON(json);
  }
  
  public static CreateIntrospectRequest fromJSONBytes(byte[] json) {
    return CreateIntrospectRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private String token;
    private String client_id;
    private String client_secret;
    private String token_type_hint;
    public Builder token(String token) { this.token = token; return this; }
    public Builder client_id(String client_id) { this.client_id = client_id; return this; }
    public Builder client_secret(String client_secret) { this.client_secret = client_secret; return this; }
    public Builder token_type_hint(String token_type_hint) { this.token_type_hint = token_type_hint; return this; }
    public CreateIntrospectRequest build() { return new CreateIntrospectRequest(token, client_id, client_secret, token_type_hint); }
  }
}
