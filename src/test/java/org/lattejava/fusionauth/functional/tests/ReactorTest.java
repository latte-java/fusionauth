/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ReactorTest extends BaseFunctionalTest {
  @Test
  public void reactor_activationNeedsLicenseId() {
    // Use case: activating a license without a license Id is refused as a validation failure, and nothing is
    // activated.
    expectError(() -> client.activateReactorWithId(ReactorRequest.builder().build()))
        .hasStatus(400)
        .hasFieldError("licenseId");
  }

  @Test
  public void reactor_statusAndMetrics() {
    // Use case: the license status reports whether the server is licensed along with the state of each licensed
    // feature, and the metrics are readable with or without a license.
    expect(client.retrieveReactorStatusWithId().status())
        .hasElement(ReactorStatus::licensed)
        .hasElement(ReactorStatus::webAuthn)
        .hasElement(ReactorStatus::entityManagement);
    expect(client.retrieveReactorMetricsWithId().metrics())
        .hasElement(ReactorMetrics::breachedPasswordMetrics)
        .hasElement(ReactorMetrics::mfaMetrics);
  }

  @Test
  public void reactor_unlicensed() {
    // Use case: on a server with no license, deactivating is accepted and changes nothing, and regenerating the
    // license keys is refused. A licensed server is left alone, because both calls would take its license away.
    if (client.retrieveReactorStatusWithId().status().licensed()) {
      throw new SkipException("The server is licensed, and this test would deactivate it.");
    }

    assertEquals(client.deactivateReactorWithId(), 200);
    expectError(() -> client.regenerateReactorKeysWithId())
        .hasStatus(400)
        .hasGeneralError("[RegenerationNotAllowed]");
    expect(client.retrieveReactorStatusWithId().status())
        .hasValue(ReactorStatus::licensed, false);
  }
}
