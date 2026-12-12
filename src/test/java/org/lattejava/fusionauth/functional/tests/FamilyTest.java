/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class FamilyTest extends BaseFunctionalTest {
  @Test
  public void family_generatedId() {
    // Use case: a family created without an Id gets one from the server and has the adult who created it as its owner.
    User parent = user(40, null);

    expect(client.createFamily(request(parent, FamilyRole.Adult, true)).family())
        .hasElement(Family::id)
        .hasValue(family -> family.members().getFirst().userId(), parent.id())
        .hasValue(family -> family.members().getFirst().owner(), true);
  }

  @Test
  public void family_lifecycle() {
    // Use case: an adult creates a family with a chosen Id, a child is added to it, the family is read by its Id and
    // by member, and the child is removed again.
    User parent = user(40, null);
    User child = user(8, null);
    UUID id = UUID.randomUUID();

    expect(client.createFamilyWithId(id, request(parent, FamilyRole.Adult, true)).family())
        .hasValue(Family::id, id)
        .hasValue(family -> family.members().getFirst().role(), FamilyRole.Adult)
        .hasElement(family -> family.members().getFirst().insertInstant());

    // Add the child
    expect(client.updateUserFamilyWithId(id, request(child, FamilyRole.Child, false)).family())
        .hasValue(Family::id, id);
    assertEquals(memberUserIds(id), Set.of(parent.id(), child.id()));
    expect(client.retrieveFamiliesWithId(child.id()))
        .hasValue(response -> response.families().getFirst().id(), id);

    // Remove the child
    assertEquals(client.removeUserFromFamilyWithId(id, child.id()), 200);
    assertEquals(memberUserIds(id), Set.of(parent.id()));
    expect(client.retrieveFamiliesWithId(child.id()))
        .isEmpty(FamilyResponse::families);
  }

  @Test
  public void family_ownerTooYoung() {
    // Use case: a child cannot create a family, and the refusal names the user as the invalid field.
    User child = user(8, null);

    expectError(() -> client.createFamily(request(child, FamilyRole.Adult, true)))
        .hasStatus(400)
        .hasFieldError("familyMember.userId");
  }

  @Test
  public void pendingChildren_byParentEmail() {
    // Use case: with families enabled on the tenant, a child who names a parent's email address is pending for that
    // parent, and the parent can be sent the request to set up a family.
    boolean enabled = Boolean.TRUE.equals(client.retrieveTenantWithId(DEFAULT_TENANT_ID).tenant().familyConfiguration().enabled());
    families(true);
    try {
      String parentEmail = unique("parent") + "@functional.test";
      User child = user(8, parentEmail);

      expect(client.retrievePendingChildrenWithId(parentEmail))
          .hasValue(pending -> pending.users().getFirst().id(), child.id());
      assertEquals(client.sendFamilyRequestEmailWithId(FamilyEmailRequest.builder().parentEmail(parentEmail).build()), 200);
    } finally {
      families(enabled);
    }
  }

  private void families(boolean enabled) {
    var tenant = Tenant.builder().familyConfiguration(FamilyConfiguration.builder().enabled(enabled).build()).build();
    client.patchTenantWithId(DEFAULT_TENANT_ID, TenantRequest.builder().tenant(tenant).build());
  }

  private Set<UUID> memberUserIds(UUID familyId) {
    return client.retrieveFamilyMembersByFamilyIdWithId(familyId).family().members().stream().map(FamilyMember::userId).collect(Collectors.toSet());
  }

  private User user(int age, String parentEmail) {
    UUID id = UUID.randomUUID();
    var user = User.builder()
                   .email("user-" + id + "@functional.test")
                   .password(PASSWORD)
                   .birthDate(LocalDate.now().minusYears(age))
                   .parentEmail(parentEmail)
                   .build();
    return client.createUserWithId(id, UserRequest.builder().user(user).skipVerification(true).build()).user();
  }

  private static FamilyRequest request(User user, FamilyRole role, boolean owner) {
    return FamilyRequest.builder().familyMember(FamilyMember.builder().userId(user.id()).role(role).owner(owner).build()).build();
  }
}
