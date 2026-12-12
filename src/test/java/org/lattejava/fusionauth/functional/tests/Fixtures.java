/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;

import static org.lattejava.fusionauth.functional.tests.BaseFunctionalTest.*;

/**
 * Creates the data a test needs but is not about. Each method makes one valid, uniquely named object with the fewest
 * settings that work. A test that cares about a setting creates the object itself through the client.
 */
public class Fixtures {
  private final FusionAuthClient client;

  public Fixtures(FusionAuthClient client) {
    this.client = client;
  }

  /**
   * An application that issues refresh tokens from both the Login API and the password grant, with
   * {@link #clientSecret} as its client secret.
   * <p>
   * For about fifteen seconds after any application is deleted, FusionAuth's login and OAuth APIs do not see
   * applications created in the meantime. This waits until the new application is visible to them, which is immediate
   * unless a test has just deleted one.
   */
  public Application application() {
    UUID id = UUID.randomUUID();
    var oauth = OAuth2Configuration.builder()
                                   .clientSecret(clientSecret(id))
                                   .enabledGrants(Set.of(GrantType.password, GrantType.refresh_token))
                                   .generateRefreshTokens(true)
                                   .build();
    var login = LoginConfiguration.builder().allowTokenRefresh(true).generateRefreshTokens(true).build();
    var application = Application.builder().name(unique("application")).loginConfiguration(login).oauthConfiguration(oauth).build();
    Application created = client.createApplicationWithId(id, ApplicationRequest.builder().application(application).build()).application();

    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (client.retrieveOauthConfigurationWithId(id) == null && System.nanoTime() < deadline) {
      LockSupport.parkNanos(Duration.ofMillis(250).toNanos());
    }
    return created;
  }

  public Group group() {
    return client.createGroup(GroupRequest.builder().group(Group.builder().name(unique("group")).build()).build()).group();
  }

  /**
   * Registers the user for the application with the given roles, which must already exist on it.
   */
  public UserRegistration registration(User user, Application application, String... roles) {
    var registration = UserRegistration.builder().applicationId(application.id()).roles(Set.of(roles)).build();
    return client.registerWithId(user.id(), RegistrationRequest.builder().registration(registration).build()).registration();
  }

  public ApplicationRole role(Application application, String name) {
    return client.createApplicationRole(application.id(), ApplicationRequest.builder().role(ApplicationRole.builder().name(name).build()).build()).role();
  }

  /**
   * A user with a unique email address whose password is {@link BaseFunctionalTest#PASSWORD}.
   */
  public User user() {
    UUID id = UUID.randomUUID();
    var user = User.builder().email("user-" + id + "@functional.test").password(PASSWORD).build();
    return client.createUserWithId(id, UserRequest.builder().user(user).skipVerification(true).build()).user();
  }

  public static String clientSecret(UUID applicationId) {
    return "secret-" + applicationId;
  }
}
