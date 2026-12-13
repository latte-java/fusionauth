/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.BaseMessengerConfigurationJSON;

@JSON
@JSONTypeInfo(property = "type")
public sealed interface BaseMessengerConfiguration
    permits GenericMessengerConfiguration,
            KafkaMessengerConfiguration,
            TwilioMessengerConfiguration {

  Map<String, Object> data();

  Boolean debug();

  UUID id();

  Instant insertInstant();

  Instant lastUpdateInstant();

  Set<String> messageTypes();

  String name();

  String transport();

  default String toJSON() {
    return BaseMessengerConfigurationJSON.toJSON(this);
  }
  
  default byte[] toJSONBytes() {
    return BaseMessengerConfigurationJSON.toJSONBytes(this);
  }
  
  static BaseMessengerConfiguration fromJSON(String json) {
    return BaseMessengerConfigurationJSON.fromJSON(json);
  }
  
  static BaseMessengerConfiguration fromJSONBytes(byte[] json) {
    return BaseMessengerConfigurationJSON.fromJSON(json);
  }
}
