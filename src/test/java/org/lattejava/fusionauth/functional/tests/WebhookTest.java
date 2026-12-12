/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class WebhookTest extends BaseFunctionalTest {
  @Test
  public void webhook_generatedIdAndSearch() {
    // Use case: a webhook created without an Id gets one from the server and is found by its URL, by a search in the
    // body and by a search in the query string.
    String url = url();
    Webhook created = client.createWebhook(request(webhook(url).description("Order events").build())).webhook();
    expect(created)
        .hasElement(Webhook::id)
        .hasValue(Webhook::url, url);

    var search = WebhookSearchRequest.builder().search(WebhookSearchCriteria.builder().url(url).build()).build();
    expect(client.searchWebhooksWithId(search))
        .hasValue(WebhookSearchResponse::total, 1L)
        .hasValue(found -> found.webhooks().getFirst().id(), created.id());
    expect(client.searchWebhooksByParametersWithId(null, null, url, 10, null, 0))
        .hasValue(WebhookSearchResponse::total, 1L)
        .hasValue(found -> found.webhooks().getFirst().description(), "Order events");
  }

  @Test
  public void webhook_lifecycle() {
    // Use case: a webhook is created with a chosen Id, read, replaced, patched, found in the full listing, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String url = url();

    expect(client.createWebhookWithId(id, request(webhook(url).tenantIds(List.of(DEFAULT_TENANT_ID)).build())).webhook())
        .hasValue(Webhook::id, id)
        .hasValue(Webhook::url, url)
        .hasValue(Webhook::global, false)
        .hasValue(Webhook::tenantIds, List.of(DEFAULT_TENANT_ID))
        .hasElement(Webhook::insertInstant)
        .isEmpty(Webhook::eventsEnabled);
    expect(client.retrieveWebhookWithId(id).webhook())
        .hasValue(Webhook::url, url);

    // Replace, then patch a single field
    String moved = url();
    expect(client.updateWebhookWithId(id, request(webhook(moved).eventsEnabled(Map.of("user.create", true)).build())).webhook())
        .hasValue(Webhook::url, moved)
        .hasValue(Webhook::eventsEnabled, Map.of("user.create", true))
        .isEmpty(Webhook::tenantIds);
    expect(client.patchWebhookWithId(id, request(Webhook.builder().description("Patched").build())).webhook())
        .hasValue(Webhook::url, moved)
        .hasValue(Webhook::description, "Patched");

    // Find it in the full listing
    Set<UUID> listed = client.retrieveWebhook().webhooks().stream().map(Webhook::id).collect(Collectors.toSet());
    assertTrue(listed.contains(id));

    assertEquals(client.deleteWebhookWithId(id), 200);
    assertNull(client.retrieveWebhookWithId(id));
  }

  @Test
  public void webhook_missing() {
    // Use case: reading a webhook that does not exist returns nothing instead of failing.
    assertNull(client.retrieveWebhookWithId(UUID.randomUUID()));
  }

  @Test
  public void webhook_timeoutsRequired() {
    // Use case: creating a webhook without its timeouts is refused as a validation failure that names both of them.
    expectError(() -> client.createWebhook(request(Webhook.builder().url(url()).build())))
        .hasStatus(400)
        .hasFieldError("webhook.connectTimeout")
        .hasFieldError("webhook.readTimeout");
  }

  @Test
  public void webhook_headers() {
    // Use case: the HTTP headers a webhook sends with each event are stored and read back.
    var headers = Map.of("X-Source", "functional");

    Webhook created = client.createWebhook(request(webhook(url()).headers(headers).build())).webhook();

    expect(client.retrieveWebhookWithId(created.id()).webhook())
        .hasValue(Webhook::headers, headers);
  }

  private static WebhookRequest request(Webhook webhook) {
    return WebhookRequest.builder().webhook(webhook).build();
  }

  /**
   * A URL nothing listens on. The webhooks in these tests subscribe to no event, or are gone before one fires.
   */
  private static String url() {
    return "http://localhost:9999/" + unique("webhook");
  }

  private static Webhook.Builder webhook(String url) {
    return Webhook.builder().url(url).connectTimeout(1000).readTimeout(2000);
  }
}
