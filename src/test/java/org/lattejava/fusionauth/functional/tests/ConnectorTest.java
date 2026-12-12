/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ConnectorTest extends BaseFunctionalTest {
  @Test
  public void connector_fusionAuthType() {
    // Use case: a connector of the built-in kind, which has no settings of its own, is created, patched, and read
    // back as that kind.
    String name = unique("connector");
    BaseConnectorConfiguration created = client.createConnector(request(FusionAuthConnectorConfiguration.builder().name(name).build())).connector();

    assertTrue(created instanceof FusionAuthConnectorConfiguration);
    expect(client.patchConnectorWithId(created.id(), request(FusionAuthConnectorConfiguration.builder().debug(true).build())).connector())
        .hasValue(BaseConnectorConfiguration::name, name)
        .hasValue(BaseConnectorConfiguration::debug, true);
    assertTrue(client.retrieveConnectorWithId(created.id()).connector() instanceof FusionAuthConnectorConfiguration);
  }

  @Test
  public void connector_generatedId() {
    // Use case: a generic connector created without an Id gets one from the server and shows up in the listing of all
    // connectors.
    String name = unique("connector");
    BaseConnectorConfiguration created = client.createConnector(request(generic(name).build())).connector();

    expect(created)
        .hasElement(BaseConnectorConfiguration::id)
        .hasValue(BaseConnectorConfiguration::name, name);
    assertTrue(client.retrieveConnectorsWithId().connectors().stream().anyMatch(connector -> created.id().equals(connector.id())));
  }

  @Test
  public void connector_genericLifecycle() {
    // Use case: a generic connector is created with a chosen Id and its endpoint settings, read, replaced, patched,
    // found in the full listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("connector");
    var headers = Map.of("X-Functional", "yes");

    // Create with the settings only a generic connector has
    var request = request(generic(name).headers(headers).httpAuthenticationUsername("functional").httpAuthenticationPassword("secret").build());
    GenericConnectorConfiguration created = generic(client.createConnectorWithId(id, request).connector());
    expect(created)
        .hasValue(GenericConnectorConfiguration::id, id)
        .hasValue(GenericConnectorConfiguration::name, name)
        .hasValue(GenericConnectorConfiguration::authenticationURL, "http://localhost:9/authenticate")
        .hasValue(GenericConnectorConfiguration::headers, headers)
        .hasValue(GenericConnectorConfiguration::connectTimeout, 1000)
        .hasValue(GenericConnectorConfiguration::readTimeout, 2000)
        .hasValue(GenericConnectorConfiguration::httpAuthenticationUsername, "functional")
        .hasValue(GenericConnectorConfiguration::httpAuthenticationPassword, "secret")
        .hasValue(GenericConnectorConfiguration::debug, false)
        .hasElement(GenericConnectorConfiguration::insertInstant);
    expect(generic(client.retrieveConnectorWithId(id).connector()))
        .equalTo(created);

    // Replace, then patch a single field
    String renamed = unique("connector");
    expect(generic(client.updateConnectorWithId(id, request(generic(renamed).authenticationURL("http://localhost:9/replaced").build())).connector()))
        .hasValue(GenericConnectorConfiguration::name, renamed)
        .hasValue(GenericConnectorConfiguration::authenticationURL, "http://localhost:9/replaced")
        .isEmpty(GenericConnectorConfiguration::headers);
    expect(generic(client.patchConnectorWithId(id, request(GenericConnectorConfiguration.builder().debug(true).build())).connector()))
        .hasValue(GenericConnectorConfiguration::name, renamed)
        .hasValue(GenericConnectorConfiguration::authenticationURL, "http://localhost:9/replaced")
        .hasValue(GenericConnectorConfiguration::debug, true);

    // Find it in the full listing, read as the same kind
    assertTrue(client.retrieveConnectorsWithId().connectors().stream().anyMatch(connector -> id.equals(connector.id()) && connector instanceof GenericConnectorConfiguration));

    assertEquals(client.deleteConnectorWithId(id), 200);
    assertNull(client.retrieveConnectorWithId(id));
  }

  @Test
  public void connector_genericNeedsAuthenticationURL() {
    // Use case: creating a generic connector without the URL it authenticates against is refused as a validation
    // failure that names the missing field.
    var connector = generic(unique("connector")).authenticationURL(null).build();

    expectError(() -> client.createConnector(request(connector)))
        .hasStatus(400)
        .hasFieldError("connector.authenticationURL");
  }

  private static GenericConnectorConfiguration generic(BaseConnectorConfiguration connector) {
    assertTrue(connector instanceof GenericConnectorConfiguration, "Expected a generic connector but got [" + connector + "]");
    return (GenericConnectorConfiguration) connector;
  }

  private static GenericConnectorConfiguration.Builder generic(String name) {
    return GenericConnectorConfiguration.builder().name(name).authenticationURL("http://localhost:9/authenticate").connectTimeout(1000).readTimeout(2000);
  }

  private static ConnectorRequest request(BaseConnectorConfiguration connector) {
    return ConnectorRequest.builder().connector(connector).build();
  }
}
