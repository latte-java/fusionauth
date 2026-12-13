/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.tests;

import org.lattejava.fusionauth.domain.Error;

import module java.base;
import module java.net.http;
import module org.lattejava.fusionauth;
import module org.testng;

public class FusionAuthClientTest {
  private static final String API_KEY = "33052c8a-c283-4e96-9d2a-eb1215c69f8f-not-for-prod";
  private static final String BASE_URL = "http://localhost:9014";

  private FusionAuthClient client;

  @BeforeClass
  public void checkServer() throws Exception {
    try (HttpClient http = HttpClient.newHttpClient()) {
      HttpResponse<String> r = http.send(
          HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/api/status")).timeout(Duration.ofSeconds(3)).build(),
          HttpResponse.BodyHandlers.ofString()
      );
      if (r.statusCode() != 200) {
        throw new SkipException("FusionAuth not healthy at " + BASE_URL + " (status " + r.statusCode() + ")");
      }
    } catch (IOException e) {
      throw new SkipException("FusionAuth not reachable at " + BASE_URL + "; start the local Docker Compose first");
    }

    client = new FusionAuthClient(API_KEY, BASE_URL);
  }

  @Test
  public void applicationCrudRoundTrip() {
    UUID id = UUID.randomUUID();
    Application app = Application.builder().name("IT-" + id).build();

    ApplicationResponse created = client.createApplicationWithId(id, ApplicationRequest.builder().application(app).build());
    Assert.assertEquals(created.application().name(), "IT-" + id);

    ApplicationResponse fetched = client.retrieveApplicationWithId(id, null);
    Assert.assertNotNull(fetched.application());
    Assert.assertEquals(fetched.application().id(), id);
    Assert.assertEquals(fetched.application().name(), "IT-" + id);

    Application renamed = Application.builder().name("IT-renamed-" + id).build();
    ApplicationResponse updated = client.updateApplicationWithId(id, null, ApplicationRequest.builder().application(renamed).build());
    Assert.assertEquals(updated.application().name(), "IT-renamed-" + id);

    // hardDelete=true: FusionAuth soft-deletes (deactivates) by default, which leaves the application
    // retrievable; a hard delete removes it so a subsequent retrieve returns 404, which the client maps to null.
    client.deleteApplicationWithId(id, true, null);

    Assert.assertNull(client.retrieveApplicationWithId(id, null), "hard-deleted application should return null (404)");
  }

  // Verifies searchUsersByIdsWithId emits a repeated query param (ids=a&ids=b) that the live API
  // honors: create two users, search by both Ids, and expect both back.
  @Test
  public void searchUsersByIdsUsesRepeatedQueryParam() {
    UUID id1 = UUID.randomUUID();
    UUID id2 = UUID.randomUUID();
    client.createUserWithId(id1, userRequest("it-" + id1 + "@example.com"));
    client.createUserWithId(id2, userRequest("it-" + id2 + "@example.com"));

    try {
      SearchResponse response = client.searchUsersByIdsWithId(List.of(id1, id2), null, null, null, null, null);
      Assert.assertNotNull(response);
      Assert.assertEquals(response.total(), Long.valueOf(2));
      Set<UUID> returned = response.users().stream().map(User::id).collect(Collectors.toSet());
      Assert.assertEquals(returned, Set.of(id1, id2));
    } finally {
      UserDeleteSingleRequest delete = UserDeleteSingleRequest.builder().build();
      client.deleteUserWithId(id1, true, delete);
      client.deleteUserWithId(id2, true, delete);
    }
  }

  // FusionAuth can take over ten seconds to accept a new application as an OAuth client when another application was
  // hard deleted just before it, as the other tests here do. An unknown-client answer is retried until it clears.
  private DeviceResponse startDeviceGrant(String clientId, String clientSecret) throws InterruptedException {
    var request = CreateDeviceAuthorizeRequest.builder().client_id(clientId).client_secret(clientSecret).scope("openid").build();
    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (true) {
      try {
        return client.createDevice_authorize(request);
      } catch (FusionAuthException e) {
        if (e.status != 401 || System.nanoTime() > deadline) {
          throw e;
        }
        Thread.sleep(250);
      }
    }
  }

  private static UserRequest userRequest(String email) {
    return UserRequest.builder()
                      .user(User.builder().email(email).password("password").build())
                      .build();
  }

  @Test
  public void retrievesDefaultApplicationById() {
    ApplicationResponse response = client.retrieveApplicationWithId(UUID.fromString("3c219e58-ed0e-4b18-ad48-f4f92793ae32"), null);
    Assert.assertNotNull(response);
    Assert.assertNotNull(response.application());
  }

  @Test
  public void returnsNullOnMissingApplication() {
    ApplicationResponse response = client.retrieveApplicationWithId(UUID.fromString("00000000-0000-0000-0000-0000000000ff"), null);
    Assert.assertNull(response, "a missing application should return null (404)");
  }

