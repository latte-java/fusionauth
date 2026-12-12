/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.BaseConnectorConfigurationJSON;

@JSON
@JSONTypeInfo(property = "type")
public sealed interface BaseConnectorConfiguration
    permits FusionAuthConnectorConfiguration,
            GenericConnectorConfiguration,
            LDAPConnectorConfiguration {

  Map<String, Object> data();

  Boolean debug();

  UUID id();

  Instant insertInstant();

  Instant lastUpdateInstant();

  String name();

  default String toJSON() {
    return BaseConnectorConfigurationJSON.toJSON(this);
  }
  
  default byte[] toJSONBytes() {
    return BaseConnectorConfigurationJSON.toJSONBytes(this);
  }
  
  static BaseConnectorConfiguration fromJSON(String json) {
    return BaseConnectorConfigurationJSON.fromJSON(json);
  }
  
  static BaseConnectorConfiguration fromJSONBytes(byte[] json) {
    return BaseConnectorConfigurationJSON.fromJSON(json);
  }
}
