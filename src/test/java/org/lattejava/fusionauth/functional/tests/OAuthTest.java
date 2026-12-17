/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class OAuthTest extends BaseFunctionalTest {
  @Test
  public void deviceGrant_approveAndExchange() {
    // Use case: a caller with its own device approval page drives the whole device grant through the form-encoded
    // OAuth endpoints, and the device ends up with an access token for the user who approved it.
    Application application = deviceApplication();
    User user = fixtures.user();
    String clientId = application.id().toString();
    String clientSecret = Fixtures.clientSecret(application.id());

    // The device starts the grant
    var authorize = CreateDeviceAuthorizeRequest.builder().client_id(clientId).client_secret(clientSecret).scope("openid").build();
    DeviceResponse device = client.createDevice_authorize(authorize);
    expect(device)
        .isNotEmpty(DeviceResponse::device_code)
        .isNotEmpty(DeviceResponse::user_code);

    // The approval page looks up the code the user typed
    var lookup = CreateDeviceUserCodeRequest.builder().client_id(clientId).client_secret(clientSecret).user_code(device.user_code()).build();
    expect(client.createDeviceUserCode(lookup))
        .hasValue(DeviceUserCodeResponse::user_code, device.user_code())
        .hasValue(DeviceUserCodeResponse::client_id, clientId);

    // The user signs in and approves the device
    var signIn = CreateTokenRequest.builder()
                                   .client_id(clientId)
                                   .client_secret(clientSecret)
                                   .grant_type(GrantType.password)
                                   .username(user.email())
                                   .password(PASSWORD)
                                   .build();
    String userToken = client.createToken(signIn).access_token();
    var approve = CreateDeviceApproveRequest.builder().client_id(clientId).client_secret(clientSecret).token(userToken).user_code(device.user_code()).build();
    expect(client.createDeviceApprove(approve))
        .hasValue(DeviceApprovalResponse::deviceGrantStatus, "Approved")
        .hasValue(DeviceApprovalResponse::userId, user.id());

    // The device exchanges its code for a token, which the server recognizes
    var exchange = CreateTokenRequest.builder()
                                     .client_id(clientId)
                                     .client_secret(clientSecret)
                                     .grant_type(GrantType.device_code)
                                     .device_code(device.device_code())
                                     .build();
    AccessToken deviceToken = client.createToken(exchange);
    expect(deviceToken)
        .isNotEmpty(AccessToken::access_token)
        .hasValue(AccessToken::userId, user.id());

    var introspect = CreateIntrospectRequest.builder().client_id(clientId).client_secret(clientSecret).token(deviceToken.access_token()).build();
    expect(client.createIntrospect(introspect))
        .hasValue(IntrospectResponse::active, true)
        .hasValue(IntrospectResponse::sub, user.id().toString())
        .hasValue(IntrospectResponse::tid, DEFAULT_TENANT_ID)
        .hasValue(IntrospectResponse::gty, List.of(GrantType.device_code))
        .hasValue(IntrospectResponse::tty, "at")
        .hasElement(IntrospectResponse::exp);
  }

  @Test
  public void deviceValidate_pendingAndUnknownCode() {
    // Use case: a user code from a pending device grant is valid for its client, and a code that was never issued is
    // refused.
    Application application = deviceApplication();
    String clientId = application.id().toString();
    var authorize = CreateDeviceAuthorizeRequest.builder().client_id(clientId).client_secret(Fixtures.clientSecret(application.id())).scope("openid").build();
    DeviceResponse device = client.createDevice_authorize(authorize);

    assertEquals(client.retrieveDeviceValidate(device.user_code(), clientId), 200);
    expectError(() -> client.retrieveDeviceValidate("NOCODE", clientId))
        .hasStatus(400)
        .bodyContains("invalid_user_code");
  }

  @Test
  public void jsonWebKeySet_read() {
    // Use case: the public key set lists the tenant's signing keys, each with a key Id and a type.
    expect(client.retrieveJsonWebKeySetWithId())
        .isNotEmpty(JWKSResponse::keys)
        .isNotEmpty(keys -> keys.keys().getFirst().kid())
        .hasElement(keys -> keys.keys().getFirst().kty());
  }

  @Test
  public void logout_revokesRefreshToken() {
    // Use case: logging out with a refresh token, given as a parameter or in the request body, revokes it so it can no
    // longer be exchanged. A global logout revokes the user's other refresh tokens as well.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);

    // By parameter
    String first = login(user, application);
    assertEquals(client.createLogout(false, first, null), 200);
    expectError(() -> client.exchangeRefreshTokenForJWTWithId(RefreshRequest.builder().refreshToken(first).build()))
        .hasStatus(400)
        .hasFieldError("refreshToken");

    // By request body, for every session
    String second = login(user, application);
    login(user, application);
    assertEquals(client.createLogout(null, null, LogoutRequest.builder().global(true).refreshToken(second).build()), 200);
    expect(client.retrieveRefreshTokensWithId(user.id()))
        .isEmpty(RefreshTokenResponse::refreshTokens);
  }

  @Test
  public void openIdConfiguration_read() {
    // Use case: the discovery document names the issuer and the endpoints of this server and lists what it supports.
    expect(client.retrieveOpenIdConfigurationWithId())
        .isNotEmpty(OpenIdConfiguration::issuer)
        .hasValue(OpenIdConfiguration::token_endpoint, BASE_URL + "/oauth2/token")
        .hasValue(OpenIdConfiguration::jwks_uri, BASE_URL + "/.well-known/jwks.json")
        .isNotEmpty(OpenIdConfiguration::grant_types_supported)
        .isNotEmpty(OpenIdConfiguration::scopes_supported);
  }

  @Test
  public void token_unknownClient() {
    // Use case: a token request from a client the server does not know is refused, and the failure carries the status
    // and the OAuth error even though that body is not the standard errors object.
    var grant = CreateTokenRequest.builder()
                                  .client_id("not-a-client")
                                  .grant_type(GrantType.password)
                                  .username("nobody@functional.test")
                                  .password(PASSWORD)
                                  .build();

    expectError(() -> client.createToken(grant))
        .hasStatus(401)
        .bodyContains("invalid_client");
  }

  @Test
  public void userInfo_accessToken() {
    // Use case: user info is read with an access token from the password grant. A token from the Login API is not an
    // OAuth access token and is refused.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    var grant = CreateTokenRequest.builder()
                                  .grant_type("password")
                                  .client_id(application.id().toString())
                                  .client_secret(Fixtures.clientSecret(application.id()))
                                  .username(user.email())
                                  .password(PASSWORD)
                                  .scope("openid email")
                                  .build();
    AccessToken token = client.createToken(grant);
    expect(token)
        .isNotEmpty(AccessToken::access_token)
        .hasValue(AccessToken::userId, user.id());

    expect(client.retrieveUserInfoFromAccessTokenWithId(token.access_token()))
        .hasValue(UserinfoResponse::sub, user.id())
        .hasValue(UserinfoResponse::tid, DEFAULT_TENANT_ID)
        .hasValue(UserinfoResponse::email, user.email());

    String loginToken = client.loginWithId(LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(application.id()).build()).token();
    expectError(() -> client.retrieveUserInfoFromAccessTokenWithId(loginToken))
        .hasStatus(400)
        .bodyContains("invalid_token");
  }

  /**
   * An application with the device and password grants enabled, which the fixtures do not offer. Like the fixture,
   * this waits until the OAuth APIs can see the new application.
   */
  private Application deviceApplication() {
    UUID id = UUID.randomUUID();
    var oauth = OAuth2Configuration.builder()
                                   .clientSecret(Fixtures.clientSecret(id))
                                   .deviceVerificationURL("https://functional.test/device")
                                   .enabledGrants(Set.of(GrantType.device_code, GrantType.password))
                                   .build();
    var application = Application.builder().name(unique("application")).oauthConfiguration(oauth).build();
    Application created = client.createApplicationWithId(id, ApplicationRequest.builder().application(application).build()).application();

    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (client.retrieveOauthConfigurationWithId(id) == null && System.nanoTime() < deadline) {
      LockSupport.parkNanos(Duration.ofMillis(250).toNanos());
    }
    return created;
  }

  private String login(User user, Application application) {
    return client.loginWithId(LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(application.id()).build()).refreshToken();
  }
}
