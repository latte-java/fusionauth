/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class EmailTest extends BaseFunctionalTest {
  @Test
  public void email_recipientRequired() {
    // Use case: sending a template to nobody is refused as a validation failure that names the missing user Ids.
    UUID templateId = client.createEmailTemplate(request(template(unique("template")).build())).emailTemplate().id();

    expectError(() -> client.sendEmailWithId(templateId, SendRequest.builder().build()))
        .hasStatus(400)
        .hasFieldError("userIds");
  }

  @Test
  public void email_send() {
    // Use case: a template is sent to a user and to an address that belongs to no user, and each recipient is reported
    // with no parse or render errors.
    User user = fixtures.user();
    String address = unique("anonymous") + "@functional.test";
    UUID templateId = client.createEmailTemplate(request(template(unique("template")).build())).emailTemplate().id();

    var send = SendRequest.builder()
                          .requestData(Map.of("greeting", "Hello"))
                          .toAddresses(List.of(EmailAddress.builder().address(address).build()))
                          .userIds(List.of(user.id()))
                          .build();
    SendResponse response = client.sendEmailWithId(templateId, send);

    expect(response.results().get(user.id().toString()))
        .isEmpty(EmailTemplateErrors::parseErrors)
        .isEmpty(EmailTemplateErrors::renderErrors);
    expect(response.anonymousResults().get(address))
        .isEmpty(EmailTemplateErrors::parseErrors)
        .isEmpty(EmailTemplateErrors::renderErrors);
  }

  @Test
  public void email_sendRenderError() {
    // Use case: a template that reads request data the send does not supply is accepted, and the failure to render it
    // is reported against the recipient.
    User user = fixtures.user();
    UUID templateId = client.createEmailTemplate(request(template(unique("template")).build())).emailTemplate().id();

    SendResponse response = client.sendEmailWithId(templateId, SendRequest.builder().userIds(List.of(user.id())).build());

    expect(response.results().get(user.id().toString()))
        .isEmpty(EmailTemplateErrors::parseErrors)
        .isNotEmpty(EmailTemplateErrors::renderErrors);
  }

  @Test
  public void template_bodiesRequired() {
    // Use case: creating a template with only a name is refused as a validation failure that names the subject and
    // both bodies.
    expectError(() -> client.createEmailTemplate(request(EmailTemplate.builder().name(unique("template")).build())))
        .hasStatus(400)
        .hasFieldError("emailTemplate.defaultSubject")
        .hasFieldError("emailTemplate.defaultHtmlTemplate")
        .hasFieldError("emailTemplate.defaultTextTemplate");
  }

  @Test
  public void template_lifecycle() {
    // Use case: an email template is created with a chosen Id, read, replaced, patched, found by search and in the
    // full listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("template");

    expect(client.createEmailTemplateWithId(id, request(template(name).build())).emailTemplate())
        .hasValue(EmailTemplate::id, id)
        .hasValue(EmailTemplate::name, name)
        .hasValue(EmailTemplate::defaultSubject, "Welcome")
        .hasElement(EmailTemplate::insertInstant);
    expect(client.retrieveEmailTemplateWithId(id).emailTemplate())
        .hasValue(EmailTemplate::name, name);

    // Replace, then patch a single field
    String renamed = unique("template");
    expect(client.updateEmailTemplateWithId(id, request(template(renamed).defaultSubject("Welcome back").build())).emailTemplate())
        .hasValue(EmailTemplate::name, renamed)
        .hasValue(EmailTemplate::defaultSubject, "Welcome back");
    expect(client.patchEmailTemplateWithId(id, request(EmailTemplate.builder().defaultFromName("Support").build())).emailTemplate())
        .hasValue(EmailTemplate::name, renamed)
        .hasValue(EmailTemplate::defaultFromName, "Support");

    // Find it by search and in the full listing
    var search = EmailTemplateSearchRequest.builder().search(EmailTemplateSearchCriteria.builder().name(renamed).build()).build();
    expect(client.searchEmailTemplatesWithId(search))
        .hasValue(EmailTemplateSearchResponse::total, 1L)
        .hasValue(found -> found.emailTemplates().getFirst().id(), id);
    assertTrue(client.retrieveEmailTemplate().emailTemplates().stream().anyMatch(template -> id.equals(template.id())));

    assertEquals(client.deleteEmailTemplateWithId(id), 200);
    assertNull(client.retrieveEmailTemplateWithId(id));
  }

  @Test
  public void template_preview() {
    // Use case: an unsaved template is previewed, which renders its subject, bodies, and sender without sending
    // anything and reports no errors.
    var preview = PreviewRequest.builder().emailTemplate(template(unique("template")).build()).locale("en").build();

    PreviewResponse response = client.retrieveEmailTemplatePreviewWithId(preview);

    expect(response.email())
        .hasValue(Email::subject, "Welcome")
        .isNotEmpty(Email::html)
        .isNotEmpty(Email::text)
        .hasValue(email -> email.from().address(), "sender@functional.test");
    expect(response.errors())
        .isEmpty(Errors::fieldErrors)
        .isEmpty(Errors::generalErrors);
  }

  @Test
  public void template_previewSyntaxError() {
    // Use case: previewing a template whose subject is not valid template syntax still answers, and reports the
    // problem against the subject.
    var broken = template(unique("template")).defaultSubject("Welcome ${user.email").build();

    PreviewResponse response = client.retrieveEmailTemplatePreviewWithId(PreviewRequest.builder().emailTemplate(broken).build());

    assertTrue(response.errors().fieldErrors().containsKey("emailTemplate.defaultSubject"));
  }

  @Test
  public void emailTemplate_localized() {
    // Use case: a template's subject for another language is stored alongside the default and read back.
    var subjects = Map.of("fr", "Bienvenue");

    EmailTemplate created = client.createEmailTemplate(request(template(unique("template")).localizedSubjects(subjects).build())).emailTemplate();

    expect(client.retrieveEmailTemplateWithId(created.id()).emailTemplate())
        .hasValue(EmailTemplate::defaultSubject, "Welcome")
        .hasValue(EmailTemplate::localizedSubjects, subjects);
  }

  private static EmailTemplateRequest request(EmailTemplate template) {
    return EmailTemplateRequest.builder().emailTemplate(template).build();
  }

  /**
   * A complete template whose bodies greet the recipient with a value from the send request's data.
   */
  private static EmailTemplate.Builder template(String name) {
    return EmailTemplate.builder()
                        .name(name)
                        .defaultFromName("Functional")
                        .defaultHtmlTemplate("<p>${requestData.greeting}</p>")
                        .defaultSubject("Welcome")
                        .defaultTextTemplate("${requestData.greeting}")
                        .fromEmail("sender@functional.test");
  }
}
