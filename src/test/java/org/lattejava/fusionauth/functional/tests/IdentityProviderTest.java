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

public class IdentityProviderTest extends BaseFunctionalTest {
  @Test
  public void connectionTest_startAndRead() {
    // Use case: a connection test is started for an identity provider, and its results can be read by the Id the
    // server handed back. Nobody has logged in through the test yet, so it has not succeeded.
    UUID id = external(client.createIdentityProvider(request(provider(unique("provider")).build()))).id();

    var start = IdentityProviderConnectionTestRequest.builder().identityProviderId(id).tenantId(DEFAULT_TENANT_ID).build();
    String connectionTestId = client.startIdentityProviderConnectionTestWithId(start).connectionTestId();
    assertNotNull(connectionTestId);

    expect(client.retrieveIdentityProviderConnectionTestResultsWithId(connectionTestId).result())
        .hasValue(IdentityProviderConnectionTestResult::identityProviderId, id)
        .hasValue(IdentityProviderConnectionTestResult::success, false)
        .hasElement(IdentityProviderConnectionTestResult::startInstant)
        .isEmpty(IdentityProviderConnectionTestResult::steps);
  }

  @Test
  public void identityProvider_lifecycle() {
    // Use case: an identity provider is created with a chosen Id, read, replaced, patched, found by both kinds of
    // search and by type, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("provider");

    expect(external(client.createIdentityProviderWithId(id, request(provider(name).build()))))
        .hasValue(ExternalJWTIdentityProvider::id, id)
        .hasValue(ExternalJWTIdentityProvider::name, name)
        .hasValue(ExternalJWTIdentityProvider::linkingStrategy, IdentityProviderLinkingStrategy.LinkByEmail)
        .hasValue(ExternalJWTIdentityProvider::debug, false)
        .isNotEmpty(ExternalJWTIdentityProvider::verificationKeyIds)
        .hasElement(ExternalJWTIdentityProvider::insertInstant)
        .isEmpty(ExternalJWTIdentityProvider::applicationConfiguration);
    expect(external(client.retrieveIdentityProviderWithId(id)))
        .hasValue(ExternalJWTIdentityProvider::name, name);

    // Replace, then patch a single field
    String renamed = unique("provider");
    expect(external(client.updateIdentityProviderWithId(id, request(provider(renamed).build()))))
        .hasValue(ExternalJWTIdentityProvider::name, renamed);
    expect(external(client.patchIdentityProviderWithId(id, request(ExternalJWTIdentityProvider.builder().debug(true).build()))))
        .hasValue(ExternalJWTIdentityProvider::name, renamed)
        .hasValue(ExternalJWTIdentityProvider::debug, true);

    // Find it by a search in the body, a search in the query string, and among the providers of its type
    var criteria = IdentityProviderSearchCriteria.builder().name(renamed).type(IdentityProviderType.ExternalJWT).build();
    expect(client.searchIdentityProvidersWithId(IdentityProviderSearchRequest.builder().search(criteria).build()))
        .hasValue(IdentityProviderSearchResponse::total, 1L)
        .hasValue(found -> found.identityProviders().getFirst(), client.retrieveIdentityProviderWithId(id).identityProvider());
    expect(client.searchIdentityProvidersByParametersWithId(null, renamed, null, null, "ExternalJWT", 10, "name ASC", 0))
        .hasValue(IdentityProviderSearchResponse::total, 1L);
    expect(client.retrieveIdentityProviderByTypeWithId("ExternalJWT"))
        .isNotEmpty(IdentityProviderResponse::identityProviders);

    assertEquals(client.deleteIdentityProviderWithId(id), 200);
    assertNull(client.retrieveIdentityProviderWithId(id));
  }

  @Test
  public void identityProvider_notEnabled() {
    // Use case: an identity provider that has not been enabled cannot complete a login, cannot start one, and is not
    // found by a lookup on a domain it manages.
    String domain = unique("domain") + ".test";
    var provider = provider(unique("provider")).domains(Set.of(domain)).build();
    UUID id = external(client.createIdentityProvider(request(provider))).id();
    Application application = fixtures.application();

    var login = IdentityProviderLoginRequest.builder()
                                            .identityProviderId(id)
                                            .applicationId(application.id())
                                            .encodedJWT("not-a-token")
                                            .build();
    expectError(() -> client.identityProviderLoginWithId(login, DEFAULT_TENANT_ID))
        .hasStatus(400)
        .hasGeneralError("[InvalidIdentityProviderId]");

    var start = IdentityProviderStartLoginRequest.builder()
                                                 .identityProviderId(id)
                                                 .applicationId(application.id())
                                                 .loginId(ADMIN_EMAIL)
                                                 .build();
    expectError(() -> client.startIdentityProviderLoginWithId(start))
        .hasStatus(401)
        .bodyContains("InvalidIdentityProviderId");

    assertNull(client.retrieveIdentityProviderLookup(domain, DEFAULT_TENANT_ID));
  }

