// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import io.restassured.path.json.JsonPath;
import io.restassured.specification.RequestSpecification;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.People.Person;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The web's Access existing project, the person's requests in the project menu, Join requests and Copy UUID (UC-075, redix-api #202). */
public class JoinAProjectTest {
    private static @NotNull RequestSpecification as(final @NotNull Person person) {
        return Api.as(People.token(person));
    }

    /** Asks, as person through the API, to join kept's project, and answers the request's id. */
    private static @NotNull String asked(final @NotNull Person person, final @NotNull Ledger.Kept kept) {
        return given(as(person)).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201).extract().path("id");
    }

    private static @NotNull List<String> mine(final @NotNull Person person) {
        return given(as(person)).get("/join-requests/mine").then().statusCode(200).extract().path("id");
    }

    /** Signs person in and opens the project menu. */
    private static void onTheProjectMenu(final @NotNull Person person) {
        Web.page();
        Web.signIn(person);
        element("web.project").click();
        assertThat(element("web.projects")).isVisible();
    }

    /** Signs kept's manager in on Join requests of their project. */
    private static void onJoinRequests(final @NotNull Ledger.Kept kept) {
        Web.on(kept, "joinRequests");
    }

    @Test(description = "Access existing project sends a UUID, a malformed one refused before sending, and the menu shows it waiting with no name", testName = "1702ea37-3b0b-41ce-87dd-897d7c0c16c7",
            priority = 1, groups = "UC-075")
    public void accessExistingProjectSendsAUuidAMalformedOneRefusedBeforeSendingAndTheMenuShowsItWaitingWithNoName() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        onTheProjectMenu(person);
        element("projects.join").click();
        assertThat(element("joinProject.hint")).isVisible();

        element("joinProject.projectId").fill("01a2530c-41f9");
        element("joinProject.send").click();
        assertTrue(Web.refuses("joinProject.projectId"), "the browser sent a malformed UUID");
        assertEquals(mine(person), List.of(), "a malformed UUID was sent");

        element("joinProject.projectId").fill(kept.projectId());
        element("joinProject.send").click();
        assertThat(element("joinProject.notice")).hasText(Words.of("ar", "joinProject.sent"));
        final @NotNull String request = mine(person).getFirst();
        element("web.project").click();
        final @NotNull Locator row = element("projects.joinRequest." + request + ".text");
        assertThat(row).containsText(Words.of("ar", "projects.joinWaiting"));
        assertThat(row).containsText(kept.projectId());
        assertThat(element("web.projects." + kept.projectId())).hasCount(0);
    }

    @Test(description = "The user manager finds the request in Join requests, and someone who may not see join requests finds the item gray",
            testName = "23044afc-3132-4c15-a039-3a75c3b7d8e0", priority = 2, groups = "UC-075")
    public void theUserManagerFindsTheRequestInJoinRequestsAndSomeoneWhoMayNotSeeJoinRequestsFindsTheItemGray() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        onJoinRequests(kept);
        assertThat(element("joinRequests.row." + request + ".title")).hasText(person.displayName());
        assertThat(element("joinRequests.row." + request + ".subtitle")).containsText(person.email());

        final @NotNull Person member = People.in(kept);
        Web.atHome(kept, member);
        assertThat(element("web.item.joinRequests")).hasAttribute("aria-disabled", "true");
        assertThat(element("web.item.joinRequests")).hasAttribute("title", Words.needs("seeJoinRequests"));
    }

    @Test(description = "Approving with ticks lets the person in holding what was ticked", testName = "b4035e4a-daac-4159-8191-14198be65da2", priority = 3, groups = "UC-075")
    public void approvingWithTicksLetsThePersonInHoldingWhatWasTicked() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        onJoinRequests(kept);
        element("joinRequests.approve." + request).click();
        assertThat(element("joinRequest.person.name")).hasText(person.displayName());
        assertThat(element("joinRequest.readProject.input")).isChecked();
        element("joinRequest.roleName").fill("Site engineer");
        element("joinRequest.recordEntries.input").check();
        element("joinRequest.approve").click();

        assertThat(element("joinRequests.notice")).hasText(Words.of("ar", "joinRequest.approved").replace("{0}", person.displayName()));
        assertThat(element("joinRequests.empty")).isVisible();
        final @NotNull List<String> held = given(as(person)).get("/projects").then().statusCode(200).extract()
                .path("find { it.id == '" + kept.projectId() + "' }.permissions");
        assertTrue(held.contains("recordEntries") && held.contains("readProject"), "held after approval: " + held);
    }

    @Test(description = "A rejection's reason shows on the person's row until dismissed", testName = "1ab22f5b-f065-46aa-a707-304332d84065", priority = 4, groups = "UC-075")
    public void aRejectionsReasonShowsOnThePersonsRowUntilDismissed() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        onJoinRequests(kept);
        element("joinRequests.reject." + request).click();
        element("joinRequests.rejectReason").fill("We are full this year");
        element("joinRequests.rejectSend").click();
        assertThat(element("joinRequests.notice")).hasText(Words.of("ar", "joinRequest.rejected").replace("{0}", person.displayName()));
        assertThat(element("joinRequests.empty")).isVisible();

        onTheProjectMenu(person);
        assertThat(element("projects.joinRequest." + request + ".text")).containsText("We are full this year");
        element("projects.joinRequest." + request + ".dismiss").click();
        assertThat(element("projects.joinRequest." + request)).hasCount(0);
        assertEquals(mine(person), List.of());
    }

    @Test(description = "Withdraw takes a waiting request back", testName = "841c23f7-75bc-4a41-b1ef-03ff69b1876e", priority = 5, groups = "UC-075")
    public void withdrawTakesAWaitingRequestBack() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        onTheProjectMenu(person);
        element("projects.joinRequest." + request + ".withdraw").click();
        assertThat(element("projects.joinRequest." + request)).hasCount(0);
        assertEquals(mine(person), List.of());
    }

    @Test(description = "Copy UUID puts the project's UUID on the clipboard and says so, for a member holding nothing else", testName = "250e9c50-9f78-4e9c-a06d-532364dd2f14",
            priority = 6, groups = "UC-075")
    public void copyUuidPutsTheProjectsUuidOnTheClipboardAndSaysSoForAMemberHoldingNothingElse() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person member = People.in(kept);
        final @NotNull Page page = Web.on(kept, member, "projectInfo");
        page.context().grantPermissions(List.of("clipboard-read", "clipboard-write"));
        assertThat(element("projectInfo.projectId")).hasText(kept.projectId());
        assertThat(element("projectInfo.idCopied")).isHidden();

        element("projectInfo.copyId").click();
        assertThat(element("projectInfo.idCopied")).hasText(Words.of("ar", "projectInfo.idCopied"));
        assertEquals(page.evaluate("() => navigator.clipboard.readText()"), kept.projectId());
    }

    @Test(description = "Approving keeps the role name typed and the table left unticked", testName = "83a1d522-f690-42f1-9e8b-34136e745d1f", priority = 7, groups = "UC-075")
    public void approvingKeepsTheRoleNameTypedAndTheTableLeftUnticked() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        onJoinRequests(kept);
        element("joinRequests.approve." + request).click();
        element("joinRequest.roleName").fill("Site engineer");
        Web.current().locator("label[id^='tables.table.']").filter(new Locator.FilterOptions().setHasText("Partner A")).locator("input").uncheck();
        element("joinRequest.approve").click();
        assertThat(element("joinRequests.empty")).isVisible();
        final @NotNull JsonPath held = new JsonPath(given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/users").then().statusCode(200).extract().asString());
        final @NotNull String in = "find { it.email == '" + person.email() + "' }.projects.find { it.projectId == '" + kept.projectId() + "' }";
        assertEquals(held.getString(in + ".roleName"), "Site engineer");
        assertEquals(held.getList(in + ".unseenTables").size(), 1);
    }

    @Test(description = "Access existing project says why a project that does not exist cannot be joined", testName = "8c49c480-559f-40b5-9bd2-cd9759c91ccb", priority = 8, groups = "UC-075")
    public void accessExistingProjectSaysWhyAProjectThatDoesNotExistCannotBeJoined() {
        final @NotNull Person person = People.newcomer();
        onTheProjectMenu(person);
        element("projects.join").click();
        element("joinProject.projectId").fill(UUID.randomUUID().toString());
        element("joinProject.send").click();
        assertThat(element("web.content")).containsText(Words.of("ar", "joinProject.noSuchProject"));
        assertEquals(mine(person), List.of());
    }

    @Test(description = "A join request is refused by its address with no reason, signed out, outside the project, without the permission to decide it, or once it is not waiting",
            testName = "39a6b492-a58a-4983-bd78-29c06b162ec6", priority = 9, groups = "UC-075")
    public void aJoinRequestIsRefusedByItsAddressWithNoReasonSignedOutOutsideTheProjectWithoutThePermissionToDecideItOrOnceItIsNotWaiting() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull String request = asked(People.newcomer(), kept);
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull Page managers = Web.on(kept, "joinRequests");
        assertTrue(managers.request().get(Web.URL + "/tab/joinRequest?request=" + elsewhere).text().contains("joinRequests.title"), "Join requests in its place");
        assertEquals(managers.request().get(Web.URL + "/details/join-request/" + elsewhere + "/reject").status(), 404);
        final @NotNull String noReason = managers.request().post(Web.URL + "/join-request/" + request + "/reject", RequestOptions.create().setForm(FormData.create().set("reason", "")))
                .text();
        assertTrue(noReason.contains(Words.of("ar", "permissionRequests.reasonRequired")), noReason);
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        assertEquals(member.request().post(Web.URL + "/join-request/" + request + "/approve").status(), 403);
        final @NotNull Page outsider = Web.page();
        Web.signIn(People.newcomer());
        assertEquals(outsider.request().post(Web.URL + "/join-request/" + request + "/approve").status(), 404);
        assertTrue(Web.page().request().post(Web.URL + "/join-request/" + request + "/reject").text().contains("signIn.login"), "signed out");
        Web.on(kept, "joinRequests");
        assertThat(element("joinRequests.row." + request + ".title")).isVisible();
    }

    @Test(description = "A join approved with a role name past fifty characters is refused, the person still waiting", testName = "e8b001b9-efff-4b90-aee4-fd640be33da0", priority = 10, groups = "UC-075")
    public void aJoinApprovedWithARoleNamePastFiftyCharactersIsRefusedThePersonStillWaiting() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull Person person = People.newcomer();
        final @NotNull String request = asked(person, kept);
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("roleName", "r".repeat(51)).set("permission", "readProject"));
        assertTrue(page.request().post(Web.URL + "/join-request/" + request + "/approve", typed).text().contains(Words.of("ar", "users.invalidRoleName")));
        assertEquals(mine(person), List.of(request));
    }

    @Test(description = "Scrolling to the end of Join requests adds the requests after the last one shown, and the mark goes once none is left",
            testName = "5e9d04ca-1ce5-435a-bd5e-357e3ccd1ab0", priority = 11, groups = "UC-075")
    public void scrollingToTheEndOfJoinRequestsAddsTheRequestsAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.empty();
        final @NotNull List<String> requests = IntStream.rangeClosed(0, People.NUMBER_OF_ROWS).mapToObj(number -> "joinRequests.row." + asked(People.newcomer(), kept)).toList();
        final @NotNull Page page = Web.on(kept, "joinRequests");
        Web.inAShortWindow();
        final @NotNull Locator rows = page.locator("li[id^='joinRequests.row.']");
        assertThat(rows).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("joinRequests");
        assertEquals(rows.evaluateAll("rows => rows.map(row => row.id)"), requests);
        assertThat(element("joinRequests.next")).hasCount(0);
    }
}