  @Test
  @SuppressWarnings("deprecation")
  public void deprecatedOperationNameDelegatesToItsReplacement() {
    // Use case: an operation name kept as a deprecated alias returns the same result as the name that replaced it.
    KeySearchResponse current = client.searchKeysByParametersWithId(null, null, null, 1, null, 0);
    KeySearchResponse deprecated = client.searchKeys(null, null, null, 1, null, 0);

    Assert.assertNotNull(current.total());
    Assert.assertEquals(deprecated.total(), current.total());
    Assert.assertEquals(deprecated.keys().size(), 1);
    Assert.assertEquals(deprecated.keys().getFirst().id(), current.keys().getFirst().id());
  }

  @Test
  public void deviceGrantCompletesThroughFormEncodedEndpoints() throws Exception {
    // Use case: a caller with its own device approval UI drives the whole Device Authorization Grant through the
    // form-encoded OAuth endpoints, and the device ends up with an access token for the user who approved it.
    UUID applicationId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    String email = "it-" + userId + "@example.com";
    OAuth2Configuration oauth = OAuth2Configuration.builder()
                                                   .deviceVerificationURL("https://example.com/device")
                                                   .enabledGrants(Set.of(GrantType.device_code, GrantType.password))
                                                   .build();
    Application application = Application.builder().name("IT-device-" + applicationId).oauthConfiguration(oauth).build();
    ApplicationResponse created = client.createApplicationWithId(applicationId, ApplicationRequest.builder().application(application).build());
    Assert.assertEquals(created.application().oauthConfiguration().enabledGrants(), Set.of(GrantType.device_code, GrantType.password));
    String clientId = created.application().oauthConfiguration().clientId();
    String clientSecret = created.application().oauthConfiguration().clientSecret();
    client.createUserWithId(userId, userRequest(email));

    try {
      // The device starts the grant
      DeviceResponse device = startDeviceGrant(clientId, clientSecret);
      Assert.assertNotNull(device.device_code());
      Assert.assertNotNull(device.user_code());

      // The approval UI looks up the code the user typed
      DeviceUserCodeResponse pending = client.createDeviceUserCode(
          CreateDeviceUserCodeRequest.builder().client_id(clientId).client_secret(clientSecret).user_code(device.user_code()).build());
      Assert.assertEquals(pending.user_code(), device.user_code());
      Assert.assertEquals(pending.client_id(), clientId);

      // The user signs in and approves the device
      AccessToken userToken = client.createToken(
          CreateTokenRequest.builder().client_id(clientId).client_secret(clientSecret).grant_type(GrantType.password)
                            .username(email).password("password").build());
      Assert.assertNotNull(userToken.access_token());

      DeviceApprovalResponse approval = client.createDeviceApprove(
          CreateDeviceApproveRequest.builder().client_id(clientId).client_secret(clientSecret)
                                    .token(userToken.access_token()).user_code(device.user_code()).build());
      Assert.assertEquals(approval.deviceGrantStatus(), "Approved");
      Assert.assertEquals(approval.userId(), userId);

      // The device exchanges its code for a token
      AccessToken deviceToken = client.createToken(
          CreateTokenRequest.builder().client_id(clientId).client_secret(clientSecret)
                            .grant_type(GrantType.device_code).device_code(device.device_code()).build());
      Assert.assertNotNull(deviceToken.access_token());
      Assert.assertEquals(deviceToken.userId(), userId);

      Assert.assertNotNull(client.createIntrospect(
          CreateIntrospectRequest.builder().client_id(clientId).client_secret(clientSecret).token(deviceToken.access_token()).build()));
    } finally {
      client.deleteUserWithId(userId, true, UserDeleteSingleRequest.builder().build());
      client.deleteApplicationWithId(applicationId, true, null);
    }
  }

  @Test
  public void formEncodedEndpointFailureCarriesTheOAuthError() {
    // Use case: an OAuth endpoint rejects the request, and the exception carries the status and the OAuth error body
    // even though that body is not the standard errors object.
    try {
      client.createToken(CreateTokenRequest.builder().client_id("not-a-client").grant_type(GrantType.password)
                                           .username("nobody@example.com").password("password").build());
      Assert.fail("expected FusionAuthException for the unknown client");
    } catch (FusionAuthException e) {
      Assert.assertEquals(e.status, 401);
      Assert.assertTrue(e.rawBody.contains("invalid_client"), e.rawBody);
    }
  }

  // Verifies Errors.fieldErrors deserializes as a typed Map<String, List<Error>>: creating an
  // application with no name yields a 400 whose fieldErrors are keyed by field path ("application.name").
  @Test
  public void fieldValidationErrorsDeserializeAsTypedMap() {
    UUID id = UUID.randomUUID();
    try {
      var req = ApplicationRequest.builder()
                                  .application(Application.builder().build())
                                  .build();
      client.createApplicationWithId(id, req);
      Assert.fail("expected FusionAuthException for the missing application name");
    } catch (FusionAuthException e) {
      Assert.assertEquals(e.status, 400);
      Assert.assertNotNull(e.errors, "errors body should parse: " + e.rawBody);
      Map<String, List<Error>> fieldErrors = e.errors.fieldErrors();
      Assert.assertNotNull(fieldErrors);
      List<Error> nameErrors = fieldErrors.get("application.name");
      Assert.assertNotNull(nameErrors, "expected a field error keyed by application.name: " + fieldErrors);
      Assert.assertFalse(nameErrors.isEmpty());
      Assert.assertNotNull(nameErrors.getFirst().code());
    }
  }
}
