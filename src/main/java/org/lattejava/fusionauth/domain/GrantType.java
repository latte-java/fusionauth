/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

/**
 * Wire values for members that the API types as {@code GrantType}. Those members are {@code String}s.
 */
public final class GrantType {
  public static final String authorization_code = "authorization_code";

  public static final String client_credentials = "client_credentials";

  public static final String device_code = "urn:ietf:params:oauth:grant-type:device_code";

  public static final String implicit = "implicit";

  public static final String password = "password";

  public static final String refresh_token = "refresh_token";

  public static final String token_exchange = "token_exchange";

  public static final String unknown = "unknown";

  private GrantType() {
  }
}
