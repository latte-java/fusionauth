/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ThemeTest extends BaseFunctionalTest {
  @Test
  public void theme_copyOfSimple() {
    // Use case: a theme copied from the built-in simple theme without an Id gets one from the server and carries the
    // source's style variables instead of templates.
    expect(client.createTheme(copyOf(ThemeType.simple, unique("theme"))).theme())
        .hasElement(Theme::id)
        .hasValue(Theme::type, ThemeType.simple)
        .hasElement(Theme::variables)
        .hasNoElement(Theme::templates);
  }

  @Test
  public void theme_lifecycle() {
    // Use case: a theme is copied from the default theme with a chosen Id, read, replaced, patched, found by search
    // and in the full listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("theme");

    Theme created = client.createThemeWithId(id, copyOf(ThemeType.advanced, name)).theme();
    expect(created)
        .hasValue(Theme::id, id)
        .hasValue(Theme::name, name)
        .hasValue(Theme::type, ThemeType.advanced)
        .isNotEmpty(Theme::defaultMessages)
        .hasElement(Theme::templates)
        .hasElement(Theme::insertInstant);
    expect(client.retrieveThemeWithId(id).theme())
        .hasValue(Theme::name, name);

    // Replace, which needs the complete messages and templates, then patch a single field
    String renamed = unique("theme");
    var replacement = Theme.builder()
                           .name(renamed)
                           .defaultMessages(created.defaultMessages())
                           .stylesheet("body { margin: 0; }")
                           .templates(created.templates())
                           .build();
    expect(client.updateThemeWithId(id, request(replacement)).theme())
        .hasValue(Theme::name, renamed)
        .hasValue(Theme::stylesheet, "body { margin: 0; }");
    expect(client.patchThemeWithId(id, request(Theme.builder().data(Map.of("tier", "gold")).build())).theme())
        .hasValue(Theme::name, renamed)
        .isNotEmpty(Theme::data);

    // Find it by search and in the full listing
    var search = ThemeSearchRequest.builder().search(ThemeSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchThemesWithId(search))
        .hasValue(ThemeSearchResponse::total, 1L)
        .hasValue(found -> found.themes().getFirst().id(), id);
    assertTrue(client.retrieveThemesWithId().themes().stream().anyMatch(theme -> id.equals(theme.id())));

    assertEquals(client.deleteThemeWithId(id), 200);
    assertNull(client.retrieveThemeWithId(id));
  }

  @Test
  public void theme_messagesRequired() {
    // Use case: creating a theme from scratch with no messages is refused as a validation failure that names them.
    expectError(() -> client.createTheme(request(Theme.builder().name(unique("theme")).build())))
        .hasStatus(400)
        .hasFieldError("theme.defaultMessages");
  }

  /**
   * A request that copies the built-in theme of the given type, which is read and never changed.
   */
  private ThemeRequest copyOf(ThemeType type, String name) {
    UUID sourceId = client.retrieveThemesWithId().themes().stream()
                          .filter(theme -> theme.type() == type && theme.name().startsWith("FusionAuth"))
                          .findFirst().orElseThrow().id();
    return ThemeRequest.builder().sourceThemeId(sourceId).theme(Theme.builder().name(name).build()).build();
  }

  private static ThemeRequest request(Theme theme) {
    return ThemeRequest.builder().theme(theme).build();
  }
}
