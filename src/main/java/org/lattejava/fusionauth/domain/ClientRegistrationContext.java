/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.ClientRegistrationContextJSON;

@JSON
public record ClientRegistrationContext(
    Set<String> authenticationThreats,
    EventInfo eventInfo,
    String resource) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return ClientRegistrationContextJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return ClientRegistrationContextJSON.toJSONBytes(this);
  }
  
  public static ClientRegistrationContext fromJSON(String json) {
    return ClientRegistrationContextJSON.fromJSON(json);
  }
  
  public static ClientRegistrationContext fromJSONBytes(byte[] json) {
    return ClientRegistrationContextJSON.fromJSON(json);
  }

  public static final class Builder {
    private Set<String> authenticationThreats;
    private EventInfo eventInfo;
    private String resource;
    public Builder authenticationThreats(Set<String> authenticationThreats) { this.authenticationThreats = authenticationThreats; return this; }
    public Builder eventInfo(EventInfo eventInfo) { this.eventInfo = eventInfo; return this; }
    public Builder resource(String resource) { this.resource = resource; return this; }
    public ClientRegistrationContext build() { return new ClientRegistrationContext(authenticationThreats, eventInfo, resource); }
  }
}
