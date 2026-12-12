/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CreateTokenRequestJSON;

@JSON
public record CreateTokenRequest(
    String username,
    String password,
    String client_id,
    String client_secret,
    String code,
    String code_verifier,
    String redirect_uri,
    String grant_type,
    String scope,
    String user_code,
    String device_code,
    String refresh_token) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CreateTokenRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CreateTokenRequestJSON.toJSONBytes(this);
  }
  
  public static CreateTokenRequest fromJSON(String json) {
    return CreateTokenRequestJSON.fromJSON(json);
  }
  
  public static CreateTokenRequest fromJSONBytes(byte[] json) {
    return CreateTokenRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private String username;
    private String password;
    private String client_id;
    private String client_secret;
    private String code;
    private String code_verifier;
    private String redirect_uri;
    private String grant_type;
    private String scope;
    private String user_code;
    private String device_code;
    private String refresh_token;
    public Builder username(String username) { this.username = username; return this; }
    public Builder password(String password) { this.password = password; return this; }
    public Builder client_id(String client_id) { this.client_id = client_id; return this; }
    public Builder client_secret(String client_secret) { this.client_secret = client_secret; return this; }
    public Builder code(String code) { this.code = code; return this; }
    public Builder code_verifier(String code_verifier) { this.code_verifier = code_verifier; return this; }
    public Builder redirect_uri(String redirect_uri) { this.redirect_uri = redirect_uri; return this; }
    public Builder grant_type(String grant_type) { this.grant_type = grant_type; return this; }
    public Builder scope(String scope) { this.scope = scope; return this; }
    public Builder user_code(String user_code) { this.user_code = user_code; return this; }
    public Builder device_code(String device_code) { this.device_code = device_code; return this; }
    public Builder refresh_token(String refresh_token) { this.refresh_token = refresh_token; return this; }
    public CreateTokenRequest build() { return new CreateTokenRequest(username, password, client_id, client_secret, code, code_verifier, redirect_uri, grant_type, scope, user_code, device_code, refresh_token); }
  }
}
