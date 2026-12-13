/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class TenantTest extends BaseFunctionalTest {
  @Test
  public void passwordValidationRules_read() {
    // Use case: the password rules of a tenant are read with the tenant named in the path and with the tenant named
    // in the tenant header.
    expect(client.retrievePasswordValidationRulesWithTenantIdWithId(DEFAULT_TENANT_ID).passwordValidationRules())
        .hasValue(PasswordValidationRules::minLength, 8)
        .hasElement(PasswordValidationRules::maxLength);
    expect(client.retrievePasswordValidationRulesWithId(DEFAULT_TENANT_ID).passwordValidationRules())
        .hasValue(PasswordValidationRules::minLength, 8);
  }

  @Test
  public void tenant_copyAndDeleteAsync() {
    // Use case: a tenant created without an Id as a copy of another gets an Id from the server and the source's
    // settings, and an asynchronous delete is accepted whether asked for in the URL or in the body.
    UUID source = UUID.randomUUID();
    UUID secondCopy = null;
    UUID copy = null;
    try {
      var rules = PasswordValidationRules.builder().minLength(14).maxLength(200).build();
      client.createTenantWithId(source, request(Tenant.builder().name(unique("tenant")).passwordValidationRules(rules).build()));

      String name = unique("tenant");
      var request = TenantRequest.builder().sourceTenantId(source).tenant(Tenant.builder().name(name).build()).build();
      Tenant created = client.createTenant(request).tenant();
      copy = created.id();
      expect(created)
          .hasElement(Tenant::id)
          .doesNotHaveValue(Tenant::id, source)
          .hasValue(Tenant::name, name)
          .hasValue(tenant -> tenant.passwordValidationRules().minLength(), 14);
      secondCopy = client.createTenant(request(Tenant.builder().name(unique("tenant")).build())).tenant().id();

      assertEquals(client.deleteTenantWithId(copy, true, null), 202);
      assertEquals(client.deleteTenantWithId(secondCopy, null, TenantDeleteRequest.builder().async(true).build()), 202);
    } finally {
      remove(source, copy, secondCopy);
    }
  }

  @Test
  public void tenant_lifecycle() {
    // Use case: a tenant is created with a chosen Id, read, replaced, patched, found by search and by listing, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("tenant");
    try {
      var rules = PasswordValidationRules.builder().minLength(12).maxLength(100).build();
      expect(client.createTenantWithId(id, request(Tenant.builder().name(name).passwordValidationRules(rules).build())).tenant())
          .hasValue(Tenant::id, id)
          .hasValue(Tenant::name, name)
          .hasElement(Tenant::insertInstant)
          .hasElement(Tenant::jwtConfiguration)
          .isEmpty(Tenant::data);
      expect(client.retrieveTenantWithId(id).tenant())
          .hasValue(Tenant::name, name);
      expect(client.retrievePasswordValidationRulesWithTenantIdWithId(id).passwordValidationRules())
          .hasValue(PasswordValidationRules::minLength, 12)
          .hasValue(PasswordValidationRules::maxLength, 100);

      // Replace, then patch a single field
      String renamed = unique("tenant");
      expect(client.updateTenantWithId(id, request(Tenant.builder().name(renamed).build())).tenant())
          .hasValue(Tenant::name, renamed)
          .doesNotHaveValue(Tenant::name, name);
      expect(client.patchTenantWithId(id, request(Tenant.builder().data(Map.of("tier", "gold")).build())).tenant())
          .hasValue(Tenant::name, renamed)
          .isNotEmpty(Tenant::data);

      // Find it by search and in the full listing
      var search = TenantSearchRequest.builder().search(TenantSearchCriteria.builder().name(renamed).build()).build();
      expect(client.searchTenantsWithId(search))
          .hasValue(TenantSearchResponse::total, 1L)
          .hasValue(found -> found.tenants().getFirst().id(), id);
      Set<UUID> listed = client.retrieveTenantsWithId().tenants().stream().map(Tenant::id).collect(Collectors.toSet());
      assertTrue(listed.containsAll(Set.of(id, DEFAULT_TENANT_ID)));

      assertEquals(client.deleteTenantWithId(id, null, null), 200);
      assertNull(client.retrieveTenantWithId(id));
    } finally {
      remove(id);
    }
  }

  @Test
  public void tenant_missing() {
    // Use case: reading a tenant that does not exist returns nothing instead of failing.
    assertNull(client.retrieveTenantWithId(UUID.randomUUID()));
  }

  @Test
  public void tenant_nameRequired() {
    // Use case: creating a tenant with no name is refused as a validation failure that names the missing field.
    expectError(() -> client.createTenant(request(Tenant.builder().build())))
        .hasStatus(400)
        .hasFieldError("tenant.name");
  }

  /**
   * Deletes the tenants and waits until the server has finished removing them. While a second tenant exists, even one
   * that is pending deletion, the server refuses every call that carries no tenant Id, so these tests do not return
   * until theirs are gone.
   */
  private void remove(UUID... tenantIds) {
    for (UUID tenantId : tenantIds) {
      if (tenantId == null) {
        continue;
      }

      try {
        client.deleteTenantWithId(tenantId, null, null);
      } catch (FusionAuthException alreadyBeingDeleted) {
        // An asynchronous delete is still running; wait for it below
      }

      long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
      while (client.retrieveTenantWithId(tenantId) != null && System.nanoTime() < deadline) {
        LockSupport.parkNanos(Duration.ofMillis(250).toNanos());
      }
    }
  }

  private static TenantRequest request(Tenant tenant) {
    return TenantRequest.builder().tenant(tenant).build();
  }
}
