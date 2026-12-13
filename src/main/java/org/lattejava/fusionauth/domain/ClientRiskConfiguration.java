/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.ClientRiskConfigurationJSON;

@JSON
public record ClientRiskConfiguration(
    Boolean blocklistedIp,
    Boolean botDetected,
    Boolean dormantAccount,
    Boolean dormantPassword,
    Boolean impossibleTravel,
    Boolean recentIdentityChange,
    Boolean recentPasswordChange,
    Boolean suspiciousUserAgent,
    Boolean unrecognizedDevice,
    Boolean untrustedDevice,
    Boolean enabled) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return ClientRiskConfigurationJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return ClientRiskConfigurationJSON.toJSONBytes(this);
  }
  
  public static ClientRiskConfiguration fromJSON(String json) {
    return ClientRiskConfigurationJSON.fromJSON(json);
  }
  
  public static ClientRiskConfiguration fromJSONBytes(byte[] json) {
    return ClientRiskConfigurationJSON.fromJSON(json);
  }

  public static final class Builder {
    private Boolean blocklistedIp;
    private Boolean botDetected;
    private Boolean dormantAccount;
    private Boolean dormantPassword;
    private Boolean impossibleTravel;
    private Boolean recentIdentityChange;
    private Boolean recentPasswordChange;
    private Boolean suspiciousUserAgent;
    private Boolean unrecognizedDevice;
    private Boolean untrustedDevice;
    private Boolean enabled;
    public Builder blocklistedIp(Boolean blocklistedIp) { this.blocklistedIp = blocklistedIp; return this; }
    public Builder botDetected(Boolean botDetected) { this.botDetected = botDetected; return this; }
    public Builder dormantAccount(Boolean dormantAccount) { this.dormantAccount = dormantAccount; return this; }
    public Builder dormantPassword(Boolean dormantPassword) { this.dormantPassword = dormantPassword; return this; }
    public Builder impossibleTravel(Boolean impossibleTravel) { this.impossibleTravel = impossibleTravel; return this; }
    public Builder recentIdentityChange(Boolean recentIdentityChange) { this.recentIdentityChange = recentIdentityChange; return this; }
    public Builder recentPasswordChange(Boolean recentPasswordChange) { this.recentPasswordChange = recentPasswordChange; return this; }
    public Builder suspiciousUserAgent(Boolean suspiciousUserAgent) { this.suspiciousUserAgent = suspiciousUserAgent; return this; }
    public Builder unrecognizedDevice(Boolean unrecognizedDevice) { this.unrecognizedDevice = unrecognizedDevice; return this; }
    public Builder untrustedDevice(Boolean untrustedDevice) { this.untrustedDevice = untrustedDevice; return this; }
    public Builder enabled(Boolean enabled) { this.enabled = enabled; return this; }
    public ClientRiskConfiguration build() { return new ClientRiskConfiguration(blocklistedIp, botDetected, dormantAccount, dormantPassword, impossibleTravel, recentIdentityChange, recentPasswordChange, suspiciousUserAgent, unrecognizedDevice, untrustedDevice, enabled); }
  }
}
