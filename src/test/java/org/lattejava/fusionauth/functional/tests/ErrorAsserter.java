/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;

import static org.testng.Assert.*;

/**
 * Fluent assertions on a call the server refused: its status code and the errors in its body. Start a chain with
 * {@link BaseFunctionalTest#expectError}.
 *
 * <pre>{@code
 * expectError(() -> client.createGroup(request))
 *     .hasStatus(400)
 *     .hasFieldError("group.name");
 * }</pre>
 */
public class ErrorAsserter {
  private final FusionAuthException error;

  public ErrorAsserter(FusionAuthException error) {
    this.error = error;
  }

  /**
   * Asserts that the raw response body contains the given text. Use it for bodies that are not the standard errors
   * object, such as an OAuth error.
   */
  public ErrorAsserter bodyContains(String part) {
    assertTrue(error.rawBody != null && error.rawBody.contains(part), "Body [" + error.rawBody + "] does not contain [" + part + "]");
    return this;
  }

  /**
   * Asserts that the body reports an error on the given field, such as {@code user.email}.
   */
  public ErrorAsserter hasFieldError(String field) {
    assertNotNull(error.errors, "Body [" + error.rawBody + "] is not an errors object");
    assertTrue(error.errors.fieldErrors().containsKey(field), "No error on [" + field + "] in [" + error.rawBody + "]");
    return this;
  }

  /**
   * Asserts that the body reports a general error with the given code, such as {@code [notLicensed]}.
   */
  public ErrorAsserter hasGeneralError(String code) {
    assertNotNull(error.errors, "Body [" + error.rawBody + "] is not an errors object");
    assertTrue(error.errors.generalErrors().stream().anyMatch(general -> code.equals(general.code())),
        "No general error [" + code + "] in [" + error.rawBody + "]");
    return this;
  }

  public ErrorAsserter hasStatus(int expected) {
    assertEquals(error.status, expected, "Body [" + error.rawBody + "]");
    return this;
  }
}
