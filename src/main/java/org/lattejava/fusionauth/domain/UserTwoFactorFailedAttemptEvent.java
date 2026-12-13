/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.UserTwoFactorFailedAttemptEventJSON;

@JSON
public record UserTwoFactorFailedAttemptEvent(
    UUID applicationId,
    String clientRisk,
    String messageType,
    String method,
    User user) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return UserTwoFactorFailedAttemptEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return UserTwoFactorFailedAttemptEventJSON.toJSONBytes(this);
  }
  
  public static UserTwoFactorFailedAttemptEvent fromJSON(String json) {
    return UserTwoFactorFailedAttemptEventJSON.fromJSON(json);
  }
  
  public static UserTwoFactorFailedAttemptEvent fromJSONBytes(byte[] json) {
    return UserTwoFactorFailedAttemptEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID applicationId;
    private String clientRisk;
    private String messageType;
    private String method;
    private User user;
    public Builder applicationId(UUID applicationId) { this.applicationId = applicationId; return this; }
    public Builder clientRisk(String clientRisk) { this.clientRisk = clientRisk; return this; }
    public Builder messageType(String messageType) { this.messageType = messageType; return this; }
    public Builder method(String method) { this.method = method; return this; }
    public Builder user(User user) { this.user = user; return this; }
    public UserTwoFactorFailedAttemptEvent build() { return new UserTwoFactorFailedAttemptEvent(applicationId, clientRisk, messageType, method, user); }
  }
}
