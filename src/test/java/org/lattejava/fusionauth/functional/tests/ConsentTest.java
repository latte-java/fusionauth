/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ConsentTest extends BaseFunctionalTest {
  @Test
  public void consent_lifecycle() {
    // Use case: a consent is created with a chosen Id and a minimum age for one country, read, replaced, patched,
    // found in the full listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("consent");

    expect(client.createConsentWithId(id, request(consent(name).countryMinimumAgeForSelfConsent(Map.of("de", 16)).build())).consent())
        .hasValue(Consent::id, id)
        .hasValue(Consent::name, name)
        .hasValue(Consent::defaultMinimumAgeForSelfConsent, 13)
        .hasValue(Consent::countryMinimumAgeForSelfConsent, Map.of("de", 16))
        .hasElement(Consent::insertInstant)
        .isEmpty(Consent::values);
    expect(client.retrieveConsentWithId(id).consent())
        .hasValue(Consent::name, name);

    // Replace, then patch a single field
    String renamed = unique("consent");
    expect(client.updateConsentWithId(id, request(consent(renamed).values(List.of("email", "sms")).build())).consent())
        .hasValue(Consent::name, renamed)
        .hasValue(Consent::values, List.of("email", "sms"));
    expect(client.patchConsentWithId(id, request(Consent.builder().multipleValuesAllowed(true).build())).consent())
        .hasValue(Consent::name, renamed)
        .hasValue(Consent::multipleValuesAllowed, true);

    expect(client.retrieveConsentsWithId())
        .isNotEmpty(ConsentResponse::consents);

    assertEquals(client.deleteConsentWithId(id), 200);
    assertNull(client.retrieveConsentWithId(id));
  }

  @Test
  public void consent_nameRequired() {
    // Use case: creating a consent with no name is refused as a validation failure that names the missing field.
    expectError(() -> client.createConsent(request(Consent.builder().defaultMinimumAgeForSelfConsent(13).build())))
        .hasStatus(400)
        .hasFieldError("consent.name");
  }

  @Test
  public void consent_search() {
    // Use case: a consent created without an Id gets one from the server and is found by a search on its name, sent
    // both as a request body and as query parameters.
    String name = unique("consent");
    Consent created = client.createConsent(request(consent(name).build())).consent();

    var search = ConsentSearchRequest.builder().search(ConsentSearchCriteria.builder().name(name).build()).build();
    expect(client.searchConsentsWithId(search))
        .hasValue(ConsentSearchResponse::total, 1L)
        .hasValue(found -> found.consents().getFirst().id(), created.id());
    expect(client.searchConsentsByParametersWithId(name, 10, null, 0))
        .hasValue(ConsentSearchResponse::total, 1L)
        .hasValue(found -> found.consents().getFirst().id(), created.id());
  }

  @Test
  public void userConsent_lifecycle() {
    // Use case: a user grants a consent with and without a chosen Id, the grant is read by its Id and by user,
    // replaced, patched, and revoked, after which it still exists but is no longer active.
    User user = adult();
    Consent consent = client.createConsent(request(consent(unique("consent")).values(List.of("email", "sms")).multipleValuesAllowed(true).build())).consent();
    Consent other = client.createConsent(request(consent(unique("consent")).build())).consent();
    UUID id = UUID.randomUUID();

    // Grant both consents
    expect(client.createUserConsentWithId(id, request(grant(user, consent).values(List.of("email")).build())).userConsent())
        .hasValue(UserConsent::id, id)
        .hasValue(UserConsent::userId, user.id())
        .hasValue(UserConsent::giverUserId, user.id())
        .hasValue(UserConsent::consentId, consent.id())
        .hasValue(UserConsent::status, ConsentStatus.Active)
        .hasValue(UserConsent::values, List.of("email"));
    expect(client.createUserConsent(request(grant(user, other).build())).userConsent())
        .hasElement(UserConsent::id)
        .hasValue(UserConsent::consentId, other.id());

    // Read one by its Id and both by user
    expect(client.retrieveUserConsentWithId(id).userConsent())
        .hasValue(grant -> grant.consent().name(), consent.name());
    assertEquals(client.retrieveUserConsentsWithId(user.id()).userConsents().size(), 2);

    // Replace the values, then patch them, which adds to the values instead of replacing them
    expect(client.updateUserConsentWithId(id, request(UserConsent.builder().status(ConsentStatus.Active).values(List.of("sms")).build())).userConsent())
        .hasValue(UserConsent::values, List.of("sms"));
    expect(client.patchUserConsentWithId(id, request(UserConsent.builder().values(List.of("email")).build())).userConsent())
        .hasValue(UserConsent::status, ConsentStatus.Active)
        .hasValue(grant -> Set.copyOf(grant.values()), Set.of("email", "sms"));

    assertEquals(client.revokeUserConsentWithId(id), 200);
    expect(client.retrieveUserConsentWithId(id).userConsent())
        .hasValue(UserConsent::status, ConsentStatus.Revoked);
  }

  @Test
  public void userConsent_missing() {
    // Use case: reading a user consent that does not exist returns nothing instead of failing.
    assertNull(client.retrieveUserConsentWithId(UUID.randomUUID()));
  }

  private User adult() {
    UUID id = UUID.randomUUID();
    var user = User.builder().email("user-" + id + "@functional.test").password(PASSWORD).birthDate(LocalDate.now().minusYears(30)).build();
    return client.createUserWithId(id, UserRequest.builder().user(user).skipVerification(true).build()).user();
  }

  private static Consent.Builder consent(String name) {
    return Consent.builder().name(name).defaultMinimumAgeForSelfConsent(13);
  }

  private static UserConsent.Builder grant(User user, Consent consent) {
    return UserConsent.builder().userId(user.id()).giverUserId(user.id()).consentId(consent.id());
  }

  private static ConsentRequest request(Consent consent) {
    return ConsentRequest.builder().consent(consent).build();
  }

  private static UserConsentRequest request(UserConsent userConsent) {
    return UserConsentRequest.builder().userConsent(userConsent).build();
  }
}
