/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.UserTwoFactorChallengeEventJSON;

@JSON
public record UserTwoFactorChallengeEvent(
    UUID applicationId,
    String clientRisk,
    User user) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return UserTwoFactorChallengeEventJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return UserTwoFactorChallengeEventJSON.toJSONBytes(this);
  }
  
  public static UserTwoFactorChallengeEvent fromJSON(String json) {
    return UserTwoFactorChallengeEventJSON.fromJSON(json);
  }
  
  public static UserTwoFactorChallengeEvent fromJSONBytes(byte[] json) {
    return UserTwoFactorChallengeEventJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID applicationId;
    private String clientRisk;
    private User user;
    public Builder applicationId(UUID applicationId) { this.applicationId = applicationId; return this; }
    public Builder clientRisk(String clientRisk) { this.clientRisk = clientRisk; return this; }
    public Builder user(User user) { this.user = user; return this; }
    public UserTwoFactorChallengeEvent build() { return new UserTwoFactorChallengeEvent(applicationId, clientRisk, user); }
  }
}
