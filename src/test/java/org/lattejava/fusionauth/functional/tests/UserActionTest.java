/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class UserActionTest extends BaseFunctionalTest {
  @Test
  public void action_lifecycle() {
    // Use case: a temporal action is taken on a user with a reason, read by its Id and by the user it was taken on,
    // extended, and canceled, after which it is no longer active for that user.
    User actionee = fixtures.user();
    UserAction userAction = client.createUserAction(request(UserAction.builder().name(unique("action")).temporal(true).build())).userAction();
    UserActionReason reason = client.createUserActionReason(request(reason())).userActionReason();
    Instant expiry = Instant.now().plus(Duration.ofDays(1)).truncatedTo(ChronoUnit.MILLIS);

    // Take the action
    var action = ActionData.builder()
                           .actioneeUserId(actionee.id())
                           .actionerUserId(ADMIN_USER_ID)
                           .userActionId(userAction.id())
                           .reasonId(reason.id())
                           .comment("Taken")
                           .expiry(expiry)
                           .build();
    UserActionLog taken = client.actionUserWithId(request(action)).action();
    expect(taken)
        .hasElement(UserActionLog::id)
        .hasValue(UserActionLog::actioneeUserId, actionee.id())
        .hasValue(UserActionLog::userActionId, userAction.id())
        .hasValue(UserActionLog::reasonCode, reason.code())
        .hasValue(UserActionLog::expiry, expiry);

    // Read it by its Id and by the user it was taken on
    expect(client.retrieveActionWithId(taken.id()).action())
        .hasValue(UserActionLog::comment, "Taken");
    expect(client.retrieveUserActioning(actionee.id(), true, null))
        .hasValue(response -> response.actions().getFirst().id(), taken.id());
    expect(client.retrieveUserActioning(actionee.id(), null, true))
        .isEmpty(ActionResponse::actions);

    // Extend it, then cancel it
    Instant extended = expiry.plus(Duration.ofDays(1));
    var modification = ActionData.builder().actionerUserId(ADMIN_USER_ID).comment("Extended").expiry(extended).build();
    expect(client.modifyActionWithId(taken.id(), request(modification)).action())
        .hasValue(UserActionLog::expiry, extended);

    var cancellation = ActionData.builder().actionerUserId(ADMIN_USER_ID).comment("Canceled").build();
    expect(client.cancelActionWithId(taken.id(), request(cancellation)).action())
        .hasValue(UserActionLog::id, taken.id());
    expect(client.retrieveUserActioning(actionee.id(), true, null))
        .isEmpty(ActionResponse::actions);
  }

  @Test
  public void action_userActionRequired() {
    // Use case: taking an action on a user without saying which user action is refused as a validation failure that
    // names the missing field.
    var action = ActionData.builder().actioneeUserId(fixtures.user().id()).actionerUserId(ADMIN_USER_ID).build();

    expectError(() -> client.actionUserWithId(request(action)))
        .hasStatus(400)
        .hasFieldError("action.userActionId");
  }

  @Test
  public void userActionReason_lifecycle() {
    // Use case: a user action reason is created with and without a chosen Id, read, replaced, patched, found in the
    // full listing, and deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    UserActionReason reason = reason();

    expect(client.createUserActionReasonWithId(id, request(reason)).userActionReason())
        .hasValue(UserActionReason::id, id)
        .hasValue(UserActionReason::code, reason.code())
        .hasValue(UserActionReason::text, reason.text())
        .hasElement(UserActionReason::insertInstant);
    expect(client.createUserActionReason(request(reason())).userActionReason())
        .hasElement(UserActionReason::id);
    expect(client.retrieveUserActionReasonWithId(id).userActionReason())
        .hasValue(UserActionReason::code, reason.code());

    // Replace, then patch a single field
    UserActionReason replacement = reason();
    expect(client.updateUserActionReasonWithId(id, request(replacement)).userActionReason())
        .hasValue(UserActionReason::code, replacement.code())
        .hasValue(UserActionReason::text, replacement.text());
    expect(client.patchUserActionReasonWithId(id, request(UserActionReason.builder().text("Patched").build())).userActionReason())
        .hasValue(UserActionReason::code, replacement.code())
        .hasValue(UserActionReason::text, "Patched");

    expect(client.retrieveUserActionReason())
        .isNotEmpty(UserActionReasonResponse::userActionReasons);

    assertEquals(client.deleteUserActionReasonWithId(id), 200);
    assertNull(client.retrieveUserActionReasonWithId(id));
  }

  @Test
  public void userAction_lifecycle() {
    // Use case: a user action is created with a chosen Id, read, replaced, patched, deactivated, reactivated, and hard
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("action");

    expect(client.createUserActionWithId(id, request(UserAction.builder().name(name).build())).userAction())
        .hasValue(UserAction::id, id)
        .hasValue(UserAction::name, name)
        .hasValue(UserAction::active, true)
        .hasValue(UserAction::temporal, false)
        .hasElement(UserAction::insertInstant);
    expect(client.retrieveUserActionWithId(id).userAction())
        .hasValue(UserAction::name, name);

    // Replace, then patch a single field
    String renamed = unique("action");
    expect(client.updateUserActionWithId(id, null, request(UserAction.builder().name(renamed).temporal(true).build())).userAction())
        .hasValue(UserAction::name, renamed)
        .hasValue(UserAction::temporal, true);
    expect(client.patchUserActionWithId(id, request(UserAction.builder().preventLogin(true).build())).userAction())
        .hasValue(UserAction::name, renamed)
        .hasValue(UserAction::preventLogin, true);

    // A plain delete deactivates, and the user action can then be reactivated
    assertEquals(client.deleteUserActionWithId(id, null), 200);
    expect(client.retrieveUserActionWithId(id).userAction())
        .hasValue(UserAction::active, false);
    assertTrue(client.retrieveUserAction(true).userActions().stream().anyMatch(userAction -> userAction.id().equals(id)));
    expect(client.updateUserActionWithId(id, true, null).userAction())
        .hasValue(UserAction::active, true);
    assertTrue(client.retrieveUserAction(null).userActions().stream().anyMatch(userAction -> userAction.id().equals(id)));

    assertEquals(client.deleteUserActionWithId(id, true), 200);
    assertNull(client.retrieveUserActionWithId(id));
  }

  @Test
  public void userAction_nameRequired() {
    // Use case: creating a user action with no name is refused as a validation failure that names the missing field.
    expectError(() -> client.createUserAction(request(UserAction.builder().build())))
        .hasStatus(400)
        .hasFieldError("userAction.name");
  }

  private static UserActionReason reason() {
    String code = unique("reason");
    return UserActionReason.builder().code(code).text("Text of " + code).build();
  }

  private static ActionRequest request(ActionData action) {
    return ActionRequest.builder().action(action).build();
  }

  private static UserActionRequest request(UserAction userAction) {
    return UserActionRequest.builder().userAction(userAction).build();
  }

  private static UserActionReasonRequest request(UserActionReason userActionReason) {
    return UserActionReasonRequest.builder().userActionReason(userActionReason).build();
  }
}
