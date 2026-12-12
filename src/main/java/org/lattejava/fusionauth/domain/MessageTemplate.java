/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.MessageTemplateJSON;

@JSON
@JSONTypeInfo(property = "type")
public sealed interface MessageTemplate
    permits SMSMessageTemplate,
            VoiceMessageTemplate {

  Map<String, Object> data();

  String defaultTemplate();

  UUID id();

  Instant insertInstant();

  Instant lastUpdateInstant();

  Map<String, String> localizedTemplates();

  String name();

  default String toJSON() {
    return MessageTemplateJSON.toJSON(this);
  }
  
  default byte[] toJSONBytes() {
    return MessageTemplateJSON.toJSONBytes(this);
  }
  
  static MessageTemplate fromJSON(String json) {
    return MessageTemplateJSON.fromJSON(json);
  }
  
  static MessageTemplate fromJSONBytes(byte[] json) {
    return MessageTemplateJSON.fromJSON(json);
  }
}
