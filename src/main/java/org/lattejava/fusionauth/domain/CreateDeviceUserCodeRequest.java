/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.CreateDeviceUserCodeRequestJSON;

@JSON
public record CreateDeviceUserCodeRequest(
    String client_id,
    String client_secret,
    String user_code) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return CreateDeviceUserCodeRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return CreateDeviceUserCodeRequestJSON.toJSONBytes(this);
  }
  
  public static CreateDeviceUserCodeRequest fromJSON(String json) {
    return CreateDeviceUserCodeRequestJSON.fromJSON(json);
  }
  
  public static CreateDeviceUserCodeRequest fromJSONBytes(byte[] json) {
    return CreateDeviceUserCodeRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private String client_id;
    private String client_secret;
    private String user_code;
    public Builder client_id(String client_id) { this.client_id = client_id; return this; }
    public Builder client_secret(String client_secret) { this.client_secret = client_secret; return this; }
    public Builder user_code(String user_code) { this.user_code = user_code; return this; }
    public CreateDeviceUserCodeRequest build() { return new CreateDeviceUserCodeRequest(client_id, client_secret, user_code); }
  }
}
