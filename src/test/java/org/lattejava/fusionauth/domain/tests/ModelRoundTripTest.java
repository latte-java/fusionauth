/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

/**
 * Representative round-trip coverage across the type-mapping surface: nested @JSON records, enums,
 * free-form Map<String, Object> data, Set/List of String, Instant (EPOCH_MILLIS), UUID, and the
 * polymorphic IdentityProviderField hierarchy.
 */
public class ModelRoundTripTest {
  @Test
  public void applicationWithNestedRecordsEnumsAndData() {
    Application app = Application.builder()
        .id(UUID.fromString("00000000-0000-0000-0000-0000000000aa"))
        .name("My App")
        .active(Boolean.TRUE)
        .insertInstant(Instant.ofEpochMilli(1_700_000_000_000L))
        .data(Map.of("color", "blue", "rank", 7L))
        .jwtConfiguration(JWTConfiguration.builder()
            .enabled(Boolean.TRUE)
            .timeToLiveInSeconds(3600)
            .refreshTokenUsagePolicy(RefreshTokenUsagePolicy.OneTimeUse)
            .build())
        .roles(List.of(ApplicationRole.builder().name("admin").isDefault(Boolean.TRUE).build()))
        .build();

    Application parsed = Application.fromJSON(app.toJSON());

    Assert.assertEquals(parsed.id(), app.id());
    Assert.assertEquals(parsed.name(), "My App");
    Assert.assertEquals(parsed.active(), Boolean.TRUE);
    Assert.assertEquals(parsed.insertInstant(), Instant.ofEpochMilli(1_700_000_000_000L));
    Assert.assertEquals(parsed.data().get("color"), "blue");
    Assert.assertEquals(parsed.jwtConfiguration().refreshTokenUsagePolicy(), RefreshTokenUsagePolicy.OneTimeUse);
    Assert.assertEquals(parsed.jwtConfiguration().timeToLiveInSeconds(), Integer.valueOf(3600));
    Assert.assertEquals(parsed.roles().getFirst().name(), "admin");
  }

  @Test
  public void jwtTimesAreSecondsAndUnknownClaimsStayAtTheTopLevel() {
    // Use case: a token's times are written and read as seconds since the epoch, a claim with no component of its own
    // is written and read at the top level, and the audience reads whether it is one value or a list.
    String json = """
        {
          "aud": ["first", "second"],
          "exp": 1700003600,
          "iat": 1700000000,
          "sub": "user",
          "tid": "00000000-0000-0000-0000-0000000000aa",
          "plan": "gold"
        }
        """;

    JWT parsed = JWT.fromJSON(json);
    Assert.assertEquals(parsed.exp(), Instant.ofEpochSecond(1_700_003_600L));
    Assert.assertEquals(parsed.iat(), Instant.ofEpochSecond(1_700_000_000L));
    Assert.assertEquals(parsed.tid(), UUID.fromString("00000000-0000-0000-0000-0000000000aa"));
    Assert.assertEquals(parsed.aud(), List.of("first", "second"));
    Assert.assertEquals(parsed.otherClaims(), Map.of("plan", "gold"));
    Assert.assertEquals(JWT.fromJSON("""
        {"aud": "only"}
        """).aud(), "only");

    String written = parsed.toJSON();
    Assert.assertTrue(written.contains("\"exp\":1700003600"), written);
    Assert.assertTrue(written.contains("\"plan\":\"gold\""), written);
    Assert.assertFalse(written.contains("otherClaims"), written);
    Assert.assertEquals(JWT.fromJSON(written), parsed);
  }

  @Test
  public void auditLogValuesTakeAnyJSONValue() {
    // Use case: an audit log's old and new values read and write back whether each is an object, a string or a number.
    String json = """
        {
          "newValue": {"setting": "after", "count": 2},
          "oldValue": "before"
        }
        """;

    AuditLog parsed = AuditLog.fromJSON(json);
    Assert.assertEquals(parsed.newValue(), Map.of("setting", "after", "count", 2L));
    Assert.assertEquals(parsed.oldValue(), "before");
    Assert.assertEquals(AuditLog.fromJSON(parsed.toJSON()), parsed);
    Assert.assertEquals(AuditLog.fromJSON("""
        {"newValue": 42}
        """).newValue(), 42L);
  }

  @Test
  public void coseAlgorithmIsANumberOnTheWireAndANamedTypeInJava() {
    // Use case: a COSE algorithm is read and written as its number, a listed one reads as its shared constant, one the
    // spec does not list still reads, and the builder takes the named type.
    PublicKeyCredentialParameters listed = PublicKeyCredentialParameters.fromJSON("""
        {"alg": -7}
        """);
    Assert.assertSame(listed.coseAlgorithmIdentifier(), CoseAlgorithmIdentifier.ES256);

    // Not listed in the spec
    PublicKeyCredentialParameters unlisted = PublicKeyCredentialParameters.fromJSON("""
        {"alg": -8}
        """);
    Assert.assertEquals(unlisted.alg(), Integer.valueOf(-8));
    Assert.assertEquals(unlisted.coseAlgorithmIdentifier(), new CoseAlgorithmIdentifier(-8));

    // Absent
    Assert.assertNull(PublicKeyCredentialParameters.fromJSON("{}").coseAlgorithmIdentifier());

    // Written from the named type
    WebAuthnCredential credential = WebAuthnCredential.builder()
        .coseAlgorithmIdentifier(CoseAlgorithmIdentifier.RS256)
        .build();
    Assert.assertEquals(credential.toJSON(), """
        {"algorithm":-257}""");
  }

  @Test
  public void userRegistrationWithSetAndListAndData() {
    UserRegistration reg = UserRegistration.builder()
        .id(UUID.fromString("00000000-0000-0000-0000-0000000000bb"))
        .username("alice")
        .roles(Set.of("admin", "user"))
        .preferredLanguages(List.of("en", "fr"))
        .data(Map.of("nested", Map.of("k", "v")))
        .verified(Boolean.TRUE)
        .build();

    UserRegistration parsed = UserRegistration.fromJSON(reg.toJSON());

    Assert.assertEquals(parsed.username(), "alice");
    Assert.assertEquals(parsed.roles(), Set.of("admin", "user"));
    Assert.assertEquals(parsed.preferredLanguages(), List.of("en", "fr"));
    Assert.assertEquals(parsed.data().get("nested"), Map.of("k", "v"));
    Assert.assertEquals(parsed.verified(), Boolean.TRUE);
  }

  @Test
  public void identityProviderPolymorphismRoundTrips() {
    GoogleIdentityProvider google = GoogleIdentityProvider.builder()
        .name("Google")
        .debug(Boolean.TRUE)
        .client_id("client-123")
        .build();

    String json = google.toJSON();
    Assert.assertTrue(json.contains("\"type\":\"Google\""), "discriminator written: " + json);

    IdentityProviderField parsed = IdentityProviderField.fromJSON(json);
    Assert.assertTrue(parsed instanceof GoogleIdentityProvider, "deserialized to concrete subtype");
    Assert.assertEquals(((GoogleIdentityProvider) parsed).client_id(), "client-123");
  }
}
