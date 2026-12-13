/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

/**
 * Every key here is a new one. The key the suite authenticates with is never read, changed, or deleted.
 */
public class APIKeyTest extends BaseFunctionalTest {
  @Test
  public void apiKey_generatedIdAndKey() {
    // Use case: an API key created without an Id or a key value gets both from the server.
    expect(keyManager(() -> client.createAPIKey(request(key("Generated", "GET")))).apiKey())
        .hasElement(APIKey::id)
        .isNotEmpty(APIKey::key)
        .hasValue(APIKey::keyManager, false);
  }

  @Test
  public void apiKey_lifecycle() {
    // Use case: an API key is created with a chosen Id, read, replaced, patched, and deleted, after which it can no
    // longer be read.
    UUID id = UUID.randomUUID();

    expect(keyManager(() -> client.createAPIKeyWithId(id, request(key("Created", "GET")))).apiKey())
        .hasValue(APIKey::id, id)
        .isNotEmpty(APIKey::key)
        .hasValue(key -> key.metaData().attributes().get("description"), "Created")
        .hasValue(key -> key.permissions().endpoints().get("/api/user"), List.of("GET"))
        .hasElement(APIKey::insertInstant);
    expect(client.retrieveAPIKeyWithId(id).apiKey())
        .hasValue(APIKey::id, id);

    // Replace, then patch a single field
    expect(client.updateAPIKeyWithId(id, request(key("Replaced", "POST"))).apiKey())
        .hasValue(key -> key.metaData().attributes().get("description"), "Replaced")
        .hasValue(key -> key.permissions().endpoints().get("/api/user"), List.of("POST"));
    var description = APIKeyMetaData.builder().attributes(Map.of("description", "Patched")).build();
    expect(client.patchAPIKeyWithId(id, request(APIKey.builder().metaData(description).build())).apiKey())
        .hasValue(key -> key.metaData().attributes().get("description"), "Patched")
        .hasValue(key -> key.permissions().endpoints().get("/api/user"), List.of("POST"));

    assertEquals(client.deleteAPIKeyWithId(id), 200);
    assertNull(client.retrieveAPIKeyWithId(id));
  }

  /**
   * A key that may only call the user API with the given method.
   */
  private static APIKey key(String description, String method) {
    return APIKey.builder()
                 .metaData(APIKeyMetaData.builder().attributes(Map.of("description", description)).build())
                 .permissions(APIKeyPermissions.builder().endpoints(Map.of("/api/user", List.of(method))).build())
                 .build();
  }

  /**
   * Runs a call to the API key API, which only answers a key that is a key manager. The server refuses any other key
   * as unauthenticated, and that refusal skips the test.
   */
  private static <T> T keyManager(Supplier<T> call) {
    try {
      return call.get();
    } catch (FusionAuthException e) {
      if (e.status == 401) {
        throw new SkipException("The API key the suite authenticates with is not a key manager.");
      }
      throw e;
    }
  }

  private static APIKeyRequest request(APIKey key) {
    return APIKeyRequest.builder().apiKey(key).build();
  }
}
