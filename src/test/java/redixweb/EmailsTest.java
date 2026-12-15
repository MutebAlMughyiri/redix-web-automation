// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;

/** The notices mailed on the web (redix-api #124, UC-077): Settings' email, a tick for each kind the bell tells, and the welcome's bell row. */
public class EmailsTest {
    @Test(description = "UC-077 R2, R7: Settings' email ticks the welcome and the day's withdrawals until changed, each kind named as the bell names it, and keeps what is ticked",
            testName = "ccf348e0-7d64-4bee-9427-ecb03e66461b", priority = 1, groups = "UC-077")
    public void theEmailChoicesSetOnTheWebAreKept() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.emails.subtitle")).hasText(Words.of("ar", "emails.line").replace("{0}", "2"));
        element("sharedSettings.emails").click();
        assertThat(element("emails.explain")).hasText(Words.of("ar", "emails.explain"));
        assertThat(element("emails.notProven")).isHidden();
        assertThat(element("emails.kind.entrySubmitted")).hasText(Words.of("ar", "notifications.entrySubmitted"));
        assertThat(element("emails.kind.addedToProject.input")).isChecked();
        assertThat(element("emails.kind.dayWithdrawals.input")).isChecked();
        assertThat(element("emails.kind.entrySubmitted.input")).not().isChecked();

        element("emails.kind.entrySubmitted").click();
        element("emails.kind.entryApproved").click();
        element("emails.kind.addedToProject").click();
        element("emails.save").click();

        assertThat(element("sharedSettings.emails.subtitle")).hasText(Words.of("ar", "emails.line").replace("{0}", "3"));
        final @NotNull List<String> mailed = given(Api.as(People.token(kept.manager()))).get("/me/emails").then().statusCode(200).extract().jsonPath()
                .getList("kinds.findAll { it.byEmail }.kind");
        assertEquals(mailed, List.of("entrySubmitted", "entryApproved", "dayWithdrawals"));
    }

    @Test(description = "UC-077 R3: the bell welcomes a person added to a project, and opening it brings the project's Home in front", testName = "1b25d174-8993-4d09-9cc8-98bff4fb7ca3",
            priority = 2, groups = "UC-077")
    public void theWelcomeOpensTheProjectsHome() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person added = People.in(kept);
        final @NotNull Page page = Web.page();
        Web.signIn(added);
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.addedToProject"))).click();
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        assertThat(element("home.title")).isVisible();
    }

    @Test(description = "UC-077 R3: a notice's emailed link opens its notification on the web, after the sign-in when no one is signed in", testName = "11c9d795-6240-43b7-a855-6a313f871a6b",
            priority = 3, groups = "UC-077")
    public void aNoticesEmailedLinkOpensItsNotificationAfterTheSignIn() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        given(Api.as(People.token(People.in(kept, "rejectEntries")))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + kept.entryIds().get(0) + "/reject")
                .then().statusCode(200);
        final @NotNull String notice = given(Api.as(People.token(kept.manager()))).get("/notifications").then().statusCode(200).extract().path("find { it.kind == 'entryRejected' }.id");
        final @NotNull Page page = Web.page();
        page.navigate("/notification/" + notice + "/open");
        Web.signIn(kept.manager());
        assertThat(element("web.tab.entries")).hasAttribute("aria-selected", "true");
        assertThat(element("entry.reason")).hasText("Wrong amount");
    }
}
