/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.EpicGamesApplicationConfigurationJSON;

@JSON
public record EpicGamesApplicationConfiguration(
    Boolean enabled,
    String buttonText,
    String client_id,
    String client_secret,
    String scope,
    Map<String, Object> data,
    Boolean createRegistration) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return EpicGamesApplicationConfigurationJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return EpicGamesApplicationConfigurationJSON.toJSONBytes(this);
  }
  
  public static EpicGamesApplicationConfiguration fromJSON(String json) {
    return EpicGamesApplicationConfigurationJSON.fromJSON(json);
  }
  
  public static EpicGamesApplicationConfiguration fromJSONBytes(byte[] json) {
    return EpicGamesApplicationConfigurationJSON.fromJSON(json);
  }

  public static final class Builder {
    private Boolean enabled;
    private String buttonText;
    private String client_id;
    private String client_secret;
    private String scope;
    private Map<String, Object> data;
    private Boolean createRegistration;
    public Builder enabled(Boolean enabled) { this.enabled = enabled; return this; }
    public Builder buttonText(String buttonText) { this.buttonText = buttonText; return this; }
    public Builder client_id(String client_id) { this.client_id = client_id; return this; }
    public Builder client_secret(String client_secret) { this.client_secret = client_secret; return this; }
    public Builder scope(String scope) { this.scope = scope; return this; }
    public Builder data(Map<String, Object> data) { this.data = data; return this; }
    public Builder createRegistration(Boolean createRegistration) { this.createRegistration = createRegistration; return this; }
    public EpicGamesApplicationConfiguration build() { return new EpicGamesApplicationConfiguration(enabled, buttonText, client_id, client_secret, scope, data, createRegistration); }
  }
}
