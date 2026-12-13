/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

public enum MultiFactorLoginPolicy {
  ChallengeOnHighRisk,
  ChallengeOnMediumRisk,
  Disabled,
  Enabled,
  Required
}
