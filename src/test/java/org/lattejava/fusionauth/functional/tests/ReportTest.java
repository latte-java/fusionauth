/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class ReportTest extends BaseFunctionalTest {
  private static final long DAY = Duration.ofDays(1).toMillis();

  @Test
  public void activeUsers_dailyAndMonthly() {
    // Use case: the daily and monthly active user reports for a period are returned, for every application and for
    // a single one.
    Application application = fixtures.application();
    long end = System.currentTimeMillis() + DAY;
    long start = end - 40 * DAY;

    expect(client.retrieveDailyActiveReportWithId(null, start, end, null))
        .hasElement(DailyActiveUserReportResponse::total)
        .hasElement(DailyActiveUserReportResponse::dailyActiveUsers);
    expect(client.retrieveDailyActiveReportWithId(application.id(), start, end, List.of("email")))
        .hasValue(DailyActiveUserReportResponse::total, 0L);
    expect(client.retrieveMonthlyActiveReportWithId(null, start, end, null))
        .hasElement(MonthlyActiveUserReportResponse::total)
        .hasElement(MonthlyActiveUserReportResponse::monthlyActiveUsers);
  }

  @Test
  public void activeUsers_periodRequired() {
    // Use case: a report requested without a period is refused as a validation failure that names both ends of it.
    expectError(() -> client.retrieveDailyActiveReportWithId(null, null, null, null))
        .hasStatus(400)
        .hasFieldError("start")
        .hasFieldError("end");
  }

  @Test
  public void loginsAndRegistrations_countNewUser() {
    // Use case: after a user registers for a new application and logs in, the registration and login reports for that
    // application are returned, and the login report can be narrowed to the user. The server counts in the background,
    // so the totals are not checked.
    Application application = fixtures.application();
    User user = fixtures.user();
    fixtures.registration(user, application);
    client.loginPingWithId(user.id(), application.id(), null);
    long end = System.currentTimeMillis() + DAY;
    long start = end - 2 * DAY;

    expect(client.retrieveRegistrationReportWithId(application.id(), start, end, null))
        .hasElement(RegistrationReportResponse::total)
        .hasElement(RegistrationReportResponse::hourlyCounts);
    expect(client.retrieveReportLogin(application.id(), null, start, end, List.of("email", "username"), null))
        .hasElement(LoginReportResponse::total)
        .hasElement(LoginReportResponse::hourlyCounts);
    expect(client.retrieveReportLogin(null, null, start, end, null, user.id()))
        .hasElement(LoginReportResponse::total);
  }

  @Test
  public void totals_byApplication() {
    // Use case: the totals report has global registration counts and an entry per application, and leaves out the
    // part it is asked to exclude.
    Application application = fixtures.application();
    fixtures.registration(fixtures.user(), application);

    expect(client.retrieveTotalReportWithExcludesWithId(null))
        .hasElement(TotalsReportResponse::globalRegistrations)
        .hasElement(TotalsReportResponse::totalGlobalRegistrations)
        .hasElement(totals -> totals.applicationTotals().get(application.id().toString()).totalRegistrations());
    expect(client.retrieveTotalReportWithExcludesWithId(List.of("applicationTotals")))
        .hasElement(TotalsReportResponse::globalRegistrations)
        .isEmpty(TotalsReportResponse::applicationTotals);
  }
}
