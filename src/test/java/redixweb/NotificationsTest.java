// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Admin;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The web's Notifications (redix-api #175, UC-036), for a new manager whose project the admin approved through the API. */
public class NotificationsTest {
    @Test(description = "A project's approval shows in Notifications, counted in the top bar, and opening it brings the project list in front, as the app's notification does",
            testName = "7e3a1c5b-9d4f-4b2e-a6c8-2d0f5b9e3a71", priority = 1, groups = "UC-036")
    public void aProjectsApprovalShowsInNotificationsCountedInTheTopBarAndOpeningItBringsTheProjectListInFrontAsTheAppsNotificationDoes() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        assertThat(element("web.notifications.count")).hasText("1");
        element("web.notifications").click();
        assertThat(element("notifications.title")).isVisible();
        final @NotNull Locator approval = page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.projectApproved")));
        assertThat(approval).hasClass("unread");
        approval.click();
        assertThat(element("projects.title")).isVisible();
        assertThat(element("projects.card." + kept.projectId())).isVisible();
        assertThat(element("web.notifications.count")).isHidden();
    }

    @Test(description = "The unread count keeps its name for a screen reader once a notification is opened", testName = "c0c518d8-94d1-4cd1-9795-37d7144ce531", priority = 2, groups = "UC-036")
    public void theUnreadCountKeepsItsNameForAScreenReaderOnceANotificationIsOpened() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        given(Api.as(People.token(People.newcomer()))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201);
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        final @NotNull Locator count = element("web.notifications.count");
        assertThat(count).hasText("2");
        assertThat(count).hasAttribute("aria-label", Words.of("ar", "notifications.title"));
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.projectApproved"))).click();
        assertThat(count).hasText("1");
        assertThat(count).hasAttribute("aria-label", Words.of("ar", "notifications.title"));
    }

    @Test(description = "A notification about an entry opens Entries with the entry in the details panel", testName = "b586b31a-b4da-4822-aadb-a0773aa78bb5", priority = 3, groups = "UC-036")
    public void aNotificationAboutAnEntryOpensEntriesWithTheEntryInTheDetailsPanel() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        given(Api.as(People.token(People.in(kept, "rejectEntries")))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + kept.entryIds().get(0) + "/reject")
                .then().statusCode(200);
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.entryRejected"))).click();
        assertThat(element("web.tab.entries")).hasAttribute("aria-selected", "true");
        assertThat(element("entry.reason")).hasText("Wrong amount");
    }

    @Test(description = "A request to join opens Join requests with the request in its list, as the app's notification does", testName = "cfd93f93-f850-4e3c-966a-d945c1f0f0d1", priority = 4, groups = "UC-036")
    public void aRequestToJoinOpensJoinRequestsWithTheRequestInItsList() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person person = People.newcomer();
        final @NotNull String request = given(Api.as(People.token(person))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201).extract().path("id");
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.joinRequested"))).click();
        assertThat(element("web.tab.joinRequests")).hasAttribute("aria-selected", "true");
        assertThat(element("joinRequests.row." + request + ".title")).hasText(person.displayName());
    }

    @Test(description = "A join approved opens the project's Home for the person let in, as the app's notification does", testName = "8a9b3584-9eaa-4463-b901-d026b27371f9", priority = 5, groups = "UC-036")
    public void aJoinApprovedOpensTheProjectsHomeForThePersonLetIn() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person person = People.newcomer();
        final @NotNull String request = given(Api.as(People.token(person))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201).extract().path("id");
        given(Api.as(People.token(kept.manager()))).body(Map.of()).post("/projects/" + kept.projectId() + "/join-requests/" + request + "/approve").then().statusCode(200);
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.joinRequestApproved"))).click();
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        assertThat(element("home.title")).isVisible();
    }

    @Test(description = "A rejected request to join, about a project the person may not open, stays on Notifications once opened; one that is not theirs is refused by its address",
            testName = "09828548-af40-44fb-8937-5c82cd4a75f7", priority = 6, groups = "UC-036")
    public void aRejectedRequestToJoinAboutAProjectThePersonMayNotOpenStaysOnNotificationsOnceOpenedOneThatIsNotTheirsIsRefusedByItsAddress() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person person = People.newcomer();
        final @NotNull String request = given(Api.as(People.token(person))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201).extract().path("id");
        given(Api.as(People.token(kept.manager()))).body(Map.of("reason", "We are full this year")).post("/projects/" + kept.projectId() + "/join-requests/" + request + "/reject")
                .then().statusCode(200);
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("web.notifications").click();
        final @NotNull Locator rejected = page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.joinRequestRejected")));
        assertThat(rejected).hasClass("unread");
        rejected.click();
        assertThat(element("notifications.title")).isVisible();
        assertThat(rejected).not().hasClass("unread");
        assertEquals(page.request().post(Web.URL + "/notification/" + UUID.randomUUID() + "/open").status(), 404);
    }

    @Test(description = "UC-066: a project registered shows in the admin's Notifications, and opening it brings Registered projects in front with the project in its list, as the app's notification does",
            testName = "12b4d663-4a8b-4505-bc78-ff2b20ac851a", priority = 7, groups = "UC-066")
    public void aProjectRegisteredShowsInTheAdminsNotificationsAndOpeningItBringsRegisteredProjectsInFront() {
        final @NotNull String pending = given(Api.as(People.token(People.newcomer()))).body(Map.of("name", "Project " + People.tag(), "startDate", LocalDate.now().toString(),
                "units", List.of("A1"), "description", "")).post("/projects").then().statusCode(201).extract().path("id");
        final @NotNull String told = given(Api.asAdmin()).get("/notifications").then().statusCode(200).extract().path("find { it.projectId == '" + pending + "' }.id");
        Web.page();
        Web.signIn(Admin.email());
        element("web.notifications").click();
        assertThat(element("notifications.row." + told + ".title")).hasText(Words.of("ar", "notifications.projectRegistered"));
        element("notifications.row." + told).click();
        assertThat(element("web.tab.registered")).hasAttribute("aria-selected", "true");
        assertThat(element("registered.card." + pending)).isVisible();
    }

    @Test(description = "The welcome says in Notifications only that the person was added, the long text on how to sign in left to its email (the owner, 28 Dec 2026)",
            testName = "5d96b316-eac9-4bb5-9707-b588e9c4a9fe", priority = 8, groups = "UC-036")
    public void theWelcomeSaysOnlyThatThePersonWasAdded() {
        final @NotNull People.Person person = People.inAProject();
        final @NotNull String told = given(Api.as(People.token(person))).get("/notifications").then().statusCode(200).extract().path("find { it.kind == 'addedToProject' }.id");
        Web.page();
        Web.signIn(person.email());
        element("web.notifications").click();
        assertThat(element("notifications.row." + told + ".title")).hasText(Words.of("ar", "notifications.addedToProject"));
        assertThat(element("notifications.row." + told + ".title")).not().hasText(Words.of("ar", "notifications.addedToProjectEmail"));
    }

    @Test(description = "The unread count in the top bar is asked again every minute, counting what was told since without a click (the owner, 28 Dec 2026)",
            testName = "10931471-39d8-4596-a5c1-c5a570c07d27", priority = 9, groups = "UC-036")
    public void theUnreadCountIsAskedAgainEveryMinute() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        page.clock().install();
        Web.signIn(kept.manager());
        assertThat(element("web.notifications.count")).hasText("1");
        given(Api.as(People.token(People.newcomer()))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201);
        assertThat(element("web.notifications.count")).hasText("1");
        page.clock().fastForward("01:00");
        assertThat(element("web.notifications.count")).hasText("2");
    }

    @Test(description = "The count asked every minute never renews a session, so the web's 10 minutes unused still end it: with its access token run out it answers nothing and sets no cookie (decisions, 25 Nov 2026)",
            testName = "08bbef3b-2401-4edb-a71a-de1c5b34e944", priority = 10, groups = "UC-036")
    public void theCountAskedEveryMinuteNeverRenewsASession() {
        Web.page();
        Web.signIn(People.inAProject());
        given().baseUri(Web.URL).cookie("redix_refresh", Web.cookie("redix_refresh")).header("HX-Request", "true").get("/notifications/count")
                .then().statusCode(204).header("Set-Cookie", nullValue());
    }

    @Test(description = "A notification about an entry names it by its number in Notifications, never its amount (the owner, 28 Dec 2026)",
            testName = "adf8cfec-0fba-4fe2-a7f8-073cf364e5aa", priority = 11, groups = "UC-036")
    public void aNotificationAboutAnEntryNamesItsNumberNeverItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        final @NotNull String entry = kept.entryIds().get(0);
        given(Api.as(People.token(People.in(kept, "rejectEntries")))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + entry + "/reject")
                .then().statusCode(200);
        final @NotNull String manager = People.token(kept.manager());
        final int number = given(Api.as(manager)).get("/projects/" + kept.projectId() + "/entries/" + entry).then().statusCode(200).extract().path("entry.number");
        final @NotNull String told = given(Api.as(manager)).get("/notifications").then().statusCode(200).extract().path("find { it.kind == 'entryRejected' }.id");
        Web.page();
        Web.signIn(kept.manager());
        element("web.notifications").click();
        assertThat(element("notifications.row." + told + ".title")).hasText(Words.of("ar", "notifications.entryRejectedNumbered").replace("{0}", String.valueOf(number)));
        assertThat(element("notifications.row." + told + ".title")).not().containsText("250");
    }

    @Test(description = "UC-036: an approved entry removed opens the project's Home for whoever recorded it, the entry read no more (the owner, 28 Dec 2026)",
            testName = "bcb38155-0877-42ad-be6f-0bbfc064216e", priority = 12, groups = "UC-036")
    public void anApprovedEntryRemovedOpensTheProjectsHome() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(250), List.of());
        final @NotNull String entry = kept.entryIds().get(0);
        final int number = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/" + entry).then().statusCode(200).extract().path("entry.number");
        given(Api.as(People.token(People.in(kept, "seeReports", "removeApprovedEntries")))).delete("/projects/" + kept.projectId() + "/entries/" + entry).then().statusCode(200);
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.entryRemovedNumbered").replace("{0}", String.valueOf(number))))
                .click();
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        assertThat(element("home.title")).isVisible();
    }

    @Test(description = "UC-036: permissions changed by a manager open My permissions, as the app's notification does (the owner, 28 Dec 2026)",
            testName = "e00067c7-8b50-439b-9991-f13ddc4214a2", priority = 13, groups = "UC-036")
    public void permissionsChangedOpenMyPermissions() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person person = People.in(kept);
        People.give(kept, person, "approveEntries");
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("web.notifications").click();
        page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.permissionsChanged"))).click();
        assertThat(element("web.tab.myPermissions")).hasAttribute("aria-selected", "true");
    }

    @Test(description = "UC-036: a removal from a project, which the person may open no more, stays on Notifications once opened (the owner, 28 Dec 2026)",
            testName = "63a59270-e883-47c7-be79-17ee3a846a06", priority = 14, groups = "UC-036")
    public void aRemovalFromAProjectStaysOnNotificationsOnceOpened() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person person = People.in(kept);
        People.take(kept, person, "readProject");
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("web.notifications").click();
        final @NotNull Locator removed = page.locator("tr[id^='notifications.row.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "notifications.removedFromProject")));
        assertThat(removed).hasClass("unread");
        removed.click();
        assertThat(element("notifications.title")).isVisible();
        assertThat(removed).not().hasClass("unread");
    }

    @Test(description = "redix-api #232 R1: a notification's link marks nothing when only read, and the page it draws opens the notification by the POST that marks it",
            testName = "0ce1d714-a3a3-4511-a139-f99328c53f89", priority = 15, groups = "#232")
    public void aNotificationsLinkMarksNothingWhenOnlyReadAndThePageItDrawsOpensItByThePostThatMarksIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        given(Api.as(People.token(People.in(kept, "rejectEntries")))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + kept.entryIds().get(0) + "/reject")
                .then().statusCode(200);
        final @NotNull String notice = given(Api.as(People.token(kept.manager()))).get("/notifications").then().statusCode(200).extract().path("find { it.kind == 'entryRejected' }.id");
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        assertEquals(page.request().get(Web.URL + "/notification/" + notice + "/open").status(), 200);
        assertEquals(isRead(kept, notice), false);
        page.navigate("/notification/" + notice + "/open");
        assertThat(element("entry.reason")).hasText("Wrong amount");
        assertEquals(isRead(kept, notice), true);
    }

    /** Whether the manager of kept has opened the notification notice, as the API's Notifications says. */
    private static boolean isRead(final @NotNull Ledger.Kept kept, final @NotNull String notice) {
        return given(Api.as(People.token(kept.manager()))).get("/notifications").then().statusCode(200).extract().path("find { it.id == '" + notice + "' }.isRead");
    }

    @Test(description = "The next page after a notification the person does not have draws Notifications again from its first page", testName = "2fadf871-6edf-4fb0-b13e-f2c0fc577eec",
            priority = 16, groups = "UC-036")
    public void theNextPageAfterANotificationThePersonDoesNotHaveDrawsNotificationsAgainFromItsFirstPage() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull APIResponse changed = Web.atHome(kept).request().get(Web.URL + "/next/notifications?before=" + UUID.randomUUID());
        assertEquals(changed.status(), 200);
        assertEquals(changed.headers().get("hx-retarget"), "[id='web.content']");
        assertTrue(changed.text().contains("id=\"notifications.title\"") && changed.text().contains(Words.of("ar", "notifications.projectApproved")), changed.text());
    }

    @Test(description = "UC-036, the owner 31 Dec 2026: with one project open, the top bar counts what another project of the person's told them, and Notifications names that project, not the open one",
            testName = "1258c2f7-1c8e-4014-9dc2-0b037da67bff", priority = 17, groups = "UC-036")
    public void withOneProjectOpenTheTopBarCountsWhatAnotherProjectToldAndNotificationsNamesThatProjectNotTheOpenOne() {
        final @NotNull Ledger.Kept open = Ledger.withNoEntries();
        final @NotNull Ledger.Kept other = Ledger.emptyOf(open.manager());
        Web.atHome(open);
        assertThat(element("web.notifications.count")).hasText("2");
        element("web.notifications").click();
        final @NotNull Map<String, Object> told = approvalOf(other);
        final @NotNull Locator where = element("notifications.row." + told.get("id") + ".subtitle");
        assertThat(where).containsText((String) told.get("projectName"));
        assertThat(where).not().containsText((String) approvalOf(open).get("projectName"));
    }

    /** The approval of kept's project its manager was told, as the API's Notifications answers it. */
    private static @NotNull Map<String, Object> approvalOf(final @NotNull Ledger.Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/notifications").then().statusCode(200).extract()
                .path("find { it.projectId == '" + kept.projectId() + "' && it.kind == 'projectApproved' }");
    }
}
