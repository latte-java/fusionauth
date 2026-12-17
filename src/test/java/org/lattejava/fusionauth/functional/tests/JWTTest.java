/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class JWTTest extends BaseFunctionalTest {
  @Test
  public void issueJWT_forAnotherApplication() {
    // Use case: a user logged in to one application trades that access token for a token to a second application
    // they are registered for, and gets a refresh token for it as well when they present their current one.
    Application application = fixtures.application();
    Application other = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    fixtures.registration(user, other);
    LoginResponse login = client.loginWithId(login(user, application));

    IssueResponse issued = client.issueJWTWithId(login.token(), other.id(), login.refreshToken());
    expect(issued)
        .isNotEmpty(IssueResponse::token)
        .isNotEmpty(IssueResponse::refreshToken)
        .doesNotHaveValue(IssueResponse::token, login.token());

    // The new token is valid and belongs to the same user
    expect(client.validateJWTWithId(issued.token()).jwt())
        .hasValue(JWT::sub, user.id().toString())
        .hasValue(JWT::applicationId, other.id());
  }

  @Test
  public void publicKey_byKeyIdAndApplication() {
    // Use case: a public key is read by its key Id. An application that signs with the default shared secret has no
    // public key, and an unknown application has nothing at all.
    Application application = fixtures.application();
    String kid = client.retrieveJsonWebKeySetWithId().keys().getFirst().kid();

    expect(client.retrieveJwtPublicKey(null, kid))
        .isNotEmpty(PublicKeyResponse::publicKey);
    expect(client.retrieveJwtPublicKey(application.id(), null))
        .isEmpty(PublicKeyResponse::publicKey)
        .isEmpty(PublicKeyResponse::publicKeys);
    assertNull(client.retrieveJwtPublicKey(UUID.randomUUID(), null));
  }

  @Test
  public void reconcileJWT_unknownIdentityProvider() {
    // Use case: reconciling a token against an identity provider that does not exist is refused.
    Application application = fixtures.application();
    String token = client.vendJWTWithId(JWTVendRequest.builder().claims(Map.of("email", "reconcile@functional.test")).build()).token();

    var request = IdentityProviderLoginRequest.builder()
                                              .applicationId(application.id())
                                              .identityProviderId(UUID.randomUUID())
                                              .data(Map.of("token", token))
                                              .build();
    expectError(() -> client.reconcileJWTWithId(request))
        .hasStatus(400)
        .hasGeneralError("[InvalidIdentityProviderId]");
  }

  @Test
  public void refreshTokens_revoke() {
    // Use case: a user's refresh tokens are revoked by user and application, by the token itself, and by a request
    // body, and each time the user is left with none.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);

    // By user and application
    client.loginWithId(login(user, application));
    assertEquals(client.deleteJwtRefresh(user.id(), application.id(), null, null), 200);
    expect(client.retrieveRefreshTokensWithId(user.id()))
        .isEmpty(RefreshTokenResponse::refreshTokens);

    // By the token itself
    String token = client.loginWithId(login(user, application)).refreshToken();
    assertEquals(client.deleteJwtRefresh(null, null, token, null), 200);
    expect(client.retrieveRefreshTokensWithId(user.id()))
        .isEmpty(RefreshTokenResponse::refreshTokens);

    // By request body
    client.loginWithId(login(user, application));
    assertEquals(client.deleteJwtRefresh(null, null, null, RefreshTokenRevokeRequest.builder().userId(user.id()).build()), 200);
    expect(client.retrieveRefreshTokensWithId(user.id()))
        .isEmpty(RefreshTokenResponse::refreshTokens);
  }

  @Test
  public void validateJWT_accessToken() {
    // Use case: the access token from a login is validated. The decoded token carries the registered claims with its
    // times as real instants, FusionAuth's own claims as typed values with no grant type for a login, and the audience
    // among the remaining claims.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    LoginResponse login = client.loginWithId(login(user, application));

    JWT jwt = client.validateJWTWithId(login.token()).jwt();

    // Registered claims
    expect(jwt)
        .hasValue(JWT::sub, user.id().toString())
        .hasValue(JWT::iss, "functional.test")
        .isNotEmpty(JWT::jti)
        .hasNoElement(JWT::nbf);
    Instant now = Instant.now();
    assertTrue(Duration.between(jwt.iat(), now).abs().toMinutes() < 5, "Issued at [" + jwt.iat() + "]");
    assertTrue(jwt.exp().isAfter(now), "Expires at [" + jwt.exp() + "]");
    assertEquals(jwt.auth_time(), jwt.iat());

    // FusionAuth's claims
    expect(jwt)
        .hasValue(JWT::applicationId, application.id())
        .hasValue(JWT::tid, DEFAULT_TENANT_ID)
        .hasValue(JWT::authenticationType, "PASSWORD")
        .hasElement(JWT::sid)
        .isEmpty(JWT::roles)
        .hasValue(JWT::tty, "at")
        .hasNoElement(JWT::gty);

    // Everything else, the audience included
    expect(jwt)
        .hasValue(token -> token.otherClaims().get("aud"), application.id().toString());
  }

  @Test
  public void validateJWT_notAToken() {
    // Use case: a string that is not a token is refused as unauthorized.
    expectError(() -> client.validateJWTWithId("not-a-token"))
        .hasStatus(401);
  }

  @Test
  public void vendJWT_customClaims() {
    // Use case: a token is vended with custom claims and a lifetime, and the signed token carries those claims.
    var request = JWTVendRequest.builder().claims(Map.of("sub", "vended-subject", "tier", "gold")).timeToLiveInSeconds(60).build();

    String token = client.vendJWTWithId(request).token();
    String[] parts = token.split("\\.");
    assertEquals(parts.length, 3);
    String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
    assertTrue(payload.contains("\"sub\":\"vended-subject\""), payload);
    assertTrue(payload.contains("\"tier\":\"gold\""), payload);
  }

  private static LoginRequest login(User user, Application application) {
    return LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(application.id()).build();
  }
}