  @Test
  public void link_lifecycle() {
    // Use case: a user is linked to their account at an identity provider, the link is read on its own and among the
    // user's links, and it is removed, after which it can no longer be read.
    String name = unique("provider");
    UUID id = external(client.createIdentityProvider(request(provider(name).build()))).id();
    User user = fixtures.user();
    String remoteUserId = unique("remote");

    var link = IdentityProviderLink.builder().identityProviderId(id).identityProviderUserId(remoteUserId).userId(user.id()).displayName("Remote").build();
    expect(client.createUserLinkWithId(IdentityProviderLinkRequest.builder().identityProviderLink(link).build()).identityProviderLink())
        .hasValue(IdentityProviderLink::identityProviderId, id)
        .hasValue(IdentityProviderLink::identityProviderName, name)
        .hasValue(IdentityProviderLink::identityProviderType, IdentityProviderType.ExternalJWT)
        .hasValue(IdentityProviderLink::identityProviderUserId, remoteUserId)
        .hasValue(IdentityProviderLink::userId, user.id())
        .hasElement(IdentityProviderLink::insertInstant);

    // Read the one link, then every link the user has
    expect(client.retrieveIdentityProviderLink(id, user.id(), remoteUserId).identityProviderLink())
        .hasValue(IdentityProviderLink::displayName, "Remote");
    expect(client.retrieveIdentityProviderLink(null, user.id(), null))
        .hasValue(links -> links.identityProviderLinks().size(), 1);

    client.deleteUserLinkWithId(id, remoteUserId, user.id());
    assertNull(client.retrieveIdentityProviderLink(id, user.id(), remoteUserId));
  }

  @Test
  public void openIDConnect_createEnabled() {
    // Use case: an OpenID Connect provider is created already enabled, read back as its own type, and does not break
    // the listing of all providers.
    var oauth2 = IdentityProviderOauth2Configuration.builder()
                                                    .authorization_endpoint("https://idp.functional.test/authorize")
                                                    .client_id("functional")
                                                    .client_secret("functional-secret")
                                                    .token_endpoint("https://idp.functional.test/token")
                                                    .userinfo_endpoint("https://idp.functional.test/userinfo")
                                                    .build();
    String name = unique("oidc");
    var provider = OpenIdConnectIdentityProvider.builder().name(name).enabled(true).oauth2(oauth2).build();

    var created = (OpenIdConnectIdentityProvider) client.createIdentityProvider(request(provider)).identityProvider();
    expect(created)
        .hasElement(OpenIdConnectIdentityProvider::id)
        .hasValue(OpenIdConnectIdentityProvider::name, name)
        .hasValue(OpenIdConnectIdentityProvider::enabled, true);

    var read = (OpenIdConnectIdentityProvider) client.retrieveIdentityProviderWithId(created.id()).identityProvider();
    expect(read)
        .hasValue(openIDConnect -> openIDConnect.oauth2().client_id(), "functional");
    expect(client.retrieveIdentityProviderByTypeWithId(IdentityProviderType.OpenIDConnect.name()))
        .isNotEmpty(IdentityProviderResponse::identityProviders);
  }

  @Test
  public void pendingLink_missing() {
    // Use case: reading a pending link that does not exist returns nothing instead of failing.
    assertNull(client.retrievePendingLinkWithId(unique("pending"), ADMIN_USER_ID));
  }

  private static ExternalJWTIdentityProvider external(IdentityProviderResponse response) {
    return (ExternalJWTIdentityProvider) response.identityProvider();
  }

  /**
   * An identity provider that verifies tokens with a newly generated key.
   */
  private ExternalJWTIdentityProvider.Builder provider(String name) {
    var key = Key.builder().name(unique("key")).algorithm(KeyAlgorithm.RS256).length(2048).build();
    UUID keyId = client.generateKey(KeyRequest.builder().key(key).build()).key().id();
    return ExternalJWTIdentityProvider.builder()
                                      .name(name)
                                      .defaultKeyId(keyId)
                                      .verificationKeyIds(List.of(keyId))
                                      .linkingStrategy(IdentityProviderLinkingStrategy.LinkByEmail);
  }

  private static IdentityProviderRequest request(IdentityProviderField provider) {
    return IdentityProviderRequest.builder().identityProvider(provider).build();
  }
}
