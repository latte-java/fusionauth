/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class TenantManagerTest extends BaseFunctionalTest {
  private static final String TYPE = IdentityProviderType.OpenIDConnect.name();

  @Test
  public void configuration_readReplacePatch() {
    // Use case: the tenant manager configuration is read, replaced, and patched, and each change shows on the next
    // read.
    TenantManagerConfiguration original = licensed(() -> client.retrieveTenantManagerConfigurationWithId()).tenantManagerConfiguration();
    try {
      String brand = unique("brand");
      expect(client.updateTenantManagerConfigurationWithId(request(TenantManagerConfiguration.builder().brandName(brand).build())).tenantManagerConfiguration())
          .hasValue(TenantManagerConfiguration::brandName, brand)
          .hasElement(TenantManagerConfiguration::lastUpdateInstant);

      String rebranded = unique("brand");
      expect(client.patchTenantManagerConfigurationWithId(request(TenantManagerConfiguration.builder().brandName(rebranded).build())).tenantManagerConfiguration())
          .hasValue(TenantManagerConfiguration::brandName, rebranded);
      expect(client.retrieveTenantManagerConfigurationWithId().tenantManagerConfiguration())
          .hasValue(TenantManagerConfiguration::brandName, rebranded);
    } finally {
      client.updateTenantManagerConfigurationWithId(request(original));
    }
  }

  @Test
  public void identityProviderType_lifecycle() {
    // Use case: the tenant manager's settings for one type of identity provider are created, replaced, patched, and
    // deleted, and each change shows on the tenant manager configuration.
    try {
      var created = TenantManagerIdentityProviderTypeConfiguration.builder().enabled(true).linkingStrategy(IdentityProviderLinkingStrategy.LinkByEmail).build();
      expect(licensed(() -> client.createTenantManagerIdentityProviderTypeConfigurationWithId(TYPE, request(created))).typeConfiguration())
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::type, IdentityProviderType.OpenIDConnect)
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::enabled, true)
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::linkingStrategy, IdentityProviderLinkingStrategy.LinkByEmail)
          .hasElement(TenantManagerIdentityProviderTypeConfiguration::insertInstant);
      assertTrue(configuredTypes().contains(TYPE));

      // Replace, then patch a single field
      var replacement = TenantManagerIdentityProviderTypeConfiguration.builder().enabled(false).linkingStrategy(IdentityProviderLinkingStrategy.LinkByUsername).build();
      expect(client.updateTenantManagerIdentityProviderTypeConfigurationWithId(TYPE, request(replacement)).typeConfiguration())
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::enabled, false)
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::linkingStrategy, IdentityProviderLinkingStrategy.LinkByUsername);
      var patch = TenantManagerIdentityProviderTypeConfiguration.builder().enabled(true).build();
      expect(client.patchTenantManagerIdentityProviderTypeConfigurationWithId(TYPE, request(patch)).typeConfiguration())
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::enabled, true)
          .hasValue(TenantManagerIdentityProviderTypeConfiguration::linkingStrategy, IdentityProviderLinkingStrategy.LinkByUsername);

      assertEquals(client.deleteTenantManagerIdentityProviderTypeConfigurationWithId(TYPE), 200);
      assertFalse(configuredTypes().contains(TYPE));
    } finally {
      client.deleteTenantManagerIdentityProviderTypeConfigurationWithId(TYPE);
    }
  }

  @Test
  public void identityProviderType_unsupported() {
    // Use case: settings for a type of identity provider the tenant manager does not support are refused as a
    // validation failure on the type.
    var configuration = TenantManagerIdentityProviderTypeConfiguration.builder().enabled(true).linkingStrategy(IdentityProviderLinkingStrategy.LinkByEmail).build();
    expectError(() -> licensed(() -> client.createTenantManagerIdentityProviderTypeConfigurationWithId(IdentityProviderType.Google.name(), request(configuration))))
        .hasStatus(400)
        .hasFieldError("type");
  }

  private Set<String> configuredTypes() {
    return client.retrieveTenantManagerConfigurationWithId().tenantManagerConfiguration().identityProviderTypeConfigurations().keySet();
  }

  private static TenantManagerConfigurationRequest request(TenantManagerConfiguration configuration) {
    return TenantManagerConfigurationRequest.builder().tenantManagerConfiguration(configuration).build();
  }

  private static TenantManagerIdentityProviderTypeConfigurationRequest request(TenantManagerIdentityProviderTypeConfiguration configuration) {
    return TenantManagerIdentityProviderTypeConfigurationRequest.builder().typeConfiguration(configuration).build();
  }
}
