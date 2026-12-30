// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Admin;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The web's lists that load the next page as the person scrolls (redix-api #235 R5), each read a row at a time, on a new manager's project made through the
 *  API. The entries' and the histories' own cases are in EntriesTest and HistoryTest. */
public class PagedListsTest {
    /** The path of kept's project in the API. */
    private static @NotNull String pathOf(final @NotNull Ledger.Kept kept) {
        return "/projects/" + kept.projectId();
    }

    /** Keeps one row as the number of rows person's lists read at a time, so each row after the first is a next page (redix-api #235 R9). */
    private static void readsARowAtATime(final @NotNull People.Person person) {
        given(Api.as(People.token(person))).body(Map.of("numberOfRows", 1)).put("/me/number-of-rows").then().statusCode(204);
    }

    /** The rows of list on page, under its heading, a group's heading left out. */
    private static @NotNull Locator rows(final @NotNull Page page, final @NotNull String list) {
        return page.locator("[id='" + list + ".rows'] > [id]");
    }

    /** That kept's manager, reading a row at a time, is shown on list, page after page, every row the API's list at path answers in one page, by its key, in its
     *  order, no row twice (redix-api #235 R13), at least atLeast of them, and that no mark is left to ask for more. */
    private static void showsEveryRow(final @NotNull Ledger.Kept kept, final @NotNull String list, final @NotNull String path, final @NotNull String key, final int atLeast) {
        final @NotNull List<String> kepts = given(Api.as(People.token(kept.manager()))).get(path + "?take=50").then().statusCode(200).extract().jsonPath().getList(key).stream()
                .map(String::valueOf).toList();
        assertTrue(kepts.size() >= atLeast, "the list holds " + kepts.size());
        readsARowAtATime(kept.manager());
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem(list);
        assertThat(rows(page, list)).hasCount(kepts.size());
        assertThat(element(list + ".next")).hasCount(0);
        final @NotNull List<?> shown = (List<?>) rows(page, list).evaluateAll("rows => rows.map(row => row.id.split('.').at(-1))");
        assertEquals(shown, kepts);
    }

