/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class EntityTest extends BaseFunctionalTest {
  @Test
  public void entityType_lifecycle() {
    // Use case: an entity type is created with a chosen Id, read, replaced, patched, found by search and by listing,
    // and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("entity-type");

    expect(licensed(() -> client.createEntityTypeWithId(id, request(EntityType.builder().name(name).build()))).entityType())
        .hasValue(EntityType::id, id)
        .hasValue(EntityType::name, name)
        .hasElement(EntityType::insertInstant)
        .isEmpty(EntityType::permissions);
    expect(client.retrieveEntityTypeWithId(id).entityType())
        .hasValue(EntityType::name, name);

    // Replace, then patch a single field
    String renamed = unique("entity-type");
    expect(client.updateEntityTypeWithId(id, request(EntityType.builder().name(renamed).build())).entityType())
        .hasValue(EntityType::name, renamed);
    expect(client.patchEntityTypeWithId(id, request(EntityType.builder().data(Map.of("tier", "gold")).build())).entityType())
        .hasValue(EntityType::name, renamed)
        .isNotEmpty(EntityType::data);

    // Find it by search, both ways, and in the full listing
    var search = EntityTypeSearchRequest.builder().search(EntityTypeSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchEntityTypesWithId(search))
        .hasValue(EntityTypeSearchResponse::total, 1L)
        .hasValue(found -> found.entityTypes().getFirst().id(), id);
    expect(client.searchEntityTypesByParametersWithId(renamed, 10, null, 0))
        .hasValue(EntityTypeSearchResponse::total, 1L)
        .hasValue(found -> found.entityTypes().getFirst().id(), id);
    expect(client.retrieveEntityTypesWithId())
        .isNotEmpty(EntityTypeResponse::entityTypes);

    assertEquals(client.deleteEntityTypeWithId(id), 200);
    assertNull(client.retrieveEntityTypeWithId(id));
  }

  @Test
  public void entityType_unknown() {
    // Use case: reading an entity type that does not exist returns nothing, and listing or searching entity types
    // answers even when none match.
    assertNull(client.retrieveEntityTypeWithId(UUID.randomUUID()));
    expect(client.retrieveEntityTypesWithId())
        .hasElement(EntityTypeResponse::entityTypes);

    String name = unique("entity-type");
    var search = EntityTypeSearchRequest.builder().search(EntityTypeSearchCriteria.builder().name(name).build()).build();
    expect(client.searchEntityTypesWithId(search))
        .hasValue(EntityTypeSearchResponse::total, 0L);
    expect(client.searchEntityTypesByParametersWithId(name, 10, null, 0))
        .hasValue(EntityTypeSearchResponse::total, 0L);
  }

  @Test
  public void entity_lifecycle() {
    // Use case: an entity is created with a chosen Id, read, replaced, patched, found by search, and deleted, after
    // which it can no longer be read.
    EntityType type = entityType();
    UUID id = UUID.randomUUID();
    String name = unique("entity");

    expect(client.createEntityWithId(id, request(entity(type, name)), DEFAULT_TENANT_ID).entity())
        .hasValue(Entity::id, id)
        .hasValue(Entity::name, name)
        .hasValue(Entity::tenantId, DEFAULT_TENANT_ID)
        .hasValue(entity -> entity.type().id(), type.id())
        .isNotEmpty(Entity::clientId)
        .isNotEmpty(Entity::clientSecret);
    expect(client.retrieveEntityWithId(id).entity())
        .hasValue(Entity::name, name);

    // Replace, then patch a single field
    String renamed = unique("entity");
    expect(client.updateEntityWithId(id, request(entity(type, renamed))).entity())
        .hasValue(Entity::name, renamed);
    expect(client.patchEntityWithId(id, request(Entity.builder().data(Map.of("tier", "gold")).build())).entity())
        .hasValue(Entity::name, renamed)
        .isNotEmpty(Entity::data);

    // Find it by Id, both ways, after bringing the search index up to date
    assertEquals(client.refreshEntitySearchIndexWithId(), 200);
    expect(client.searchEntitiesByIdsWithId(List.of(id)))
        .hasValue(found -> found.entities().getFirst().id(), id);
    var search = EntitySearchRequest.builder().search(EntitySearchCriteria.builder().ids(List.of(id)).build()).build();
    expect(client.searchEntitiesWithId(search))
        .hasValue(found -> found.entities().getFirst().name(), renamed);

    assertEquals(client.deleteEntityWithId(id), 200);
    assertNull(client.retrieveEntityWithId(id));
  }

  @Test
  public void entity_search() {
    // Use case: an entity created without an Id gets one from the server and is found by a search on its name.
    EntityType type = entityType();
    String name = unique("entity");
    Entity created = client.createEntity(request(entity(type, name))).entity();
    assertNotNull(created.id());

    assertEquals(client.refreshEntitySearchIndexWithId(), 200);
    var criteria = EntitySearchCriteria.builder().queryString("name:\"" + name + "\"").accurateTotal(true).build();
    expect(client.searchEntitiesWithId(EntitySearchRequest.builder().search(criteria).build()))
        .hasValue(EntitySearchResponse::total, 1L)
        .hasValue(found -> found.entities().getFirst().id(), created.id());
  }

  @Test
  public void entity_unknown() {
    // Use case: reading an entity or a grant that does not exist returns nothing, and searching entities and grants
    // answers even when none match.
    UUID entityId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    assertNull(client.retrieveEntityWithId(entityId));
    assertNull(client.retrieveEntityGrantWithId(entityId, null, userId));
    assertEquals(client.deleteEntityGrantWithId(entityId, null, userId), 404);

    // Entity searches
    assertEquals(client.refreshEntitySearchIndexWithId(), 200);
    expect(client.searchEntitiesByIdsWithId(List.of(entityId)))
        .hasValue(EntitySearchResponse::total, 0L)
        .isEmpty(EntitySearchResponse::entities);
    var entities = EntitySearchRequest.builder().search(EntitySearchCriteria.builder().ids(List.of(entityId)).build()).build();
    expect(client.searchEntitiesWithId(entities))
        .hasValue(EntitySearchResponse::total, 0L);

    // Grant searches
    var grants = EntityGrantSearchRequest.builder().search(EntityGrantSearchCriteria.builder().entityId(entityId).build()).build();
    expect(client.searchEntityGrantsWithId(grants))
        .hasValue(EntityGrantSearchResponse::total, 0L);
    expect(client.searchEntityGrantsByParametersWithId(entityId, null, null, 10, null, 0))
        .hasValue(EntityGrantSearchResponse::total, 0L)
        .isEmpty(EntityGrantSearchResponse::grants);
  }

  @Test
  public void grant_lifecycle() {
    // Use case: a user and another entity are each granted permissions on an entity. The grants are read, changed by
    // granting again, found by search, and revoked, after which they can no longer be read.
    EntityType type = entityType();
    client.createEntityTypePermission(type.id(), request(EntityTypePermission.builder().name("read").build()));
    client.createEntityTypePermission(type.id(), request(EntityTypePermission.builder().name("write").build()));
    UUID entityId = client.createEntity(request(entity(type, unique("entity")))).entity().id();
    UUID recipientId = client.createEntity(request(entity(type, unique("entity")))).entity().id();
    UUID userId = fixtures.user().id();

    // Grant to the user and to the other entity
    assertEquals(client.upsertEntityGrantWithId(entityId, request(EntityGrant.builder().userId(userId).permissions(Set.of("read")).build())), 200);
    assertEquals(client.upsertEntityGrantWithId(entityId, request(EntityGrant.builder().recipientEntityId(recipientId).permissions(Set.of("read")).build())), 200);
    expect(client.retrieveEntityGrantWithId(entityId, null, userId).grant())
        .hasValue(EntityGrant::userId, userId)
        .hasValue(EntityGrant::permissions, Set.of("read"));
    expect(client.retrieveEntityGrantWithId(entityId, recipientId, null).grant())
        .hasValue(EntityGrant::recipientEntityId, recipientId);

    // Granting again replaces the permissions
    assertEquals(client.upsertEntityGrantWithId(entityId, request(EntityGrant.builder().userId(userId).permissions(Set.of("read", "write")).build())), 200);
    expect(client.retrieveEntityGrantWithId(entityId, null, userId).grant())
        .hasValue(EntityGrant::permissions, Set.of("read", "write"));

    // Find the grants by entity and by user
    var search = EntityGrantSearchRequest.builder().search(EntityGrantSearchCriteria.builder().entityId(entityId).build()).build();
    expect(client.searchEntityGrantsWithId(search))
        .hasValue(EntityGrantSearchResponse::total, 2L);
    expect(client.searchEntityGrantsByParametersWithId(null, null, userId, 10, null, 0))
        .hasValue(EntityGrantSearchResponse::total, 1L)
        .hasValue(found -> found.grants().getFirst().entity().id(), entityId);

    assertEquals(client.deleteEntityGrantWithId(entityId, null, userId), 200);
    assertEquals(client.deleteEntityGrantWithId(entityId, recipientId, null), 200);
    assertNull(client.retrieveEntityGrantWithId(entityId, null, userId));
  }

  @Test
  public void permission_lifecycle() {
    // Use case: a permission is added to an entity type with and without a chosen Id, replaced, patched, and deleted
    // by Id and by name, and each change shows on the entity type.
    UUID typeId = entityType().id();
    UUID id = UUID.randomUUID();

    expect(client.createEntityTypePermissionWithId(typeId, id, request(EntityTypePermission.builder().name("read").build())).permission())
        .hasValue(EntityTypePermission::id, id)
        .hasValue(EntityTypePermission::name, "read");
    expect(client.createEntityTypePermission(typeId, request(EntityTypePermission.builder().name("write").build())).permission())
        .hasElement(EntityTypePermission::id);
    assertEquals(permissionNames(typeId), Set.of("read", "write"));

    // Replace, then patch a single field
    var replacement = EntityTypePermission.builder().name("read").description("Can read").build();
    expect(client.updateEntityTypePermissionWithId(typeId, id, request(replacement)).permission())
        .hasValue(EntityTypePermission::description, "Can read");
    expect(client.patchEntityTypePermissionWithId(typeId, id, request(EntityTypePermission.builder().isDefault(true).build())).permission())
        .hasValue(EntityTypePermission::description, "Can read")
        .hasValue(EntityTypePermission::isDefault, true);

    // Delete one by Id and the other by name
    assertEquals(client.deleteEntityTypePermissionWithId(typeId, id), 200);
    assertEquals(permissionNames(typeId), Set.of("write"));
    assertEquals(client.deleteEntityTypePermission(typeId, "write"), 200);
    assertEquals(permissionNames(typeId), Set.of());
  }

  private static Entity entity(EntityType type, String name) {
    return Entity.builder().name(name).type(EntityType.builder().id(type.id()).build()).build();
  }

  /**
   * An entity type with a unique name and no permissions. Entities need a license, so this skips the test without
   * one.
   */
  private EntityType entityType() {
    return licensed(() -> client.createEntityType(request(EntityType.builder().name(unique("entity-type")).build()))).entityType();
  }

  private Set<String> permissionNames(UUID entityTypeId) {
    return client.retrieveEntityTypeWithId(entityTypeId).entityType().permissions().stream().map(EntityTypePermission::name).collect(Collectors.toSet());
  }

  private static EntityRequest request(Entity entity) {
    return EntityRequest.builder().entity(entity).build();
  }

  private static EntityGrantRequest request(EntityGrant grant) {
    return EntityGrantRequest.builder().grant(grant).build();
  }

  private static EntityTypeRequest request(EntityType entityType) {
    return EntityTypeRequest.builder().entityType(entityType).build();
  }

  private static EntityTypeRequest request(EntityTypePermission permission) {
    return EntityTypeRequest.builder().permission(permission).build();
  }
}
