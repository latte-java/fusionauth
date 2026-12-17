/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

/**
 * Wire values for members that the API types as {@code CoseAlgorithmIdentifier}. Those members are {@code Integer}s.
 */
public final class CoseAlgorithmIdentifier {
  public static final int ES256 = -7;

  public static final int ES384 = -35;

  public static final int ES512 = -36;

  public static final int PS256 = -37;

  public static final int PS384 = -38;

  public static final int PS512 = -39;

  public static final int RS256 = -257;

  public static final int RS384 = -258;

  public static final int RS512 = -259;

  private CoseAlgorithmIdentifier() {
  }
}
