/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class LoginTest extends BaseFunctionalTest {
  @Test
  public void loginPing_recordsLogin() {
    // Use case: a login ping, sent both by path and by request body, records a login that shows up in the login
    // records for that user.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    long before = loginRecords(user).total();

    client.loginPingWithId(user.id(), application.id(), null);
    client.loginPingWithRequestWithId(LoginPingRequest.builder().userId(user.id()).applicationId(application.id()).build());

    // The server writes login records from a queue, so wait until both have arrived
    long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
    while (loginRecords(user).total() < before + 2 && System.nanoTime() < deadline) {
      LockSupport.parkNanos(Duration.ofMillis(250).toNanos());
    }
    expect(loginRecords(user))
        .hasValue(LoginRecordSearchResponse::total, before + 2)
        .hasValue(records -> records.logins().getFirst().applicationId(), application.id());
  }

  @Test
  public void login_registeredUser() {
    // Use case: a registered user logs in with a password and gets an access token, a refresh token, and their own
    // record with the roles they hold on the application.
    Application application = fixtures.application();
    fixtures.role(application, "member");
    User user = fixtures.user();
    fixtures.registration(user, application, "member");

    expect(client.loginWithId(login(user, application, PASSWORD)))
        .isNotEmpty(LoginResponse::token)
        .isNotEmpty(LoginResponse::refreshToken)
        .hasNoElement(LoginResponse::twoFactorId)
        .hasValue(response -> response.user().id(), user.id())
        .hasValue(response -> response.user().registrations().getFirst().roles(), Set.of("member"));
  }

  @Test
  public void login_wrongPassword() {
    // Use case: a login with the wrong password is refused, and the client reports it as nothing found, the same way
    // it reports any other 404.
    Application application = fixtures.application();
    User user = fixtures.user();

    assertNull(client.loginWithId(login(user, application, "not-the-password")));
  }

  @Test
  public void refreshToken_exchangeAndRevoke() {
    // Use case: the refresh token from a login is exchanged for a new access token, appears among the user's refresh
    // tokens, and stops working once it is revoked.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    LoginResponse login = client.loginWithId(login(user, application, PASSWORD));
    UUID tokenId = login.refreshTokenId();
    var exchange = RefreshRequest.builder().refreshToken(login.refreshToken()).build();

    // Exchange it
    expect(client.exchangeRefreshTokenForJWTWithId(exchange))
        .isNotEmpty(JWTRefreshResponse::token);

    // Find it by user and by its own Id
    expect(client.retrieveRefreshTokensWithId(user.id()))
        .isNotEmpty(RefreshTokenResponse::refreshTokens);
    expect(client.retrieveRefreshTokenByIdWithId(tokenId).refreshToken())
        .hasValue(RefreshToken::userId, user.id())
        .hasValue(RefreshToken::applicationId, application.id());

    // Revoke it
    assertEquals(client.revokeRefreshTokenByIdWithId(tokenId), 200);
    assertNull(client.retrieveRefreshTokenByIdWithId(tokenId));
    expectError(() -> client.exchangeRefreshTokenForJWTWithId(exchange))
        .hasStatus(400)
        .hasFieldError("refreshToken");
  }

  private LoginRecordSearchResponse loginRecords(User user) {
    var criteria = LoginRecordSearchCriteria.builder().userId(user.id()).build();
    return client.searchLoginRecordsWithId(LoginRecordSearchRequest.builder().retrieveTotal(true).search(criteria).build());
  }

  private static LoginRequest login(User user, Application application, String password) {
    return LoginRequest.builder().loginId(user.email()).password(password).applicationId(application.id()).build();
  }
}
