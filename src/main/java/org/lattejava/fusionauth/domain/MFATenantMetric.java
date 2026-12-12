/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.MFATenantMetricJSON;

@JSON
public record MFATenantMetric(
    Long challengeCount,
    Long failedAttemptCount,
    Long successCount) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return MFATenantMetricJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return MFATenantMetricJSON.toJSONBytes(this);
  }
  
  public static MFATenantMetric fromJSON(String json) {
    return MFATenantMetricJSON.fromJSON(json);
  }
  
  public static MFATenantMetric fromJSONBytes(byte[] json) {
    return MFATenantMetricJSON.fromJSON(json);
  }

  public static final class Builder {
    private Long challengeCount;
    private Long failedAttemptCount;
    private Long successCount;
    public Builder challengeCount(Long challengeCount) { this.challengeCount = challengeCount; return this; }
    public Builder failedAttemptCount(Long failedAttemptCount) { this.failedAttemptCount = failedAttemptCount; return this; }
    public Builder successCount(Long successCount) { this.successCount = successCount; return this; }
    public MFATenantMetric build() { return new MFATenantMetric(challengeCount, failedAttemptCount, successCount); }
  }
}
