// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** Notifications' next pages and what every list's next page is refused by (redix-api #235 R5), on a new manager's project made through the API. Each other list's
 *  next page is a case of its own class. */
public class PagedListsTest {
    /** Keeps one row as the number of rows person's lists read at a time, so each row after the first is a next page (redix-api #235 R9). */
    private static void readsARowAtATime(final @NotNull People.Person person) {
        given(Api.as(People.token(person))).body(Map.of("numberOfRows", 1)).put("/me/number-of-rows").then().statusCode(204);
    }

    /** The rows of Notifications on page. */
    private static @NotNull Locator rows(final @NotNull Page page) {
        return page.locator("[id='notifications.rows'] > [id]");
    }

    @Test(description = "Notifications shows every notification page after page, in the API's order and none twice", testName = "8778270e-9bae-4ee1-89ed-eb0216c03603", priority = 1, groups = "UC-036")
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
        assertThat(rows(page)).hasCount(told.size());
        assertThat(element("notifications.next")).hasCount(0);
        assertEquals((List<?>) rows(page).evaluateAll("rows => rows.map(row => row.id.split('.').at(-1))"), told);
    }

    @Test(description = "Notifications searched holds its page with the matches past a page of others, and the mark keeps the search", testName = "982d16f9-9ed3-433c-a2d6-dbf13df33e29", priority = 2,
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

    @Test(description = "The next page of a list is refused to whoever may not open it, and a list there is none of is not found", testName = "0c920173-61a4-43e3-bfd0-c3320a6845cc", priority = 3,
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
