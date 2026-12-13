/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class LambdaTest extends BaseFunctionalTest {
  private static final String BODY = "function populate(jwt, user, registration) { jwt.functional = true; }";

  @Test
  public void lambda_bodyRequired() {
    // Use case: creating a lambda with no body is refused as a validation failure that names the missing field.
    var lambda = Lambda.builder().name(unique("lambda")).type(LambdaType.JWTPopulate).build();

    expectError(() -> client.createLambda(request(lambda)))
        .hasStatus(400)
        .hasFieldError("lambda.body");
  }

  @Test
  public void lambda_generatedId() {
    // Use case: a lambda created without an Id gets one from the server.
    expect(client.createLambda(request(lambda(unique("lambda")).build())).lambda())
        .hasElement(Lambda::id)
        .hasValue(Lambda::body, BODY);
  }

  @Test
  public void lambda_lifecycle() {
    // Use case: a lambda is created with a chosen Id, read, replaced, patched, found by search and by type, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("lambda");

    expect(client.createLambdaWithId(id, request(lambda(name).build())).lambda())
        .hasValue(Lambda::id, id)
        .hasValue(Lambda::name, name)
        .hasValue(Lambda::type, LambdaType.JWTPopulate)
        .hasValue(Lambda::engineType, LambdaEngineType.GraalJS)
        .hasValue(Lambda::debug, false)
        .hasElement(Lambda::insertInstant);
    expect(client.retrieveLambdaWithId(id).lambda())
        .hasValue(Lambda::body, BODY);

    // Replace, then patch a single field
    String renamed = unique("lambda");
    expect(client.updateLambdaWithId(id, request(lambda(renamed).build())).lambda())
        .hasValue(Lambda::name, renamed);
    expect(client.patchLambdaWithId(id, request(Lambda.builder().debug(true).build())).lambda())
        .hasValue(Lambda::name, renamed)
        .hasValue(Lambda::debug, true);

    // Find it by search and among the lambdas of its type
    var search = LambdaSearchRequest.builder().search(LambdaSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchLambdasWithId(search))
        .hasValue(LambdaSearchResponse::total, 1L)
        .hasValue(found -> found.lambdas().getFirst().id(), id);
    assertTrue(client.retrieveLambdasByTypeWithId("JWTPopulate").lambdas().stream().anyMatch(lambda -> id.equals(lambda.id())));

    assertEquals(client.deleteLambdaWithId(id), 200);
    assertNull(client.retrieveLambdaWithId(id));
  }

  private static Lambda.Builder lambda(String name) {
    return Lambda.builder().name(name).type(LambdaType.JWTPopulate).body(BODY);
  }

  private static LambdaRequest request(Lambda lambda) {
    return LambdaRequest.builder().lambda(lambda).build();
  }
}
