/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class PasswordlessTest extends BaseFunctionalTest {
  @Test
  public void passwordless_disabled() {
    // Use case: starting a passwordless login is refused on an application that does not have passwordless login on.
    Application application = fixtures.application();
    User user = fixtures.user();

    expectError(() -> client.startPasswordlessLoginWithId(start(user, application)))
        .hasStatus(400)
        .hasFieldError("applicationId");
  }

  @Test
  public void passwordless_login() {
    // Use case: a registered user starts a passwordless login and completes it with the code, getting an access token
    // and their own record. The code works once.
    Application application = passwordlessApplication();
    User user = fixtures.user();
    fixtures.registration(user, application);

    String code = client.startPasswordlessLoginWithId(start(user, application)).code();
    assertNotNull(code);

    var login = PasswordlessLoginRequest.builder().code(code).applicationId(application.id()).build();
    expect(client.passwordlessLoginWithId(login))
        .isNotEmpty(LoginResponse::token)
        .hasValue(response -> response.user().id(), user.id());
    assertNull(client.passwordlessLoginWithId(login));
  }

  @Test
  public void passwordless_send() {
    // Use case: with a passwordless email template on the tenant, the code from a started passwordless login is
    // emailed to the user.
    Application application = passwordlessApplication();
    User user = fixtures.user();

    // The default tenant needs a passwordless email template, which is created the first time and left in place
    if (client.retrieveTenantWithId(DEFAULT_TENANT_ID).tenant().emailConfiguration().passwordlessEmailTemplateId() == null) {
      var template = EmailTemplate.builder()
                                  .name(unique("passwordless"))
                                  .defaultSubject("Log in")
                                  .defaultHtmlTemplate("Log in with ${code}")
                                  .defaultTextTemplate("Log in with ${code}")
                                  .build();
      UUID templateId = client.createEmailTemplate(EmailTemplateRequest.builder().emailTemplate(template).build()).emailTemplate().id();
      var emailConfiguration = EmailConfiguration.builder().passwordlessEmailTemplateId(templateId).build();
      client.patchTenantWithId(DEFAULT_TENANT_ID, TenantRequest.builder().tenant(Tenant.builder().emailConfiguration(emailConfiguration).build()).build());
    }

    String code = client.startPasswordlessLoginWithId(start(user, application)).code();
    assertEquals(client.sendPasswordlessCodeWithId(PasswordlessSendRequest.builder().code(code).build()), 200);
  }

  /**
   * An application with passwordless login turned on.
   */
  private Application passwordlessApplication() {
    var passwordless = PasswordlessConfiguration.builder().enabled(true).build();
    var patch = ApplicationRequest.builder().application(Application.builder().passwordlessConfiguration(passwordless).build()).build();
    return client.patchApplicationWithId(fixtures.application().id(), patch).application();
  }

  private static PasswordlessStartRequest start(User user, Application application) {
    return PasswordlessStartRequest.builder().loginId(user.email()).applicationId(application.id()).build();
  }
}
