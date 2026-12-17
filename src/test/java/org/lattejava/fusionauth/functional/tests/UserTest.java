/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class UserTest extends BaseFunctionalTest {
  @Test
  public void comment_addAndFind() {
    // Use case: an admin leaves a comment on a user, and the comment is found both by listing the user's comments and
    // by searching for them.
    User user = fixtures.user();
    var comment = UserComment.builder().userId(user.id()).commenterId(ADMIN_USER_ID).comment("Called support twice").build();

    expect(client.commentOnUserWithId(UserCommentRequest.builder().userComment(comment).build()).userComment())
        .hasElement(UserComment::id)
        .hasValue(UserComment::userId, user.id())
        .hasValue(UserComment::comment, "Called support twice");
    expect(client.retrieveUserCommentsWithId(user.id()))
        .hasValue(response -> response.userComments().size(), 1)
        .hasValue(response -> response.userComments().getFirst().commenterId(), ADMIN_USER_ID);

    var search = UserCommentSearchRequest.builder().search(UserCommentSearchCriteria.builder().userId(user.id()).build()).build();
    expect(client.searchUserCommentsWithId(search))
        .hasValue(UserCommentSearchResponse::total, 1L)
        .hasValue(found -> found.userComments().getFirst().comment(), "Called support twice");
  }

  @Test
  public void emailVerification_resendAndVerify() {
    // Use case: with email verification on, a new user starts out unverified with a verification Id that identifies
    // them. A fresh Id is issued on request, and submitting it verifies the user's email.
    withEmailVerification(() -> {
      String email = unique("user") + "@functional.test";
      var created = client.createUser(request(User.builder().email(email).password(PASSWORD).build()));
      expect(created)
          .isNotEmpty(UserResponse::emailVerificationId)
          .isNotEmpty(UserResponse::verificationIds)
          .hasValue(response -> response.user().identities().getFirst().verified(), false);
      expect(client.retrieveUser(created.emailVerificationId(), null, null, null, null, null).user())
          .hasValue(User::id, created.user().id());

      // Issue a new verification Id without sending the email, then use it
      String verificationId = client.updateUserVerifyEmail(null, email, false).verificationId();
      assertNotEquals(verificationId, created.emailVerificationId());
      assertEquals(client.createUserVerifyEmail(VerifyEmailRequest.builder().verificationId(verificationId).build()), 200);

      expect(client.retrieveUserWithId(created.user().id()).user())
          .hasValue(user -> user.identities().getFirst().verified(), true);
    });
  }

  @Test
  public void identity_verifyAdministratively() {
    // Use case: an admin marks a user's email identity as verified without the user proving anything.
    User user = fixtures.user();

    assertEquals(client.verifyIdentityWithId(VerifyRequest.builder().loginId(user.email()).loginIdType("email").build()), 200);

    expect(client.retrieveUserWithId(user.id()).user())
        .hasValue(found -> found.identities().getFirst().type(), "email")
        .hasValue(found -> found.identities().getFirst().verified(), true);
  }

  @Test
  public void identity_verifyWithCode() {
    // Use case: with email verification on, a verification is started for an existing user's email, the message is
    // sent, and the verification is completed with the one time code.
    withEmailVerification(() -> {
      User user = fixtures.user();
      var start = VerifyStartRequest.builder()
                                    .loginId(user.email())
                                    .loginIdType("email")
                                    .existingUserStrategy(ExistingUserStrategy.mustExist)
                                    .verificationStrategy(VerificationStrategy.FormField)
                                    .build();

      VerifyStartResponse started = client.startVerifyIdentityWithId(start);
      expect(started)
          .isNotEmpty(VerifyStartResponse::verificationId)
          .isNotEmpty(VerifyStartResponse::oneTimeCode);
      assertEquals(client.sendVerifyIdentityWithId(VerifySendRequest.builder().verificationId(started.verificationId()).build()), 200);

      var complete = VerifyCompleteRequest.builder().verificationId(started.verificationId()).oneTimeCode(started.oneTimeCode()).build();
      expect(client.completeVerifyIdentityWithId(complete))
          .isEmpty(VerifyCompleteResponse::state);

      // The code is spent
      assertNull(client.completeVerifyIdentityWithId(complete));
    });
  }

  @Test
  public void identity_verifyWithCode_disabled() {
    // Use case: starting a verification for an email is refused while the tenant has email verification off.
    User user = fixtures.user();
    var start = VerifyStartRequest.builder()
                                  .loginId(user.email())
                                  .loginIdType("email")
                                  .existingUserStrategy(ExistingUserStrategy.mustExist)
                                  .verificationStrategy(VerificationStrategy.FormField)
                                  .build();

    if (Boolean.TRUE.equals(client.retrieveTenantWithId(DEFAULT_TENANT_ID).tenant().emailConfiguration().verifyEmail())) {
      throw new SkipException("Another test has email verification on right now.");
    }
    expectError(() -> client.startVerifyIdentityWithId(start))
        .hasStatus(400)
        .hasFieldError("loginIdType");
  }

  @Test
  public void password_forgotAndChange() {
    // Use case: a forgotten password is reset with a change password Id that identifies the user and works once, and
    // the user then changes the password again by giving the current one.
    User user = fixtures.user();

    // Start the reset without sending the email
    var forgot = ForgotPasswordRequest.builder().loginId(user.email()).sendForgotPasswordEmail(false).build();
    String changePasswordId = client.forgotPasswordWithId(forgot).changePasswordId();
    assertNotNull(changePasswordId);
    assertEquals(client.retrieveUserChangePasswordWithId(changePasswordId, null), 200);
    expect(client.retrieveUser(null, null, null, null, null, changePasswordId).user())
        .hasValue(User::id, user.id());

    // Use the Id, after which it is gone
    expect(client.changePasswordWithId(changePasswordId, ChangePasswordRequest.builder().password("second-password").build()))
        .isNotEmpty(ChangePasswordResponse::oneTimePassword);
    assertEquals(client.retrieveUserChangePasswordWithId(changePasswordId, null), 404);

    // Change it again with the current password
    assertEquals(client.retrieveUserChangePassword(user.email(), null, null), 200);
    var change = ChangePasswordRequest.builder().loginId(user.email()).currentPassword("second-password").password("third-password").build();
    client.createUserChangePassword(null, change);

    Application application = fixtures.application();
    assertNull(client.loginWithId(login(user, application, "second-password")));
    expect(client.loginWithId(login(user, application, "third-password")))
        .hasValue(response -> response.user().id(), user.id());
  }

  @Test
  public void password_changeWithOwnToken() {
    // Use case: a logged in user changes their own password. Their access token says who they are, so the request
    // gives no login Id, and afterward only the new password logs them in.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    String token = client.loginWithId(login(user, application, PASSWORD)).token();

    var change = ChangePasswordRequest.builder().currentPassword(PASSWORD).password("second-password").build();
    expect(client.createUserChangePassword(token, change))
        .isNotEmpty(ChangePasswordResponse::oneTimePassword);

    assertNull(client.loginWithId(login(user, application, PASSWORD)));
    expect(client.loginWithId(login(user, application, "second-password")))
        .hasValue(response -> response.user().id(), user.id());
  }

  @Test
  public void password_wrongCurrentPassword() {
    // Use case: changing a password with the wrong current password is refused as a validation failure on that field,
    // and a change password Id that was never issued is reported as not found.
    User user = fixtures.user();
    var change = ChangePasswordRequest.builder().loginId(user.email()).currentPassword("not-the-password").password("second-password").build();

    expectError(() -> client.createUserChangePassword(null, change))
        .hasStatus(400)
        .hasFieldError("currentPassword");
    assertEquals(client.retrieveUserChangePasswordWithId("no-such-change-password-id", null), 404);
  }

  @Test
  public void recentLogins_byUser() {
    // Use case: a user's login to an application shows up first in their recent logins.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    client.loginWithId(login(user, application, PASSWORD));

    expect(client.retrieveUserRecentLogin(null, user.id(), 0, 5))
        .isNotEmpty(RecentLoginResponse::logins)
        .hasValue(response -> response.logins().getFirst().userId(), user.id())
        .hasValue(response -> response.logins().getFirst().applicationId(), application.id())
        .hasValue(response -> response.logins().getFirst().loginId(), user.email());
  }

  @Test
  public void user_bulkDelete() {
    // Use case: a bulk delete run as a dry run reports the users it would delete and leaves them alone, and the real
    // run removes them for good.
    User first = fixtures.user();
    User second = fixtures.user();
    List<UUID> ids = List.of(first.id(), second.id());

    expect(client.deleteUserBulk(ids, true, null, null))
        .hasValue(UserDeleteResponse::dryRun, true)
        .hasValue(UserDeleteResponse::total, 2)
        .hasValue(response -> Set.copyOf(response.userIds()), Set.copyOf(ids));
    assertNotNull(client.retrieveUserWithId(first.id()));

    var request = UserDeleteRequest.builder().userIds(ids).hardDelete(true).build();
    expect(client.deleteUserBulk(null, null, null, request))
        .hasValue(UserDeleteResponse::dryRun, false)
        .hasValue(UserDeleteResponse::hardDelete, true)
        .hasValue(UserDeleteResponse::total, 2);
    assertNull(client.retrieveUserWithId(first.id()));
    assertNull(client.retrieveUserWithId(second.id()));
  }

  @Test
  public void user_emailRequired() {
    // Use case: creating a user with a password but no login Id is refused as a validation failure.
    expectError(() -> client.createUser(request(User.builder().password(PASSWORD).build())))
        .hasStatus(400);
  }

  @Test
  public void user_import() {
    // Use case: a user is imported with a chosen Id and can be read back, and a refresh token imported for that user's
    // registration is listed among their refresh tokens.
    UUID id = UUID.randomUUID();
    String email = "user-" + id + "@functional.test";
    var imported = User.builder().id(id).email(email).password(PASSWORD).build();

    assertEquals(client.importUsersWithId(ImportRequest.builder().users(List.of(imported)).validateDbConstraints(true).build()), 200);
    User user = client.retrieveUserWithId(id).user();
    expect(user)
        .hasValue(User::email, email)
        .hasValue(User::tenantId, DEFAULT_TENANT_ID);

    // Import a refresh token for a registration of that user
    Application application = fixtures.application();
    fixtures.registration(user, application);
    String token = unique("imported-refresh-token");
    var refreshToken = RefreshToken.builder().userId(id).applicationId(application.id()).token(token).startInstant(Instant.now()).build();
    var request = RefreshTokenImportRequest.builder().refreshTokens(List.of(refreshToken)).validateDbConstraints(true).build();

    assertEquals(client.importRefreshTokensWithId(request), 200);
    expect(client.retrieveRefreshTokensWithId(id))
        .hasValue(response -> response.refreshTokens().stream().anyMatch(found -> token.equals(found.token())), true);
  }

  @Test
  public void user_lifecycle() {
    // Use case: a user created without an Id gets one from the server, is read by Id, by email, and by login Id, is
    // replaced and patched, and is then deactivated and hard deleted, after which it can no longer be read.
    String email = unique("user") + "@functional.test";
    var created = client.createUser(request(User.builder().email(email).password(PASSWORD).firstName("Ada").build()));
    expect(created)
        .isNotEmpty(UserResponse::token);
    expect(created.user())
        .hasElement(User::id)
        .hasValue(User::email, email)
        .hasValue(User::firstName, "Ada")
        .hasValue(User::tenantId, DEFAULT_TENANT_ID)
        .hasValue(User::active, true)
        .hasNoElement(User::password);
    UUID id = created.user().id();

    expect(client.retrieveUserWithId(id).user())
        .hasValue(User::email, email);
    expect(client.retrieveUser(null, null, null, null, email, null).user())
        .hasValue(User::id, id);
    expect(client.retrieveUser(null, null, email, List.of("email"), null, null).user())
        .hasValue(User::id, id);

    // Replace, then patch a single field
    expect(client.updateUserWithId(id, null, request(User.builder().email(email).firstName("Grace").build())).user())
        .hasValue(User::firstName, "Grace")
        .hasValue(User::email, email);
    expect(client.patchUserWithId(id, request(User.builder().lastName("Hopper").build())).user())
        .hasValue(User::firstName, "Grace")
        .hasValue(User::lastName, "Hopper");

    // A plain delete deactivates, and a hard delete removes the user
    assertEquals(client.deleteUserWithId(id, null, null), 200);
    expect(client.retrieveUserWithId(id).user())
        .hasValue(User::active, false);

    assertEquals(client.deleteUserWithId(id, true, null), 200);
    assertNull(client.retrieveUserWithId(id));
  }

  @Test
  public void user_missing() {
    // Use case: reading a user that does not exist, by Id or by email, returns nothing instead of failing.
    assertNull(client.retrieveUserWithId(UUID.randomUUID()));
    assertNull(client.retrieveUser(null, null, null, null, unique("nobody") + "@functional.test", null));
  }

  @Test
  public void user_search() {
    // Use case: once the search index is refreshed, a new user is found by a query on their email address.
    User user = fixtures.user();
    var criteria = UserSearchCriteria.builder().queryString("email:\"" + user.email() + "\"").accurateTotal(true).build();
    var search = SearchRequest.builder().search(criteria).build();

    assertEquals(client.refreshUserSearchIndexWithId(), 200);

    // The index catches up a moment after the refresh is requested
    SearchResponse found = client.searchUsersByQueryWithId(search);
    long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
    while (found.total() == 0 && System.nanoTime() < deadline) {
      LockSupport.parkNanos(Duration.ofMillis(250).toNanos());
      found = client.searchUsersByQueryWithId(search);
    }
    expect(found)
        .hasValue(SearchResponse::total, 1L)
        .hasValue(response -> response.users().getFirst().id(), user.id());
  }

  @Test
  public void user_searchByIds() {
    // Use case: several users are fetched in one search by their Ids, which travel as a repeated query parameter.
    User first = fixtures.user();
    User second = fixtures.user();

    SearchResponse found = client.searchUsersByIdsWithId(List.of(first.id(), second.id()), null, null, null, null, null);

    expect(found)
        .hasValue(SearchResponse::total, 2L)
        .hasValue(response -> response.users().stream().map(User::id).collect(Collectors.toSet()), Set.of(first.id(), second.id()));
  }

  /**
   * Runs a test with email verification turned on for the default tenant, and turns it back off afterward. The tenant
   * needs a verification email template for that, which is created the first time and left in place.
   */
  private void withEmailVerification(Runnable test) {
    EmailConfiguration original = client.retrieveTenantWithId(DEFAULT_TENANT_ID).tenant().emailConfiguration();
    UUID templateId = original.verificationEmailTemplateId();
    if (templateId == null) {
      var template = EmailTemplate.builder()
                                  .name(unique("verification"))
                                  .defaultSubject("Verify your email")
                                  .defaultHtmlTemplate("Verify with ${verificationId}")
                                  .defaultTextTemplate("Verify with ${verificationId}")
                                  .build();
      templateId = client.createEmailTemplate(EmailTemplateRequest.builder().emailTemplate(template).build()).emailTemplate().id();
    }

    patchEmailConfiguration(EmailConfiguration.builder().verifyEmail(true).verificationEmailTemplateId(templateId).build());
    try {
      test.run();
    } finally {
      patchEmailConfiguration(EmailConfiguration.builder().verifyEmail(original.verifyEmail()).build());
    }
  }

  private void patchEmailConfiguration(EmailConfiguration emailConfiguration) {
    client.patchTenantWithId(DEFAULT_TENANT_ID, TenantRequest.builder().tenant(Tenant.builder().emailConfiguration(emailConfiguration).build()).build());
  }

  private static LoginRequest login(User user, Application application, String password) {
    return LoginRequest.builder().loginId(user.email()).password(password).applicationId(application.id()).build();
  }

  private static UserRequest request(User user) {
    return UserRequest.builder().user(user).build();
  }
}
