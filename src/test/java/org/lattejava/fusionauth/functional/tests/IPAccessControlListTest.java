/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class IPAccessControlListTest extends BaseFunctionalTest {
  @Test
  public void ipAccessControlList_defaultEntryRequired() {
    // Use case: creating a list with no entries is refused as a validation failure that names the entries.
    expectError(() -> client.createIPAccessControlList(request(IPAccessControlList.builder().name(unique("ip-acl")).build())))
        .hasStatus(400)
        .hasFieldError("ipAccessControlList.entries");
  }

  @Test
  public void ipAccessControlList_lifecycle() {
    // Use case: an IP access control list is created with a chosen Id, read, replaced, patched, and deleted, after
    // which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("ip-acl");

    expect(client.createIPAccessControlListWithId(id, request(list(name, IPAccessControlEntryAction.Block))).ipAccessControlList())
        .hasValue(IPAccessControlList::id, id)
        .hasValue(IPAccessControlList::name, name)
        .hasValue(IPAccessControlList::entries, entries(IPAccessControlEntryAction.Block))
        .hasElement(IPAccessControlList::insertInstant);
    expect(client.retrieveIPAccessControlListWithId(id).ipAccessControlList())
        .hasValue(IPAccessControlList::name, name);

    // Replace, then patch. The server reads a patch of a list as a whole new list, so the patch carries every field.
    String renamed = unique("ip-acl");
    expect(client.updateIPAccessControlListWithId(id, request(list(renamed, IPAccessControlEntryAction.Allow))).ipAccessControlList())
        .hasValue(IPAccessControlList::name, renamed)
        .hasValue(IPAccessControlList::entries, entries(IPAccessControlEntryAction.Allow));
    var patch = IPAccessControlList.builder().name(renamed).entries(entries(IPAccessControlEntryAction.Block)).data(Map.of("tier", "gold")).build();
    expect(client.patchIPAccessControlListWithId(id, request(patch)).ipAccessControlList())
        .hasValue(IPAccessControlList::entries, entries(IPAccessControlEntryAction.Block))
        .isNotEmpty(IPAccessControlList::data);

    assertEquals(client.deleteIPAccessControlListWithId(id), 200);
    assertNull(client.retrieveIPAccessControlListWithId(id));
  }

  @Test
  public void ipAccessControlList_search() {
    // Use case: a list created without an Id gets one from the server and is found by name, both with a search
    // request and with search parameters.
    String name = unique("ip-acl");
    IPAccessControlList created = client.createIPAccessControlList(request(list(name, IPAccessControlEntryAction.Block))).ipAccessControlList();

    var search = IPAccessControlListSearchRequest.builder().search(IPAccessControlListSearchCriteria.builder().name(name).build()).build();
    expect(client.searchIPAccessControlListsWithId(search))
        .hasValue(IPAccessControlListSearchResponse::total, 1L)
        .hasValue(found -> found.ipAccessControlLists().getFirst().id(), created.id());
    expect(client.searchIPAccessControlListsByParametersWithId(name, 10, null, 0))
        .hasValue(IPAccessControlListSearchResponse::total, 1L)
        .hasValue(found -> found.ipAccessControlLists().getFirst().id(), created.id());
  }

  /**
   * The default entry every list needs, followed by one entry for a private address range with the given action.
   */
  private static List<IPAccessControlEntry> entries(IPAccessControlEntryAction rangeAction) {
    return List.of(
        IPAccessControlEntry.builder().action(IPAccessControlEntryAction.Allow).startIPAddress("*").build(),
        IPAccessControlEntry.builder().action(rangeAction).startIPAddress("10.0.0.1").endIPAddress("10.0.0.9").build());
  }

  private static IPAccessControlList list(String name, IPAccessControlEntryAction rangeAction) {
    return IPAccessControlList.builder().name(name).entries(entries(rangeAction)).build();
  }

  private static IPAccessControlListRequest request(IPAccessControlList list) {
    return IPAccessControlListRequest.builder().ipAccessControlList(list).build();
  }
}
