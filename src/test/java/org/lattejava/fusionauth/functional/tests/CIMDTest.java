/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class CIMDTest extends BaseFunctionalTest {
  @Test
  public void domain_lifecycle() {
    // Use case: a CIMD domain is created with and without a chosen Id, read, replaced, patched, found by search and by
    // listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("cimd");

    expect(licensed(() -> client.createCimdDomainWithId(id, request(domain(name)))).domain())
        .hasValue(CimdDomain::id, id)
        .hasValue(CimdDomain::name, name)
        .hasValue(CimdDomain::tenantId, DEFAULT_TENANT_ID)
        .hasElement(CimdDomain::insertInstant);
    expect(client.createCimdDomain(request(domain(unique("cimd")))).domain())
        .hasElement(CimdDomain::id);
    expect(client.retrieveCimdDomainWithId(id).domain())
        .hasValue(CimdDomain::name, name);

    // Replace, then patch a single field
    String renamed = unique("cimd");
    expect(client.updateCimdDomainWithId(id, request(domain(renamed))).domain())
        .hasValue(CimdDomain::name, renamed);
    expect(client.patchCimdDomainWithId(id, request(CimdDomain.builder().data(Map.of("tier", "gold")).build())).domain())
        .hasValue(CimdDomain::name, renamed)
        .isNotEmpty(CimdDomain::data);

    // Find it by search and in the full listing
    var search = CimdDomainSearchRequest.builder().search(CimdDomainSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchCimdDomainsWithId(search))
        .hasValue(CimdDomainSearchResponse::total, 1L)
        .hasValue(found -> found.domains().getFirst().id(), id);
    expect(client.retrieveCimdDomainsWithId())
        .isNotEmpty(CimdDomainResponse::domains);

    assertEquals(client.deleteCimdDomainWithId(id), 200);
    assertNull(client.retrieveCimdDomainWithId(id));
  }

  @Test
  public void domain_listAndSearch() {
    // Use case: CIMD domains are listed and searched, and a domain that does not exist reads as nothing. None of this
    // needs a license.
    expect(client.retrieveCimdDomainsWithId())
        .hasElement(CimdDomainResponse::domains);

    var search = CimdDomainSearchRequest.builder().search(CimdDomainSearchCriteria.builder().name(unique("cimd")).build()).build();
    expect(client.searchCimdDomainsWithId(search))
        .hasValue(CimdDomainSearchResponse::total, 0L)
        .isEmpty(CimdDomainSearchResponse::domains);
    assertNull(client.retrieveCimdDomainWithId(UUID.randomUUID()));
  }

  @Test
  public void registration_deleteMissing() {
    // Use case: deleting a client registration that does not exist reports that nothing was found.
    assertEquals((int) licensed(() -> client.deleteCimdClientRegistrationWithId(UUID.randomUUID())), 404);
  }

  @Test
  public void registration_searchAndMissing() {
    // Use case: client registrations are searched by client Id, and a registration that does not exist reads as
    // nothing. Neither needs a license.
    var criteria = CimdClientRegistrationSearchCriteria.builder().clientId("https://" + unique("client") + ".functional.test/metadata.json").build();
    expect(client.searchCimdClientRegistrationsWithId(CimdClientRegistrationSearchRequest.builder().search(criteria).build()))
        .hasValue(CimdClientRegistrationSearchResponse::total, 0L)
        .isEmpty(CimdClientRegistrationSearchResponse::registrations);
    assertNull(client.retrieveCimdClientRegistrationWithId(UUID.randomUUID()));
  }

  @Test
  public void scope_lifecycle() {
    // Use case: a custom OAuth scope is added to a CIMD domain with and without a chosen Id, read, replaced, patched,
    // and deleted, after which it can no longer be read.
    UUID domainId = licensed(() -> client.createCimdDomain(request(domain(unique("cimd"))))).domain().id();
    UUID id = UUID.randomUUID();

    expect(client.createCimdDomainOAuthScopeWithId(domainId, id, request(CimdDomainOAuthScope.builder().name("read:orders").build())).scope())
        .hasValue(CimdDomainOAuthScope::id, id)
        .hasValue(CimdDomainOAuthScope::domainId, domainId);
    expect(client.createCimdDomainOAuthScope(domainId, request(CimdDomainOAuthScope.builder().name("write:orders").build())).scope())
        .hasElement(CimdDomainOAuthScope::id);
    expect(client.retrieveCimdDomainOAuthScopeWithId(domainId, id).scope())
        .hasValue(CimdDomainOAuthScope::name, "read:orders");

    // Replace, then patch a single field
    var replacement = CimdDomainOAuthScope.builder().name("read:orders").description("Read orders").build();
    expect(client.updateCimdDomainOAuthScopeWithId(domainId, id, request(replacement)).scope())
        .hasValue(CimdDomainOAuthScope::description, "Read orders");
    expect(client.patchCimdDomainOAuthScopeWithId(domainId, id, request(CimdDomainOAuthScope.builder().required(true).build())).scope())
        .hasValue(CimdDomainOAuthScope::description, "Read orders")
        .hasValue(CimdDomainOAuthScope::required, true);

    assertEquals(client.deleteCimdDomainOAuthScopeWithId(domainId, id), 200);
    assertNull(client.retrieveCimdDomainOAuthScopeWithId(domainId, id));
  }

  /**
   * A CIMD domain with the given name that trusts clients hosted on a host name derived from it.
   */
  private static CimdDomain domain(String name) {
    return CimdDomain.builder().name(name).domain(name + ".functional.test").build();
  }

  private static CimdDomainRequest request(CimdDomain domain) {
    return CimdDomainRequest.builder().domain(domain).build();
  }

  private static CimdDomainOAuthScopeRequest request(CimdDomainOAuthScope scope) {
    return CimdDomainOAuthScopeRequest.builder().scope(scope).build();
  }
}
