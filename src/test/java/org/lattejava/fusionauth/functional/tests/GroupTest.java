/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class GroupTest extends BaseFunctionalTest {
  @Test
  public void group_generatedIdAndRoles() {
    // Use case: a group created without an Id gets one from the server and carries the application roles it was
    // created with.
    Application application = fixtures.application();
    ApplicationRole role = fixtures.role(application, "member");

    var request = GroupRequest.builder()
                              .group(Group.builder().name(unique("group")).build())
                              .roleIds(List.of(role.id()))
                              .build();

    expect(client.createGroup(request).group())
        .hasElement(Group::id)
        .hasValue(group -> group.roles().get(application.id().toString()), List.of(role));
  }

  @Test
  public void group_lifecycle() {
    // Use case: a group is created with a chosen Id, read, replaced, patched, found by search and by listing, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("group");

    expect(client.createGroupWithId(id, request(Group.builder().name(name).build())).group())
        .hasValue(Group::id, id)
        .hasValue(Group::name, name)
        .hasValue(Group::tenantId, DEFAULT_TENANT_ID)
        .hasElement(Group::insertInstant)
        .isEmpty(Group::data)
        .isEmpty(Group::roles);
    expect(client.retrieveGroupWithId(id).group())
        .hasValue(Group::name, name);

    // Replace, then patch a single field
    String renamed = unique("group");
    expect(client.updateGroupWithId(id, request(Group.builder().name(renamed).build())).group())
        .hasValue(Group::name, renamed)
        .doesNotHaveValue(Group::name, name);
    expect(client.patchGroupWithId(id, request(Group.builder().data(Map.of("tier", "gold")).build())).group())
        .hasValue(Group::name, renamed)
        .isNotEmpty(Group::data);

    // Find it by search and in the full listing
    var search = GroupSearchRequest.builder().search(GroupSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchGroupsWithId(search))
        .hasValue(GroupSearchResponse::total, 1L)
        .hasValue(found -> found.groups().getFirst().id(), id);
    expect(client.retrieveGroupsWithId())
        .isNotEmpty(GroupResponse::groups);

    assertEquals(client.deleteGroupWithId(id), 200);
    assertNull(client.retrieveGroupWithId(id));
  }

  @Test
  public void group_missing() {
    // Use case: reading a group that does not exist returns nothing instead of failing.
    assertNull(client.retrieveGroupWithId(UUID.randomUUID()));
  }

  @Test
  public void group_nameRequired() {
    // Use case: creating a group with no name is refused as a validation failure that names the missing field.
    expectError(() -> client.createGroup(request(Group.builder().build())))
        .hasStatus(400)
        .hasFieldError("group.name");
  }

  @Test
  public void members_addReplaceRemove() {
    // Use case: users are added to a group, the membership is replaced as a set, and members are removed by member Id,
    // by group and user, and in bulk.
    Group group = fixtures.group();
    User first = fixtures.user();
    User second = fixtures.user();
    User third = fixtures.user();

    // Add two members
    client.createGroupMembersWithId(members(group, first, second));
    assertEquals(memberUserIds(group), Set.of(first.id(), second.id()));

    // Replace the membership with one different user, then remove that member by its Id
    GroupMember replacement = client.updateGroupMembersWithId(members(group, third)).members().get(group.id().toString()).getFirst();
    assertEquals(memberUserIds(group), Set.of(third.id()));

    assertEquals(client.deleteGroupMemberWithId(replacement.id()), 200);
    assertEquals(memberUserIds(group), Set.of());

    // Remove one member by group and user, and the other in bulk
    client.createGroupMembersWithId(members(group, first, second));
    assertEquals(client.deleteGroupMembersWithId(group.id(), first.id(), null), 200);
    assertEquals(memberUserIds(group), Set.of(second.id()));

    var bulk = MemberDeleteRequest.builder().members(Map.of(group.id().toString(), List.of(second.id()))).build();
    assertEquals(client.deleteGroupMembersWithId(null, null, bulk), 200);
    assertEquals(memberUserIds(group), Set.of());
  }

  private Set<UUID> memberUserIds(Group group) {
    var search = GroupMemberSearchRequest.builder().search(GroupMemberSearchCriteria.builder().groupId(group.id()).build()).build();
    return client.searchGroupMembersWithId(search).members().stream().map(GroupMember::userId).collect(Collectors.toSet());
  }

  private static MemberRequest members(Group group, User... users) {
    List<GroupMember> members = Arrays.stream(users).map(user -> GroupMember.builder().userId(user.id()).build()).toList();
    return MemberRequest.builder().members(Map.of(group.id().toString(), members)).build();
  }

  private static GroupRequest request(Group group) {
    return GroupRequest.builder().group(group).build();
  }
}
