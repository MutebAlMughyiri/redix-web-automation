// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import io.restassured.specification.RequestSpecification;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The day's withdrawals notice on the web (redix-api #121, UC-076): its setting in Settings, and its bell row opening Entries on its day. */
public class DailyNoticeTest {
    private static final @NotNull ZoneId RIYADH = ZoneId.of("Asia/Riyadh");

    @Test(description = "UC-076 R6, R12: the day's notice set in Settings is kept, its line saying Off once it is turned off, and a time that is not HH:mm is refused with its words",
            testName = "3e8b5d27-9c1f-4a64-b2d0-7f5a9e1c4b86", priority = 1, groups = "Settings")
    public void theDailyNoticeSetOnTheWebIsKept() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.dailyNotice.subtitle")).hasText(Words.of("ar", "dailyNotice.line").replace("{0}", "00:00"));
        element("sharedSettings.dailyNotice").click();
        assertThat(element("dailyNotice.explain")).hasText(Words.of("ar", "dailyNotice.explain"));
        assertThat(element("dailyNotice.isOn.input")).isChecked();
        assertThat(element("dailyNotice.at")).hasValue("00:00");

        element("dailyNotice.isOn").click();
        element("dailyNotice.at").fill("21:15");
        element("dailyNotice.save").click();

        assertThat(element("sharedSettings.dailyNotice.subtitle")).hasText(Words.of("ar", "dailyNotice.off"));
        given(Api.as(People.token(kept.manager()))).get("/me/daily-notice").then().statusCode(200).body("isOn", equalTo(false)).body("at", equalTo("21:15"));
        final @NotNull APIResponse refused = page.request().post(Web.URL + "/daily-notice", RequestOptions.create().setForm(FormData.create().set("isOn", "true").set("at", "25:00")));
        assertTrue(refused.text().contains(Words.of("ar", "dailyNotice.invalidTime")), "the panel says why");
        given(Api.as(People.token(kept.manager()))).get("/me/daily-notice").then().statusCode(200).body("at", equalTo("21:15"));
    }

    @Test(description = "UC-076 R5, R7, R12: a day's notice opens Entries searched by the day entered, purchases and contractor payments, an entry dated earlier but entered that day in it",
            testName = "6b1d9f43-2e7a-4c85-a9f0-5d3c8b2e7a14", priority = 2, groups = "UC-036")
    public void aDaysNoticeOpensEntriesEnteredThatDay() throws InterruptedException {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        final @NotNull RequestSpecification manager = Api.as(People.token(kept.manager()));
        final @NotNull Instant at = Instant.now().plusSeconds(70).truncatedTo(ChronoUnit.MINUTES);
        given(manager).body(Map.of("isOn", true, "at", DateTimeFormatter.ofPattern("HH:mm").format(at.atZone(RIYADH)))).put("/me/daily-notice").then().statusCode(204);
        final @NotNull Instant deadline = at.plusSeconds(30);
        while (Instant.now().isBefore(deadline) && given(manager).get("/notifications").then().statusCode(200).extract().jsonPath().getList("findAll { it.kind == 'dayWithdrawals' }").isEmpty()) {
            Thread.sleep(1000);
        }
        final @NotNull String day = LocalDate.ofInstant(at.minus(1, ChronoUnit.MINUTES), RIYADH).toString();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());

        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.dayWithdrawals"))).click();

        assertThat(element("web.tab.entries")).hasAttribute("aria-selected", "true");
        assertThat(element("entries.enteredFrom")).hasValue(day);
        assertThat(element("entries.enteredTo")).hasValue(day);
        assertThat(element("entries.kind.purchase.input")).isChecked();
        assertThat(element("entries.kind.contractorPayment.input")).isChecked();
        assertThat(element("entries.kind.revenue.input")).not().isChecked();
        assertThat(element("entries.row." + kept.entryIds().get(0))).isVisible();
    }
}
