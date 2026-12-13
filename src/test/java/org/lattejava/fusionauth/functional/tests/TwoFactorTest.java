/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class TwoFactorTest extends BaseFunctionalTest {
  @Test
  public void authenticator_enableLoginDisable() {
    // Use case: a logged in user generates a secret with their own token, enables an authenticator app with it, names
    // the method, completes a login with a code from the app, is trusted on that device afterward, and disables the
    // method again.
    User user = fixtures.user();
    String token = client.loginWithId(LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(fixtures.application().id()).build()).token();
    SecretResponse secret = client.generateTwoFactorSecretUsingJWTWithId(token);
    expect(secret)
        .isNotEmpty(SecretResponse::secret)
        .isNotEmpty(SecretResponse::secretBase32Encoded);

    // Enable the method, then name it
    var enable = TwoFactorRequest.builder().method("authenticator").secret(secret.secret()).code(code(secret)).build();
    expect(client.enableTwoFactorWithId(user.id(), enable))
        .isNotEmpty(TwoFactorResponse::recoveryCodes);
    String methodId = methods(user).getFirst().id();

    assertEquals(client.updateTwoFactorWithId(user.id(), TwoFactorUpdateRequest.builder().methodId(methodId).name("Phone").build()), 200);
    expect(methods(user).getFirst())
        .hasValue(TwoFactorMethod::method, "authenticator")
        .hasValue(TwoFactorMethod::name, "Phone");

    // A password alone no longer completes a login
    LoginResponse challenge = client.loginWithId(LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(fixtures.application().id()).build());
    expect(challenge)
        .isNotEmpty(LoginResponse::twoFactorId)
        .hasNoElement(LoginResponse::token)
        .hasValue(response -> response.methods().getFirst().id(), methodId);

    // Complete it with a code and trust the device
    var login = TwoFactorLoginRequest.builder().twoFactorId(challenge.twoFactorId()).code(code(secret)).trustComputer(true).build();
    LoginResponse completed = client.twoFactorLoginWithId(login);
    expect(completed)
        .isNotEmpty(LoginResponse::token)
        .isNotEmpty(LoginResponse::twoFactorTrustId)
        .hasValue(response -> response.user().id(), user.id());

    expect(client.retrieveTwoFactorStatusWithId(completed.twoFactorTrustId(), user.id(), null))
        .hasValue(TwoFactorStatusResponse::twoFactorTrustId, completed.twoFactorTrustId())
        .isNotEmpty(TwoFactorStatusResponse::trusts);
    var status = TwoFactorStatusRequest.builder().userId(user.id()).twoFactorTrustId(completed.twoFactorTrustId()).build();
    expect(client.retrieveTwoFactorStatusWithRequestWithId(status))
        .isNotEmpty(TwoFactorStatusResponse::trusts);

    // Disable the method
    assertEquals(client.deleteUserTwoFactorWithId(user.id(), methodId, code(secret), null), 200);
    assertEquals(methods(user), List.of());
  }

  @Test
  public void recoveryCodes_generate() {
    // Use case: a user with two-factor enabled is issued a fresh set of recovery codes. The codes are shown only when
    // they are issued, so reading them back succeeds but shows none, and a user without two-factor is refused.
    User user = fixtures.user();
    SecretResponse secret = client.generateTwoFactorSecretUsingJWTWithId(null);
    var enable = TwoFactorRequest.builder().method("authenticator").secret(secret.secret()).code(code(secret)).build();
    List<String> original = client.enableTwoFactorWithId(user.id(), enable).recoveryCodes();

    List<String> generated = client.generateTwoFactorRecoveryCodesWithId(user.id()).recoveryCodes();
    assertEquals(generated.size(), original.size());
    assertNotEquals(generated, original);
    expect(client.retrieveTwoFactorRecoveryCodesWithId(user.id()))
        .isEmpty(TwoFactorRecoveryCodeResponse::recoveryCodes);

    expectError(() -> client.retrieveTwoFactorRecoveryCodesWithId(fixtures.user().id()))
        .hasStatus(400)
        .hasGeneralError("[TwoFactorDisabled]");
  }

  @Test
  public void sendCode_forEnable() {
    // Use case: a code is sent to an email address so that the user can prove they own it before enabling email as a
    // two-factor method.
    User user = fixtures.user();
    var send = TwoFactorSendRequest.builder().userId(user.id()).method("email").email(user.email()).build();

    assertEquals((int) licensed(() -> client.sendTwoFactorCodeForEnableDisableWithId(send)), 200);
  }

  @Test
  public void sendCode_forLogin() {
    // Use case: during a two-factor login, a code is sent to the user through the method they chose.
    User user = fixtures.user();
    SecretResponse secret = client.generateTwoFactorSecretUsingJWTWithId(null);
    client.enableTwoFactorWithId(user.id(), TwoFactorRequest.builder().method("authenticator").secret(secret.secret()).code(code(secret)).build());
    LoginResponse challenge = client.loginWithId(LoginRequest.builder().loginId(user.email()).password(PASSWORD).applicationId(fixtures.application().id()).build());
    var send = TwoFactorSendRequest.builder().methodId(challenge.methods().getFirst().id()).build();

    assertEquals((int) licensed(() -> client.sendTwoFactorCodeForLoginUsingMethodWithId(challenge.twoFactorId(), send)), 200);
  }

  @Test
  public void startLogin_completeWithIssuedCode() {
    // Use case: a two-factor login is started on the user's behalf, which issues a code to deliver out of band, and
    // that code then completes the login.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);

    TwoFactorStartResponse started = client.startTwoFactorLoginWithId(TwoFactorStartRequest.builder().loginId(user.email()).applicationId(application.id()).build());
    expect(started)
        .isNotEmpty(TwoFactorStartResponse::code)
        .isNotEmpty(TwoFactorStartResponse::twoFactorId)
        .isEmpty(TwoFactorStartResponse::methods);

    var login = TwoFactorLoginRequest.builder().twoFactorId(started.twoFactorId()).code(started.code()).applicationId(application.id()).build();
    expect(client.twoFactorLoginWithId(login))
        .isNotEmpty(LoginResponse::token)
        .hasValue(response -> response.user().id(), user.id());
  }

  @Test
  public void status_untrustedUser() {
    // Use case: a user who has never completed a two-factor login has no trusts, whether asked by query or by request
    // body.
    User user = fixtures.user();

    expect(client.retrieveTwoFactorStatusWithId(unique("trust"), user.id(), null))
        .isEmpty(TwoFactorStatusResponse::trusts);
    expect(client.retrieveTwoFactorStatusWithRequestWithId(TwoFactorStatusRequest.builder().userId(user.id()).build()))
        .isEmpty(TwoFactorStatusResponse::trusts);
  }

  private List<TwoFactorMethod> methods(User user) {
    return client.retrieveUserWithId(user.id()).user().twoFactor().methods();
  }

  /**
   * The code an authenticator app would show right now for the secret: a six digit, thirty second, SHA-1 TOTP.
   */
  private static String code(SecretResponse secret) {
    try {
      Mac mac = Mac.getInstance("HmacSHA1");
      mac.init(new SecretKeySpec(Base64.getDecoder().decode(secret.secret()), "HmacSHA1"));
      byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(System.currentTimeMillis() / 30_000).array());
      int offset = hash[hash.length - 1] & 0xf;
      int binary = ByteBuffer.wrap(hash, offset, 4).getInt() & 0x7fffffff;
      return String.format("%06d", binary % 1_000_000);
    } catch (GeneralSecurityException e) {
      throw new AssertionError(e);
    }
  }
}
