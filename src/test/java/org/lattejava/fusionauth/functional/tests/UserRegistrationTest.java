/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class UserRegistrationTest extends BaseFunctionalTest {
  @Test
  public void registration_lifecycle() {
    // Use case: a user and their registration are created in one call, and the registration is then read, replaced,
    // patched, and deleted, after which it can no longer be read.
    Application application = fixtures.application();
    fixtures.role(application, "member");
    String email = unique("user") + "@functional.test";

    var create = RegistrationRequest.builder()
                                    .user(User.builder().email(email).password(PASSWORD).build())
                                    .registration(UserRegistration.builder().applicationId(application.id()).build())
                                    .build();
    RegistrationResponse created = client.register(create);
    expect(created)
        .isNotEmpty(RegistrationResponse::token)
        .hasValue(response -> response.user().email(), email)
        .hasValue(response -> response.registration().applicationId(), application.id());
    UUID userId = created.user().id();

    expect(client.retrieveRegistrationWithId(userId, application.id()).registration())
        .hasValue(UserRegistration::id, created.registration().id())
        .isEmpty(UserRegistration::roles);

    // Replace, then patch. The server treats a registration patch as a replacement, so only the patched field is
    // checked.
    var replacement = UserRegistration.builder().applicationId(application.id()).roles(Set.of("member")).build();
    expect(client.updateRegistrationWithId(userId, request(replacement)).registration())
        .hasValue(UserRegistration::roles, Set.of("member"));
    var patch = UserRegistration.builder().applicationId(application.id()).data(Map.of("plan", "free")).build();
    expect(client.patchRegistrationWithId(userId, request(patch)).registration())
        .isNotEmpty(UserRegistration::data);

    assertEquals(client.deleteUserRegistrationWithId(userId, application.id(), null), 200);
    assertNull(client.retrieveRegistrationWithId(userId, application.id()));
    assertNotNull(client.retrieveUserWithId(userId));
  }

  @Test
  public void registration_missing() {
    // Use case: reading a registration the user does not have returns nothing instead of failing.
    Application application = fixtures.application();
    User user = fixtures.user();

    assertNull(client.retrieveRegistrationWithId(user.id(), application.id()));
  }

  @Test
  public void registration_verification() {
    // Use case: on an application that verifies registrations, a new registration starts out unverified. A fresh
    // verification Id is issued on request, and submitting it verifies the registration.
    var template = EmailTemplate.builder()
                                .name(unique("verification"))
                                .defaultSubject("Verify your registration")
                                .defaultHtmlTemplate("Verify with ${verificationId}")
                                .defaultTextTemplate("Verify with ${verificationId}")
                                .build();
    UUID templateId = client.createEmailTemplate(EmailTemplateRequest.builder().emailTemplate(template).build()).emailTemplate().id();
    var verifying = Application.builder().name(unique("application")).verifyRegistration(true).verificationEmailTemplateId(templateId).build();
    Application application = client.createApplication(ApplicationRequest.builder().application(verifying).build()).application();
    User user = fixtures.user();

    var registration = UserRegistration.builder().applicationId(application.id()).build();
    RegistrationResponse registered = client.registerWithId(user.id(), request(registration));
    expect(registered)
        .isNotEmpty(RegistrationResponse::registrationVerificationId)
        .hasValue(response -> response.registration().verified(), false);

    // Issue a new verification Id without sending the email, then use it
    String verificationId = client.updateUserVerifyRegistration(user.email(), application.id(), false).verificationId();
    assertNotEquals(verificationId, registered.registrationVerificationId());
    assertEquals(client.verifyUserRegistrationWithId(VerifyRegistrationRequest.builder().verificationId(verificationId).build()), 200);

    expect(client.retrieveRegistrationWithId(user.id(), application.id()).registration())
        .hasValue(UserRegistration::verified, true);
  }

  private static RegistrationRequest request(UserRegistration registration) {
    return RegistrationRequest.builder().registration(registration).build();
  }
}
