/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ApplicationTest extends BaseFunctionalTest {
  @Test
  public void application_lifecycle() {
    // Use case: an application is created with a chosen Id, read, replaced, patched, deactivated, reactivated, and
    // hard deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("application");

    expect(client.createApplicationWithId(id, request(Application.builder().name(name).build())).application())
        .hasValue(Application::id, id)
        .hasValue(Application::name, name)
        .hasValue(Application::tenantId, DEFAULT_TENANT_ID)
        .hasValue(Application::active, true)
        .isEmpty(Application::roles);
    expect(client.retrieveApplicationWithId(id).application())
        .hasValue(Application::name, name);

    // Replace, then patch a single field
    String renamed = unique("application");
    expect(client.updateApplicationWithId(id, null, request(Application.builder().name(renamed).build())).application())
        .hasValue(Application::name, renamed);
    expect(client.patchApplicationWithId(id, request(Application.builder().data(Map.of("tier", "gold")).build())).application())
        .hasValue(Application::name, renamed)
        .isNotEmpty(Application::data);

    // A plain delete deactivates, and the application can then be reactivated
    assertEquals(client.deleteApplicationWithId(id, null), 200);
    expect(client.retrieveApplicationWithId(id).application())
        .hasValue(Application::active, false);
    expect(client.retrieveApplication(true))
        .isNotEmpty(ApplicationResponse::applications);
    expect(client.updateApplicationWithId(id, true, null).application())
        .hasValue(Application::active, true);

    assertEquals(client.deleteApplicationWithId(id, true), 200);
    assertNull(client.retrieveApplicationWithId(id));
  }

  @Test
  public void application_search() {
    // Use case: an application created without an Id gets one from the server and is found by a search on its name.
    String name = unique("application");
    Application created = client.createApplication(request(Application.builder().name(name).build())).application();

    var search = ApplicationSearchRequest.builder().search(ApplicationSearchCriteria.builder().name(name).build()).build();
    expect(client.searchApplicationsWithId(search))
        .hasValue(ApplicationSearchResponse::total, 1L)
        .hasValue(found -> found.applications().getFirst().id(), created.id());
  }

  @Test
  public void oauthConfiguration_read() {
    // Use case: an application's OAuth configuration is read on its own and includes the client secret and the grants
    // the application was created with.
    Application application = fixtures.application();

    expect(client.retrieveOauthConfigurationWithId(application.id()).oauthConfiguration())
        .hasValue(OAuth2Configuration::clientId, application.id().toString())
        .hasValue(OAuth2Configuration::clientSecret, Fixtures.clientSecret(application.id()))
        .hasValue(OAuth2Configuration::enabledGrants, Set.of(GrantType.password, GrantType.refresh_token));
  }

  @Test
  public void role_lifecycle() {
    // Use case: a role is added to an application with and without a chosen Id, replaced, patched, and deleted, and
    // each change shows on the application.
    UUID applicationId = fixtures.application().id();
    UUID id = UUID.randomUUID();

    expect(client.createApplicationRoleWithId(applicationId, id, request(ApplicationRole.builder().name("editor").build())).role())
        .hasValue(ApplicationRole::id, id);
    expect(client.createApplicationRole(applicationId, request(ApplicationRole.builder().name("viewer").build())).role())
        .hasElement(ApplicationRole::id);
    assertEquals(roleNames(applicationId), Set.of("editor", "viewer"));

    // Replace, then patch a single field
    var replacement = ApplicationRole.builder().name("editor").description("Can edit").build();
    expect(client.updateApplicationRoleWithId(applicationId, id, request(replacement)).role())
        .hasValue(ApplicationRole::description, "Can edit");
    expect(client.patchApplicationRoleWithId(applicationId, id, request(ApplicationRole.builder().isDefault(true).build())).role())
        .hasValue(ApplicationRole::description, "Can edit")
        .hasValue(ApplicationRole::isDefault, true);

    assertEquals(client.deleteApplicationRoleWithId(applicationId, id), 200);
    assertEquals(roleNames(applicationId), Set.of("viewer"));
  }

  @Test
  public void scope_lifecycle() {
    // Use case: a custom OAuth scope is added to an application with and without a chosen Id, read, replaced, patched,
    // and deleted, after which it can no longer be read.
    UUID applicationId = fixtures.application().id();
    UUID id = UUID.randomUUID();

    var scope = request(ApplicationOAuthScope.builder().name("read:orders").build());
    expect(licensed(() -> client.createOAuthScopeWithId(applicationId, id, scope)).scope())
        .hasValue(ApplicationOAuthScope::id, id)
        .hasValue(ApplicationOAuthScope::applicationId, applicationId);
    expect(client.createOAuthScope(applicationId, request(ApplicationOAuthScope.builder().name("write:orders").build())).scope())
        .hasElement(ApplicationOAuthScope::id);
    expect(client.retrieveOAuthScopeWithId(applicationId, id).scope())
        .hasValue(ApplicationOAuthScope::name, "read:orders");

    // Replace, then patch a single field
    var replacement = ApplicationOAuthScope.builder().name("read:orders").description("Read orders").build();
    expect(client.updateOAuthScopeWithId(applicationId, id, request(replacement)).scope())
        .hasValue(ApplicationOAuthScope::description, "Read orders");
    expect(client.patchOAuthScopeWithId(applicationId, id, request(ApplicationOAuthScope.builder().required(true).build())).scope())
        .hasValue(ApplicationOAuthScope::description, "Read orders")
        .hasValue(ApplicationOAuthScope::required, true);

    assertEquals(client.deleteOAuthScopeWithId(applicationId, id), 200);
    assertNull(client.retrieveOAuthScopeWithId(applicationId, id));
  }

  private Set<String> roleNames(UUID applicationId) {
    return client.retrieveApplicationWithId(applicationId).application().roles().stream().map(ApplicationRole::name).collect(Collectors.toSet());
  }

  private static ApplicationRequest request(Application application) {
    return ApplicationRequest.builder().application(application).build();
  }

  private static ApplicationOAuthScopeRequest request(ApplicationOAuthScope scope) {
    return ApplicationOAuthScopeRequest.builder().scope(scope).build();
  }

  private static ApplicationRequest request(ApplicationRole role) {
    return ApplicationRequest.builder().role(role).build();
  }
}
