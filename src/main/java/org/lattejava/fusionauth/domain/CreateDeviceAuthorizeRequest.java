/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CreateDeviceAuthorizeRequestJSON;

@JSON
public record CreateDeviceAuthorizeRequest(
    String client_id,
    String client_secret,
    String scope) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CreateDeviceAuthorizeRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CreateDeviceAuthorizeRequestJSON.toJSONBytes(this);
  }
  
  public static CreateDeviceAuthorizeRequest fromJSON(String json) {
    return CreateDeviceAuthorizeRequestJSON.fromJSON(json);
  }
  
  public static CreateDeviceAuthorizeRequest fromJSONBytes(byte[] json) {
    return CreateDeviceAuthorizeRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private String client_id;
    private String client_secret;
    private String scope;
    public Builder client_id(String client_id) { this.client_id = client_id; return this; }
    public Builder client_secret(String client_secret) { this.client_secret = client_secret; return this; }
    public Builder scope(String scope) { this.scope = scope; return this; }
    public CreateDeviceAuthorizeRequest build() { return new CreateDeviceAuthorizeRequest(client_id, client_secret, scope); }
  }
}