    @Test(description = "Suppliers shows every supplier page after page, in the API's order and none twice", testName = "62deb6d1-0656-45ad-ab4a-bf6a246fb90c", priority = 1, groups = "UC-017")
    public void suppliersShowsEverySupplierPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        List.of("Cement Co", "Steel Co", "Wood Co").forEach(name -> Ledger.addSupplier(kept, name));
        showsEveryRow(kept, "suppliers", pathOf(kept) + "/suppliers", "id", 3);
    }

    @Test(description = "The next page of a searched list keeps its search", testName = "2a6d2849-3d89-44fc-bc2f-d2d51f214d3f", priority = 2, groups = "UC-017")
    public void theNextPageOfASearchedListKeepsItsSearch() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        List.of("Cement Co", "Steel Works", "Wood Co").forEach(name -> Ledger.addSupplier(kept, name));
        readsARowAtATime(kept.manager());
        final @NotNull Page page = Web.on(kept, "suppliers");
        Web.openSearch("suppliers");
        element("suppliers.search").fill(" Co");
        assertThat(rows(page, "suppliers")).hasText(new Pattern[]{Pattern.compile("Cement Co"), Pattern.compile("Wood Co")});
    }

    @Test(description = "Contracts shows every contract page after page, in the API's order and none twice", testName = "7660c522-2102-4e66-b632-094afc037b4f", priority = 3, groups = "UC-020")
    public void contractsShowsEveryContractPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        List.of("Earthworks", "Plumbing", "Painting").forEach(name -> Ledger.addContractToExcavation(kept, name, 100));
        showsEveryRow(kept, "contracts", pathOf(kept) + "/contracts", "id", 3);
    }

    @Test(description = "Documents shows every document page after page, in the API's order and none twice, each group headed once", testName = "e2579835-e979-4221-9f0b-484a4a255e5c", priority = 4,
            groups = "UC-064")
    public void documentsShowsEveryDocumentPageAfterPageInTheApisOrderAndNoneTwiceEachGroupHeadedOnce() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (final @NotNull String name : List.of("Land deed", "Building permit", "Site plan")) {
            given(Api.as(People.token(kept.manager()))).contentType("multipart/form-data").multiPart("name", name).multiPart("group", "Permits")
                    .multiPart("file", "document.pdf", new byte[]{0x25, 0x50, 0x44, 0x46}, "application/pdf").post(pathOf(kept) + "/documents").then().statusCode(200);
        }
        showsEveryRow(kept, "documents", pathOf(kept) + "/documents", "id", 3);
        assertThat(Web.current().locator("[id^='documents.groupHeading.']")).hasText(new String[]{"Permits"});
    }

    @Test(description = "Approvals shows every waiting entry page after page, in the API's order and none twice", testName = "f06e6fcc-9be8-4aef-a7fe-71d1d475eb76", priority = 5, groups = "UC-032")
    public void approvalsShowsEveryWaitingEntryPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100, 200, 300));
        showsEveryRow(kept, "approvals", pathOf(kept) + "/entries/pending", "id", 3);
    }

    @Test(description = "Reports shows every periodic report page after page, in the API's order and none twice", testName = "55d18325-9799-4c09-a689-a83c9fd61173", priority = 6, groups = "UC-053")
    public void reportsShowsEveryPeriodicReportPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (int number = 1; number <= 3; number++) {
            given(Api.as(People.token(kept.manager()))).post(pathOf(kept) + "/periodic-reports").then().statusCode(200);
        }
        showsEveryRow(kept, "reports", pathOf(kept) + "/periodic-reports", "number", 3);
    }

    @Test(description = "Join requests shows every request page after page, in the API's order and none twice", testName = "9fab9fad-befc-4a3d-8d2c-3f1a0c86fe10", priority = 7, groups = "UC-075")
    public void joinRequestsShowsEveryRequestPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (int joiner = 1; joiner <= 3; joiner++) {
            given(Api.as(People.token(People.newcomer()))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201);
        }
        showsEveryRow(kept, "joinRequests", pathOf(kept) + "/join-requests", "id", 3);
    }

    @Test(description = "Permission requests shows every request page after page, in the API's order and none twice", testName = "13b9c14d-3f3d-433e-9ac4-2d1b31d2b6ea", priority = 8, groups = "UC-007")
    public void permissionRequestsShowsEveryRequestPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (int asker = 1; asker <= 3; asker++) {
            given(Api.as(People.token(People.in(kept)))).body(Map.of("gives", List.of("transferMoney"), "takes", List.of(), "reason", "I move the money"))
                    .post(pathOf(kept) + "/permission-requests").then().statusCode(201);
        }
        showsEveryRow(kept, "requests", pathOf(kept) + "/permission-requests", "id", 3);
    }

    @Test(description = "Notifications shows every notification page after page, in the API's order and none twice", testName = "8778270e-9bae-4ee1-89ed-eb0216c03603", priority = 9, groups = "UC-036")
    public void notificationsShowsEveryNotificationPageAfterPageInTheApisOrderAndNoneTwice() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (int joiner = 1; joiner <= 3; joiner++) {
            given(Api.as(People.token(People.newcomer()))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201);
        }
        final @NotNull List<String> told = given(Api.as(People.token(kept.manager()))).get("/notifications?take=50").then().statusCode(200).extract().jsonPath().getList("id");
        assertTrue(told.size() >= 3, "the manager is told of " + told.size());
        readsARowAtATime(kept.manager());
        final @NotNull Page page = Web.atHome(kept);
        element("web.notifications").click();
        assertThat(rows(page, "notifications")).hasCount(told.size());
        assertThat(element("notifications.next")).hasCount(0);
        assertEquals((List<?>) rows(page, "notifications").evaluateAll("rows => rows.map(row => row.id.split('.').at(-1))"), told);
    }

    @Test(description = "Notifications searched holds its page with the matches past a page of others, and the mark keeps the search", testName = "982d16f9-9ed3-433c-a2d6-dbf13df33e29", priority = 13,
            groups = "UC-036")
    public void notificationsSearchedHoldsItsPageWithTheMatchesPastAPageOfOthersAndTheMarkKeepsTheSearch() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        for (int joiner = 1; joiner <= 2; joiner++) {
            given(Api.as(People.token(People.newcomer()))).body(Map.of("projectId", kept.projectId())).post("/join-requests").then().statusCode(201);
        }
        final @NotNull JsonPath told = given(Api.as(People.token(kept.manager()))).get("/notifications?take=50").then().statusCode(200).extract().jsonPath();
        final @NotNull String approved = told.getString("find { it.kind == 'projectApproved' }.id");
        readsARowAtATime(kept.manager());
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull String found = page.request().get(Web.URL + "/tab/notifications?text=" + URLEncoder.encode(Words.of("ar", "notifications.projectApproved"),
                StandardCharsets.UTF_8)).text();
        assertTrue(found.contains("notifications.row." + approved + "\""), "the match, older than both requests to join");
        assertEquals(found.split("class=\"next-page\"", -1).length, 2, "a full page asks for the next");
        assertTrue(found.contains("before=" + approved + "&amp;text="), "the mark keeps the search");
    }

    @Test(description = "The next page after a row its list no longer holds draws the list again from its first page", testName = "1d2018b7-ae92-4110-b496-7172bb0f2934", priority = 10,
            groups = {"UC-017", "UC-036"})
    public void theNextPageAfterARowItsListNoLongerHoldsDrawsTheListAgainFromItsFirstPage() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addSupplier(kept, "Cement Co");
        final @NotNull Page page = Web.atHome(kept);
        for (final @NotNull String list : List.of("suppliers", "notifications")) {
            final @NotNull APIResponse again = page.request().get(Web.URL + "/next/" + list + "?before=" + UUID.randomUUID());
            assertEquals(again.status(), 200, list);
            assertEquals(again.headers().get("hx-retarget"), "[id='web.content']", list);
            assertTrue(again.text().contains("id=\"" + list + ".rows\""), list);
        }
    }

    @Test(description = "The next page of a list is refused to whoever may not open it, and a list there is none of is not found", testName = "0c920173-61a4-43e3-bfd0-c3320a6845cc", priority = 11,
            groups = {"UC-017", "UC-020", "UC-032", "UC-064"})
    public void theNextPageOfAListIsRefusedToWhoeverMayNotOpenItAndAListThereIsNoneOfIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.atHome(kept, People.bare(kept, "seeSummary"));
        for (final @NotNull String list : List.of("suppliers", "contracts", "documents", "approvals", "reports", "joinRequests", "requests")) {
            assertEquals(page.request().get(Web.URL + "/next/" + list).status(), 403, list);
        }
        assertEquals(page.request().get(Web.URL + "/next/partners").status(), 404);
    }

    @Test(description = "Registered projects' next page holds the projects after the one before names, for whoever approves projects alone", testName = "25776840-83eb-4cab-80a0-75192b0893eb",
            priority = 12, groups = "UC-006")
    public void registeredProjectsNextPageHoldsTheProjectsAfterTheOneBeforeNamesForWhoeverApprovesProjectsAlone() {
        final @NotNull List<String> registered = Stream.of("Project A", "Project B").map(name -> given(Api.as(People.token(People.newcomer())))
                .body(Map.of("name", name, "startDate", LocalDate.now().toString(), "units", List.of("A1"), "description", "")).post("/projects").then().statusCode(201)
                .extract().<String>path("id")).toList();
        final @NotNull String next = Web.URL + "/next/registered?take=50&before=" + registered.getFirst();
        final @NotNull Page admin = Web.page();
        Web.signIn(Admin.email());
        final @NotNull String after = admin.request().get(next).text();
        assertTrue(after.contains("registered.card." + registered.getLast()), "the project registered after it");
        assertFalse(after.contains("registered.card." + registered.getFirst()), "the project it names");
        final @NotNull Page manager = Web.atHome(Ledger.withNoEntries());
        final @NotNull String refused = manager.request().get(next).text();
        assertTrue(refused.contains(Words.needs("approveProjects")), "what it needs");
        assertFalse(refused.contains("registered.card."), "no project");
    }
}
