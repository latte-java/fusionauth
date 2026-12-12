/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.TwoFactorUpdateRequestJSON;

@JSON
public record TwoFactorUpdateRequest(
    String methodId,
    String name,
    EventInfo eventInfo) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return TwoFactorUpdateRequestJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return TwoFactorUpdateRequestJSON.toJSONBytes(this);
  }
  
  public static TwoFactorUpdateRequest fromJSON(String json) {
    return TwoFactorUpdateRequestJSON.fromJSON(json);
  }
  
  public static TwoFactorUpdateRequest fromJSONBytes(byte[] json) {
    return TwoFactorUpdateRequestJSON.fromJSON(json);
  }

  public static final class Builder {
    private String methodId;
    private String name;
    private EventInfo eventInfo;
    public Builder methodId(String methodId) { this.methodId = methodId; return this; }
    public Builder name(String name) { this.name = name; return this; }
    public Builder eventInfo(EventInfo eventInfo) { this.eventInfo = eventInfo; return this; }
    public TwoFactorUpdateRequest build() { return new TwoFactorUpdateRequest(methodId, name, eventInfo); }
  }
}
