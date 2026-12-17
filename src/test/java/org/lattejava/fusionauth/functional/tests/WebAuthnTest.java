/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class WebAuthnTest extends BaseFunctionalTest {
  @Test
  public void ceremony_registrationAndLogin() {
    // Use case: with passkeys enabled on the tenant, a registration ceremony starts with a challenge for the user. A
    // user with no passkey cannot start a login, and a completion that no authenticator produced is refused.
    User user = fixtures.user();
    Application application = fixtures.application();
    licensed(() -> client.patchTenantWithId(DEFAULT_TENANT_ID, webAuthn(true)));

    try {
      // Registration
      var start = WebAuthnRegisterStartRequest.builder().userId(user.id()).displayName("Laptop").name("laptop").workflow(WebAuthnWorkflow.bootstrap).build();
      expect(client.startWebAuthnRegistrationWithId(start).options())
          .isNotEmpty(PublicKeyCredentialCreationOptions::challenge)
          .isNotEmpty(PublicKeyCredentialCreationOptions::pubKeyCredParams)
          .hasElement(PublicKeyCredentialCreationOptions::user);

      var attestation = WebAuthnAuthenticatorRegistrationResponse.builder().attestationObject(encoded("attestation")).clientDataJSON(encoded("client-data")).build();
      var registration = WebAuthnPublicKeyRegistrationRequest.builder().id(encoded("credential")).response(attestation).type("public-key").build();
      expectError(() -> client.completeWebAuthnRegistrationWithId(
          WebAuthnRegisterCompleteRequest.builder().credential(registration).origin(BASE_URL).rpId("localhost").userId(user.id()).build()));

      // Login
      var login = WebAuthnStartRequest.builder().applicationId(application.id()).userId(user.id()).workflow(WebAuthnWorkflow.bootstrap).build();
      expectError(() -> client.startWebAuthnLoginWithId(login))
          .hasStatus(400)
          .hasFieldError("userId");

      var assertion = WebAuthnAuthenticatorAuthenticationResponse.builder()
                                                                 .authenticatorData(encoded("authenticator-data"))
                                                                 .clientDataJSON(encoded("client-data"))
                                                                 .signature(encoded("signature"))
                                                                 .build();
      var authentication = WebAuthnPublicKeyAuthenticationRequest.builder().id(encoded("credential")).response(assertion).type("public-key").build();
      var complete = WebAuthnLoginRequest.builder().applicationId(application.id()).credential(authentication).origin(BASE_URL).rpId("localhost").build();
      expectError(() -> client.completeWebAuthnAssertionWithId(complete));
      expectError(() -> client.completeWebAuthnLoginWithId(complete));
    } finally {
      client.patchTenantWithId(DEFAULT_TENANT_ID, webAuthn(false));
    }
  }

  @Test
  public void credential_importAndDelete() {
    // Use case: passkeys are imported for a user, read by Id and by user, and deleted one at a time and all at once.
    User user = fixtures.user();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    var request = WebAuthnCredentialImportRequest.builder().credentials(List.of(credential(first, user), credential(second, user))).build();
    assertEquals((int) licensed(() -> client.importWebAuthnCredentialWithId(request)), 200);

    expect(client.retrieveWebAuthnCredentialWithId(first).credential())
        .hasValue(WebAuthnCredential::userId, user.id())
        .hasValue(WebAuthnCredential::relyingPartyId, "localhost")
        .hasValue(WebAuthnCredential::coseAlgorithmIdentifier, CoseAlgorithmIdentifier.ES256);
    expect(client.retrieveWebAuthnCredentialsForUserWithId(user.id()))
        .hasValue(response -> response.credentials().size(), 2);

    // Delete one by its Id, then the rest by user
    assertEquals(client.deleteWebAuthnCredentialWithId(first), 200);
    assertNull(client.retrieveWebAuthnCredentialWithId(first));
    assertEquals(client.deleteWebAuthnCredentialsForUserWithId(user.id()), 200);
    expect(client.retrieveWebAuthnCredentialsForUserWithId(user.id()))
        .isEmpty(WebAuthnCredentialResponse::credentials);
  }

  @Test
  public void credential_noneAndMissing() {
    // Use case: a user with no passkeys has an empty list, and a passkey that does not exist reads as nothing. Neither
    // needs a license.
    User user = fixtures.user();

    expect(client.retrieveWebAuthnCredentialsForUserWithId(user.id()))
        .isEmpty(WebAuthnCredentialResponse::credentials);
    assertNull(client.retrieveWebAuthnCredentialWithId(UUID.randomUUID()));
  }

  /**
   * A passkey to import, with ES256 as its algorithm.
   */
  private static WebAuthnCredential credential(UUID id, User user) {
    return WebAuthnCredential.builder()
                             .id(id)
                             .userId(user.id())
                             .credentialId(encoded(id.toString()))
                             .displayName("Laptop")
                             .name("laptop")
                             .publicKey(encoded("public-key-" + id))
                             .relyingPartyId("localhost")
                             .coseAlgorithmIdentifier(CoseAlgorithmIdentifier.ES256)
                             .signCount(0)
                             .build();
  }

  private static String encoded(String value) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
  }

  private static TenantRequest webAuthn(boolean enabled) {
    var workflow = TenantWebAuthnWorkflowConfiguration.builder().enabled(enabled).build();
    var configuration = TenantWebAuthnConfiguration.builder().enabled(enabled).bootstrapWorkflow(workflow).relyingPartyId("localhost").build();
    return TenantRequest.builder().tenant(Tenant.builder().webAuthnConfiguration(configuration).build()).build();
  }
}
