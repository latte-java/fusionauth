/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class SystemTest extends BaseFunctionalTest {
  private static final long MISSING_LOG_ID = Integer.MAX_VALUE;

  @Test
  public void auditLog_createReadSearch() {
    // Use case: an audit log entry is written, read back by the Id the server gave it with its old value a string and
    // its new value an object, and found by a search on the user who made the change.
    String user = unique("auditor") + "@functional.test";
    var auditLog = AuditLog.builder()
                           .insertUser(user)
                           .message("Changed a setting")
                           .reason("Functional test")
                           .oldValue("before")
                           .newValue(Map.of("setting", "after"))
                           .build();

    AuditLog created = client.createAuditLogWithId(AuditLogRequest.builder().auditLog(auditLog).build()).auditLog();
    expect(created)
        .hasElement(AuditLog::id)
        .hasElement(AuditLog::insertInstant)
        .hasValue(AuditLog::insertUser, user)
        .hasValue(AuditLog::message, "Changed a setting");
    expect(client.retrieveAuditLogWithId(created.id()).auditLog())
        .hasValue(AuditLog::reason, "Functional test")
        .hasValue(AuditLog::oldValue, "before")
        .hasValue(AuditLog::newValue, Map.of("setting", "after"));

    var search = AuditLogSearchRequest.builder().search(AuditLogSearchCriteria.builder().user(user).build()).build();
    expect(client.searchAuditLogsWithId(search))
        .hasValue(AuditLogSearchResponse::total, 1L)
        .hasValue(found -> found.auditLogs().getFirst().id(), created.id());
  }

  @Test
  public void auditLog_userAndMessageRequired() {
    // Use case: an audit log entry with no user and no message is refused as a validation failure that names both
    // fields.
    expectError(() -> client.createAuditLogWithId(AuditLogRequest.builder().auditLog(AuditLog.builder().build()).build()))
        .hasStatus(400)
        .hasFieldError("auditLog.insertUser")
        .hasFieldError("auditLog.message");
  }

  @Test
  public void eventLog_searchAndMissing() {
    // Use case: the event log can be searched, and reading an entry that does not exist returns nothing.
    var search = EventLogSearchRequest.builder().search(EventLogSearchCriteria.builder().numberOfResults(5).build()).build();
    expect(client.searchEventLogsWithId(search))
        .hasElement(EventLogSearchResponse::total)
        .hasElement(EventLogSearchResponse::eventLogs);

    assertNull(client.retrieveEventLogWithId(MISSING_LOG_ID));
    assertNull(client.retrieveAuditLogWithId(MISSING_LOG_ID));
  }

  @Test
  public void health_ok() {
    // Use case: the health check answers OK with no body while the server is up.
    assertEquals(client.retrieveSystemHealthWithId(), 200);
  }

  @Test
  public void reindex_startAndStatus() {
    // Use case: a reindex of the user index is accepted, and its status reads as accepted while it is still running
    // or, once it is done, as not found.
    assertEquals(client.reindexWithId(ReindexRequest.builder().index("fusionauth_user").build()), 202);
    assertTrue(Set.of(202, 404).contains(client.retrieveReindexStatusWithId()));
  }

  @Test
  public void status_ok() {
    // Use case: the status of a healthy server is returned with its version, its passing health checks and its
    // metrics.
    expect(client.retrieveSystemStatusWithId())
        .hasValue(StatusResponse::status, "Ok")
        .isNotEmpty(StatusResponse::version)
        .isNotEmpty(StatusResponse::healthChecks)
        .hasValue(status -> status.healthChecks().values().stream().allMatch(StatusHealthCheck::healthy), true)
        .isNotEmpty(StatusResponse::metrics);
  }

  @Test
  public void systemConfiguration_updateAndPatch() {
    // Use case: the system configuration is read, replaced with a different report time zone, and patched with custom
    // data, with the settings that were not sent to the patch left alone.
    SystemConfiguration original = client.retrieveSystemConfigurationWithId().systemConfiguration();
    expect(original)
        .isNotEmpty(SystemConfiguration::reportTimezone)
        .hasElement(SystemConfiguration::auditLogConfiguration)
        .hasElement(SystemConfiguration::corsConfiguration);

    try {
      // Replace, sending back everything else as it was
      String timezone = "America/Denver".equals(original.reportTimezone()) ? "Europe/Paris" : "America/Denver";
      var replacement = SystemConfiguration.builder()
                                           .auditLogConfiguration(original.auditLogConfiguration())
                                           .corsConfiguration(original.corsConfiguration())
                                           .eventLogConfiguration(original.eventLogConfiguration())
                                           .loginRecordConfiguration(original.loginRecordConfiguration())
                                           .reportTimezone(timezone)
                                           .tokenExchangeAuditLogConfiguration(original.tokenExchangeAuditLogConfiguration())
                                           .trustedProxyConfiguration(original.trustedProxyConfiguration())
                                           .uiConfiguration(original.uiConfiguration())
                                           .usageDataConfiguration(original.usageDataConfiguration())
                                           .webhookEventLogConfiguration(original.webhookEventLogConfiguration())
                                           .build();
      expect(client.updateSystemConfigurationWithId(request(replacement)).systemConfiguration())
          .hasValue(SystemConfiguration::reportTimezone, timezone)
          .hasValue(SystemConfiguration::auditLogConfiguration, original.auditLogConfiguration());

      // Patch a single field
      var patch = SystemConfiguration.builder().data(Map.of("tier", "gold")).build();
      expect(client.patchSystemConfigurationWithId(request(patch)).systemConfiguration())
          .hasValue(SystemConfiguration::reportTimezone, timezone)
          .hasValue(SystemConfiguration::data, Map.of("tier", "gold"));
    } finally {
      client.updateSystemConfigurationWithId(request(original));
    }

    expect(client.retrieveSystemConfigurationWithId().systemConfiguration())
        .hasValue(SystemConfiguration::reportTimezone, original.reportTimezone())
        .hasValue(SystemConfiguration::data, original.data());
  }

  @Test
  public void version_matchesServer() {
    // Use case: the server reports the version it is running.
    expect(client.retrieveVersionWithId())
        .isNotEmpty(VersionResponse::version);
  }

  @Test
  public void webhookEventLog_searchAndMissing() {
    // Use case: the webhook event log can be searched, and reading an event or an attempt that does not exist returns
    // nothing.
    var criteria = WebhookEventLogSearchCriteria.builder().numberOfResults(5).build();
    expect(client.searchWebhookEventLogsWithId(WebhookEventLogSearchRequest.builder().search(criteria).build()))
        .hasElement(WebhookEventLogSearchResponse::total)
        .hasElement(WebhookEventLogSearchResponse::webhookEventLogs);

    assertNull(client.retrieveWebhookEventLogWithId(UUID.randomUUID()));
    assertNull(client.retrieveWebhookAttemptLogWithId(UUID.randomUUID()));
  }

  private static SystemConfigurationRequest request(SystemConfiguration systemConfiguration) {
    return SystemConfigurationRequest.builder().systemConfiguration(systemConfiguration).build();
  }
}
