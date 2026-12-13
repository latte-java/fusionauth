/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import org.lattejava.fusionauth.domain.Key;

import static org.testng.Assert.*;

public class KeyTest extends BaseFunctionalTest {
  @Test
  public void key_generate() {
    // Use case: a key pair is generated with a chosen Id, read, renamed, found by search and in the full listing, and
    // deleted, after which it can no longer be read. The private key is never returned.
    UUID id = UUID.randomUUID();
    String name = unique("key");

    var key = Key.builder().name(name).algorithm(KeyAlgorithm.RS256).length(2048).build();
    expect(client.generateKeyWithId(id, request(key)).key())
        .hasValue(Key::id, id)
        .hasValue(Key::name, name)
        .hasValue(Key::algorithm, KeyAlgorithm.RS256)
        .hasValue(Key::type, KeyType.RSA)
        .hasValue(Key::length, 2048)
        .isNotEmpty(Key::kid)
        .isNotEmpty(Key::publicKey)
        .isNotEmpty(Key::certificate)
        .hasNoElement(Key::privateKey);
    expect(client.retrieveKeyWithId(id).key())
        .hasValue(Key::name, name);

    // Only the name of a key can change
    String renamed = unique("key");
    expect(client.updateKeyWithId(id, request(Key.builder().name(renamed).build())).key())
        .hasValue(Key::name, renamed)
        .hasValue(Key::algorithm, KeyAlgorithm.RS256);

    // Find it by search and in the full listing
    var search = KeySearchRequest.builder().search(KeySearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchKeysWithId(search))
        .hasValue(KeySearchResponse::total, 1L)
        .hasValue(found -> found.keys().getFirst().id(), id);
    assertTrue(client.retrieveKeysWithId().keys().stream().anyMatch(listed -> id.equals(listed.id())));

    assertEquals(client.deleteKeyWithId(id), 200);
    assertNull(client.retrieveKeyWithId(id));
  }

  @Test
  public void key_generateWithoutId() {
    // Use case: a key generated without an Id gets one from the server, and an elliptic curve algorithm produces an
    // elliptic curve key.
    var key = Key.builder().name(unique("key")).algorithm(KeyAlgorithm.ES256).build();

    expect(client.generateKey(request(key)).key())
        .hasElement(Key::id)
        .hasValue(Key::type, KeyType.EC)
        .isNotEmpty(Key::publicKey);
  }

  @Test
  public void key_import() {
    // Use case: an HMAC secret is imported with and without a chosen Id, and the secret is never returned.
    UUID id = UUID.randomUUID();

    expect(client.importKeyWithId(id, request(hmac().build())).key())
        .hasValue(Key::id, id)
        .hasValue(Key::algorithm, KeyAlgorithm.HS256)
        .hasValue(Key::type, KeyType.HMAC)
        .isNotEmpty(Key::kid)
        .hasNoElement(Key::secret);
    expect(client.importKey(request(hmac().build())).key())
        .hasElement(Key::id)
        .hasNoElement(Key::secret);
  }

  @Test
  public void key_nameRequired() {
    // Use case: generating a key with no name is refused as a validation failure that names the missing field.
    var key = Key.builder().algorithm(KeyAlgorithm.RS256).length(2048).build();

    expectError(() -> client.generateKey(request(key)))
        .hasStatus(400)
        .hasFieldError("key.name");
  }

  @Test
  @SuppressWarnings("deprecation")
  public void key_searchByDeprecatedName() {
    // Use case: a search called by an operation name kept as a deprecated alias returns the same result as the name
    // that replaced it.
    KeySearchResponse current = client.searchKeysByParametersWithId(null, null, null, 1, null, 0);
    KeySearchResponse deprecated = client.searchKeys(null, null, null, 1, null, 0);

    expect(deprecated)
        .hasElement(KeySearchResponse::total)
        .hasValue(KeySearchResponse::total, current.total())
        .hasValue(found -> found.keys().getFirst().id(), current.keys().getFirst().id());
  }

  private static Key.Builder hmac() {
    String secret = Base64.getEncoder().encodeToString(unique("functional-secret").getBytes(StandardCharsets.UTF_8));
    return Key.builder().name(unique("key")).algorithm(KeyAlgorithm.HS256).type(KeyType.HMAC).secret(secret);
  }

  private static KeyRequest request(Key key) {
    return KeyRequest.builder().key(key).build();
  }
}
