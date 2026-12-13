/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class IntegrationTest extends BaseFunctionalTest {
  @Test
  public void integrations_kafkaNeedsTopic() {
    // Use case: enabling the Kafka integration without a default topic is refused as a validation failure that names
    // the missing field, and the integration stays disabled.
    var kafka = KafkaConfiguration.builder().enabled(true).producer(Map.of()).build();
    expectError(() -> client.patchIntegrationsWithId(request(Integrations.builder().kafka(kafka).build())))
        .hasStatus(400)
        .hasFieldError("integrations.kafka.defaultTopic");
    expect(client.retrieveIntegrationWithId().integrations())
        .hasValue(integrations -> integrations.kafka().enabled(), false);
  }

  @Test
  public void integrations_readPatchReplace() {
    // Use case: the integrations are read, one setting is patched without touching the rest, and the whole set is
    // replaced, all while the integrations stay disabled.
    Integrations original = client.retrieveIntegrationWithId().integrations();
    expect(original)
        .hasValue(integrations -> integrations.kafka().enabled(), false)
        .hasValue(integrations -> integrations.cleanspeak().enabled(), false);
    try {
      String topic = unique("topic");
      var patch = Integrations.builder().kafka(KafkaConfiguration.builder().defaultTopic(topic).build()).build();
      expect(client.patchIntegrationsWithId(request(patch)).integrations())
          .hasValue(integrations -> integrations.kafka().defaultTopic(), topic)
          .hasValue(integrations -> integrations.kafka().enabled(), false)
          .hasElement(Integrations::cleanspeak);

      var replacement = Integrations.builder()
                                    .cleanspeak(CleanSpeakConfiguration.builder().enabled(false).build())
                                    .kafka(KafkaConfiguration.builder().enabled(false).build())
                                    .build();
      expect(client.updateIntegrationsWithId(request(replacement)).integrations())
          .hasNoElement(integrations -> integrations.kafka().defaultTopic())
          .hasValue(integrations -> integrations.cleanspeak().enabled(), false);
      expect(client.retrieveIntegrationWithId().integrations())
          .hasNoElement(integrations -> integrations.kafka().defaultTopic());
    } finally {
      client.updateIntegrationsWithId(request(original));
    }
  }

  private static IntegrationRequest request(Integrations integrations) {
    return IntegrationRequest.builder().integrations(integrations).build();
  }
}
