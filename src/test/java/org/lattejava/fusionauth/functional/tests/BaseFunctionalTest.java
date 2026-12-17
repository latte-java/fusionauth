/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module java.net.http;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

/**
 * Base class for the functional suite. Every test runs against the FusionAuth that {@code latte functional} starts
 * from {@code src/test/fusionauth}, and the constants here mirror that stack's kickstart file.
 * <p>
 * The suite is opt-in: this class puts every test in the {@code functional} group, which {@code latte test} excludes.
 * <p>
 * A test calls the client directly, exactly as an application would. The harness only helps on either side of that
 * call: {@link #fixtures} sets up the data the test needs but is not about, and {@link #expect} and
 * {@link #expectError} assert on what came back.
 * <p>
 * Tests do not clean up. The server is thrown away after the run, and every name and Id is unique, so what one test
 * leaves behind cannot affect another.
 */
@Test(groups = "functional")
public abstract class BaseFunctionalTest {
  public static final String ADMIN_EMAIL = "admin@functional.test";

  public static final UUID ADMIN_USER_ID = UUID.fromString("f0000000-0000-4000-8000-000000000002");

  public static final String API_KEY = "functional-0b9c1f6e-7a44-4c52-9d0e-not-for-prod";

  public static final String BASE_URL = "http://localhost:9015";

  public static final UUID DEFAULT_TENANT_ID = UUID.fromString("f0000000-0000-4000-8000-000000000001");

  public static final String PASSWORD = "functional-password";

  protected final FusionAuthClient client = new FusionAuthClient(API_KEY, BASE_URL, new ResponseRecorder(), Duration.ofSeconds(30));

  protected final Fixtures fixtures = new Fixtures(client);

  @BeforeClass(alwaysRun = true)
  public void requireServer() throws Exception {
    try (HttpClient http = HttpClient.newHttpClient()) {
      var request = HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/api/status")).timeout(Duration.ofSeconds(5)).build();
      assertEquals(http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode(), 200);
    } catch (IOException e) {
      fail("FusionAuth is not reachable at [" + BASE_URL + "]. Run the suite with [latte functional], which starts it.", e);
    }
  }

  /**
   * Starts a chain of assertions on a record the client returned, which must not be null.
   */
  protected static <T> RecordAsserter<T> expect(T actual) {
    return new RecordAsserter<>(actual);
  }

  /**
   * Runs a call the server is expected to refuse and starts a chain of assertions on the refusal.
   */
  protected static ErrorAsserter expectError(Runnable call) {
    try {
      call.run();
    } catch (FusionAuthException e) {
      return new ErrorAsserter(e);
    }
    throw new AssertionError("The call succeeded but was expected to be refused");
  }

  /**
   * Runs a call to a feature that needs a paid license. The suite's FusionAuth has none unless one is supplied, and
   * then the server refuses these calls. That refusal skips the test; any other failure is a real one.
   */
  protected static <T> T licensed(Supplier<T> call) {
    try {
      return call.get();
    } catch (FusionAuthException e) {
      String body = e.rawBody == null ? "" : e.rawBody;
      if (body.contains("NotLicensed") || body.contains("not_licensed") || body.contains("[notLicensed]")) {
        throw new SkipException("This feature needs a FusionAuth license.");
      }
      throw e;
    }
  }

  protected static String unique(String prefix) {
    return prefix + "-" + UUID.randomUUID();
  }
}
