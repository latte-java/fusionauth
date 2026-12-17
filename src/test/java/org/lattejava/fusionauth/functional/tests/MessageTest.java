/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class MessageTest extends BaseFunctionalTest {
  private static final String TEMPLATE = "Your code is ${code}";

  @Test
  public void messageTemplate_generatedId() {
    // Use case: a message template created without an Id gets one from the server and shows up in the listing of all
    // templates.
    String name = unique("template");
    MessageTemplate created = client.createMessageTemplate(request(sms(name).build())).messageTemplate();

    expect(created)
        .hasElement(MessageTemplate::id)
        .hasValue(MessageTemplate::name, name)
        .hasValue(MessageTemplate::defaultTemplate, TEMPLATE);
    assertTrue(client.retrieveMessageTemplate().messageTemplates().stream().anyMatch(template -> created.id().equals(template.id())));
  }

  @Test
  public void messageTemplate_lifecycle() {
    // Use case: a text message template is created with a chosen Id and its text, read, replaced, patched, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("template");
    var localized = Map.of("fr", "Votre code est ${code}");

    MessageTemplate created = client.createMessageTemplateWithId(id, request(sms(name).localizedTemplates(localized).build())).messageTemplate();
    assertTrue(created instanceof SMSMessageTemplate);
    expect(created)
        .hasValue(MessageTemplate::id, id)
        .hasValue(MessageTemplate::name, name)
        .hasValue(MessageTemplate::defaultTemplate, TEMPLATE)
        .hasValue(MessageTemplate::localizedTemplates, localized)
        .hasElement(MessageTemplate::insertInstant)
        .isEmpty(MessageTemplate::data);
    expect(client.retrieveMessageTemplateWithId(id).messageTemplate())
        .equalTo(created);

    // Replace, which drops the localized text, then patch a single field
    String renamed = unique("template");
    String replaced = "Use ${code} to sign in";
    expect(client.updateMessageTemplateWithId(id, request(sms(renamed).defaultTemplate(replaced).build())).messageTemplate())
        .hasValue(MessageTemplate::name, renamed)
        .hasValue(MessageTemplate::defaultTemplate, replaced)
        .isEmpty(MessageTemplate::localizedTemplates);
    expect(client.patchMessageTemplateWithId(id, request(SMSMessageTemplate.builder().data(Map.of("tier", "gold")).build())).messageTemplate())
        .hasValue(MessageTemplate::name, renamed)
        .hasValue(MessageTemplate::defaultTemplate, replaced)
        .hasValue(MessageTemplate::data, Map.of("tier", "gold"));

    assertEquals(client.deleteMessageTemplateWithId(id), 200);
    assertNull(client.retrieveMessageTemplateWithId(id));
  }

  @Test
  public void messageTemplate_nameRequired() {
    // Use case: creating a message template with no name is refused as a validation failure that names the missing
    // field.
    expectError(() -> client.createMessageTemplate(request(sms(null).build())))
        .hasStatus(400)
        .hasFieldError("messageTemplate.name");
  }

  @Test
  public void messageTemplate_preview() {
    // Use case: previewing a message template that has not been saved renders its text with a sample code, using the
    // localized text when the requested locale has one.
    var template = sms(unique("template")).localizedTemplates(Map.of("fr", "Votre code est ${code}")).build();

    var english = client.retrieveMessageTemplatePreviewWithId(preview("en", template));
    expect(english)
        .isNotEmpty(response -> response.message().code())
        .hasValue(response -> response.message().type(), "SMS")
        .hasValue(response -> response.message().textMessage(), "Your code is " + english.message().code())
        .isEmpty(response -> response.errors().fieldErrors())
        .isEmpty(response -> response.errors().generalErrors());

    var french = client.retrieveMessageTemplatePreviewWithId(preview("fr", template));
    expect(french)
        .hasValue(response -> response.message().textMessage(), "Votre code est " + french.message().code());
  }

  @Test
  public void messageTemplate_previewInvalidTemplate() {
    // Use case: previewing a template whose text cannot be parsed still answers, with nothing rendered and the
    // problem reported against the template text.
    var template = sms(unique("template")).defaultTemplate("Your code is ${code").build();

    expect(client.retrieveMessageTemplatePreviewWithId(preview("en", template)))
        .hasNoElement(response -> response.message().textMessage())
        .isNotEmpty(response -> response.errors().fieldErrors().get("messageTemplate.defaultTemplate"));
  }

  @Test
  public void messageTemplate_voice() {
    // Use case: a voice message template is stored and read back as a voice template, not a text message one.
    String name = unique("template");
    var request = request(VoiceMessageTemplate.builder().name(name).defaultTemplate(TEMPLATE).build());
    MessageTemplate created = client.createMessageTemplate(request).messageTemplate();

    assertTrue(created instanceof VoiceMessageTemplate);
    expect(client.retrieveMessageTemplateWithId(created.id()).messageTemplate())
        .hasValue(MessageTemplate::name, name)
        .hasValue(MessageTemplate::defaultTemplate, TEMPLATE)
        .equalTo(created);
  }

  @Test
  public void messenger_generatedId() {
    // Use case: a generic messenger created without an Id gets one from the server and shows up in the listing of all
    // messengers.
    String name = unique("messenger");
    BaseMessengerConfiguration created = client.createMessenger(request(generic(name).build())).messenger();

    expect(created)
        .hasElement(BaseMessengerConfiguration::id)
        .hasValue(BaseMessengerConfiguration::name, name);
    assertTrue(client.retrieveMessengersWithId().messengers().stream().anyMatch(messenger -> created.id().equals(messenger.id())));
  }

  @Test
  public void messenger_lifecycle() {
    // Use case: a generic messenger is created with a chosen Id and its endpoint settings, read, replaced, patched,
    // and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("messenger");
    var headers = Map.of("X-Functional", "yes");

    // Create with the settings only a generic messenger has
    var request = request(generic(name).headers(headers).httpAuthenticationUsername("functional").httpAuthenticationPassword("secret").build());
    GenericMessengerConfiguration created = generic(client.createMessengerWithId(id, request).messenger());
    expect(created)
        .hasValue(GenericMessengerConfiguration::id, id)
        .hasValue(GenericMessengerConfiguration::name, name)
        .hasValue(GenericMessengerConfiguration::url, "http://localhost:9/messenger")
        .hasValue(GenericMessengerConfiguration::headers, headers)
        .hasValue(GenericMessengerConfiguration::connectTimeout, 1000)
        .hasValue(GenericMessengerConfiguration::readTimeout, 2000)
        .hasValue(GenericMessengerConfiguration::httpAuthenticationUsername, "functional")
        .hasValue(GenericMessengerConfiguration::httpAuthenticationPassword, "secret")
        .hasValue(GenericMessengerConfiguration::debug, false)
        .hasValue(GenericMessengerConfiguration::transport, "sms")
        .isNotEmpty(GenericMessengerConfiguration::messageTypes)
        .hasElement(GenericMessengerConfiguration::insertInstant);
    expect(generic(client.retrieveMessengerWithId(id).messenger()))
        .equalTo(created);

    // Replace, then patch a single field
    String renamed = unique("messenger");
    expect(generic(client.updateMessengerWithId(id, request(generic(renamed).url("http://localhost:9/replaced").build())).messenger()))
        .hasValue(GenericMessengerConfiguration::name, renamed)
        .hasValue(GenericMessengerConfiguration::url, "http://localhost:9/replaced")
        .isEmpty(GenericMessengerConfiguration::headers);
    expect(generic(client.patchMessengerWithId(id, request(GenericMessengerConfiguration.builder().debug(true).build())).messenger()))
        .hasValue(GenericMessengerConfiguration::name, renamed)
        .hasValue(GenericMessengerConfiguration::url, "http://localhost:9/replaced")
        .hasValue(GenericMessengerConfiguration::debug, true);

    assertEquals(client.deleteMessengerWithId(id), 200);
    assertNull(client.retrieveMessengerWithId(id));
  }

  @Test
  public void messenger_missing() {
    // Use case: reading or deleting a messenger that does not exist finds nothing, and the listing of all messengers
    // is still returned.
    assertNull(client.retrieveMessengerWithId(UUID.randomUUID()));
    assertEquals(client.deleteMessengerWithId(UUID.randomUUID()), 404);
    expect(client.retrieveMessengersWithId())
        .hasElement(MessengerResponse::messengers);
  }

  @Test
  public void messenger_urlRequired() {
    // Use case: creating or replacing a generic messenger with no URL to call is refused as a validation failure that
    // names the missing field.
    UUID id = client.createMessenger(request(generic(unique("messenger")).build())).messenger().id();
    var request = request(generic(unique("messenger")).url(null).build());

    expectError(() -> client.createMessenger(request))
        .hasStatus(400)
        .hasFieldError("messenger.url");
    expectError(() -> client.createMessengerWithId(UUID.randomUUID(), request))
        .hasStatus(400)
        .hasFieldError("messenger.url");
    expectError(() -> client.updateMessengerWithId(id, request))
        .hasStatus(400)
        .hasFieldError("messenger.url");
  }

  private static GenericMessengerConfiguration generic(BaseMessengerConfiguration messenger) {
    assertTrue(messenger instanceof GenericMessengerConfiguration, "Expected a generic messenger but got [" + messenger + "]");
    return (GenericMessengerConfiguration) messenger;
  }

  private static GenericMessengerConfiguration.Builder generic(String name) {
    return GenericMessengerConfiguration.builder().name(name).url("http://localhost:9/messenger").connectTimeout(1000).readTimeout(2000);
  }

  private static PreviewMessageTemplateRequest preview(String locale, MessageTemplate template) {
    return PreviewMessageTemplateRequest.builder().locale(locale).messageTemplate(template).build();
  }

  private static MessengerRequest request(BaseMessengerConfiguration messenger) {
    return MessengerRequest.builder().messenger(messenger).build();
  }

  private static MessageTemplateRequest request(MessageTemplate template) {
    return MessageTemplateRequest.builder().messageTemplate(template).build();
  }

  private static SMSMessageTemplate.Builder sms(String name) {
    return SMSMessageTemplate.builder().name(name).defaultTemplate(TEMPLATE);
  }
}
