/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

/**
 * A value of {@code CoseAlgorithmIdentifier}. The members that hold one are {@code Integer}s, so a value the spec
 * does not list still reads. Each record with such a member has an accessor and a builder method named
 * {@code coseAlgorithmIdentifier} that use this type.
 */
public record CoseAlgorithmIdentifier(int value) {
  public static final CoseAlgorithmIdentifier ES256 = new CoseAlgorithmIdentifier(-7);

  public static final CoseAlgorithmIdentifier ES384 = new CoseAlgorithmIdentifier(-35);

  public static final CoseAlgorithmIdentifier ES512 = new CoseAlgorithmIdentifier(-36);

  public static final CoseAlgorithmIdentifier PS256 = new CoseAlgorithmIdentifier(-37);

  public static final CoseAlgorithmIdentifier PS384 = new CoseAlgorithmIdentifier(-38);

  public static final CoseAlgorithmIdentifier PS512 = new CoseAlgorithmIdentifier(-39);

  public static final CoseAlgorithmIdentifier RS256 = new CoseAlgorithmIdentifier(-257);

  public static final CoseAlgorithmIdentifier RS384 = new CoseAlgorithmIdentifier(-258);

  public static final CoseAlgorithmIdentifier RS512 = new CoseAlgorithmIdentifier(-259);

  /**
   * The constant for a listed value, a new instance for any other, or {@code null} for {@code null}.
   */
  public static CoseAlgorithmIdentifier of(Integer value) {
    if (value == null) {
      return null;
    }
    return switch (value) {
      case -7 -> ES256;
      case -35 -> ES384;
      case -36 -> ES512;
      case -37 -> PS256;
      case -38 -> PS384;
      case -39 -> PS512;
      case -257 -> RS256;
      case -258 -> RS384;
      case -259 -> RS512;
      default -> new CoseAlgorithmIdentifier(value);
    };
  }
}
