/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

public enum AuthenticationThreats {
  BotDetected,
  BlocklistedIp,
  DormantAccount,
  DormantPassword,
  ImpossibleTravel,
  RecentIdentityChange,
  RecentPasswordChange,
  SuspiciousUserAgent,
  UnrecognizedDevice,
  UntrustedDevice
}
