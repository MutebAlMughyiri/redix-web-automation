// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** What every list of the web that loads its next page as the person scrolls keeps to (redix-api #235 R5), read a row at a time, and Notifications' own pages, on a
 *  new manager's project made through the API. Each other list's next page is a case of its own class. */
public class PagedListsTest {
    /** Keeps one row as the number of rows person's lists read at a time, so each row after the first is a next page (redix-api #235 R9). */
    private static void readsARowAtATime(final @NotNull People.Person person) {
        given(Api.as(People.token(person))).body(Map.of("numberOfRows", 1)).put("/me/number-of-rows").then().statusCode(204);
    }

    /** The rows of list on page, under its heading, a group's heading left out. */
    private static @NotNull Locator rows(final @NotNull Page page, final @NotNull String list) {
        return page.locator("[id='" + list + ".rows'] > [id]");
    }

    @Test(description = "The next page of a searched list keeps its search", testName = "2a6d2849-3d89-44fc-bc2f-d2d51f214d3f", priority = 1, groups = "UC-017")
    public void theNextPageOfASearchedListKeepsItsSearch() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        List.of("Cement Co", "Steel Works", "Wood Co").forEach(name -> Ledger.addSupplier(kept, name));
        readsARowAtATime(kept.manager());
        final @NotNull Page page = Web.on(kept, "suppliers");
        Web.openSearch("suppliers");
        element("suppliers.search").fill(" Co");
        assertThat(rows(page, "suppliers")).hasText(new Pattern[]{Pattern.compile("Cement Co"), Pattern.compile("Wood Co")});
    }

    @Test(description = "Notifications shows every notification page after page, in the API's order and none twice", testName = "8778270e-9bae-4ee1-89ed-eb0216c03603", priority = 2, groups = "UC-036")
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

    @Test(description = "Notifications searched holds its page with the matches past a page of others, and the mark keeps the search", testName = "982d16f9-9ed3-433c-a2d6-dbf13df33e29", priority = 3,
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

    @Test(description = "The next page after a row its list no longer holds draws the list again from its first page", testName = "1d2018b7-ae92-4110-b496-7172bb0f2934", priority = 4,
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

    @Test(description = "The next page of a list is refused to whoever may not open it, and a list there is none of is not found", testName = "0c920173-61a4-43e3-bfd0-c3320a6845cc", priority = 5,
            groups = {"UC-017", "UC-020", "UC-032", "UC-064"})
    public void theNextPageOfAListIsRefusedToWhoeverMayNotOpenItAndAListThereIsNoneOfIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.atHome(kept, People.bare(kept, "seeSummary"));
        for (final @NotNull String list : List.of("suppliers", "contracts", "documents", "approvals", "reports", "joinRequests", "requests")) {
            assertEquals(page.request().get(Web.URL + "/next/" + list).status(), 403, list);
        }
        assertEquals(page.request().get(Web.URL + "/next/partners").status(), 404);
    }
}
