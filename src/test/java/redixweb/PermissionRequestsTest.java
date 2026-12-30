// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.ArrayList;
import com.microsoft.playwright.Locator;
import redix.support.Api;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;
import static io.restassured.RestAssured.given;

/** The web's My permissions, Ask for permissions and Permission requests (redix-api #112, #173), on a new manager's project made through the API. */
public class PermissionRequestsTest {
    /** Asks, from My permissions, to give up Generate reports, with reason. */
    private static void askToGiveUpGeneratingReports(final @NotNull String reason) {
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.send")).isDisabled();
        element("permissionRequest.generateReports.input").uncheck();
        element("permissionRequest.send").click();
        element("permissionRequest.reason").fill(reason);
        element("permissionRequest.save").click();
        assertThat(element("myPermissions.notice")).hasText(Words.of("ar", "permissionRequests.sent"));
    }

    /** The id of the one request Permission requests lists on page, opened there. */
    private static @NotNull String waitingRequest(final @NotNull Page page) {
        Web.openItem("requests");
        return page.locator("[id^='permissionRequests.reject.']").getAttribute("id").substring("permissionRequests.reject.".length());
    }

    @Test(description = "Ask for permissions sends a request, My permissions says it waits, and Withdraw takes it back", testName = "8d2c7b51-3e4a-4f6b-9c1d-7a5e2f8b0c63",
            priority = 1, groups = "UC-008")
    public void askForPermissionsSendsARequestMyPermissionsSaysItWaitsAndWithdrawTakesItBack() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        assertThat(element("myPermissions.generateReports.input")).isChecked();
        askToGiveUpGeneratingReports("Reports are someone else's");
        assertThat(element("myPermissions.request")).containsText(Words.of("ar", "permissionRequests.waiting"));
        assertThat(element("myPermissions.request")).containsText("Reports are someone else's");
        element("myPermissions.withdraw").click();
        assertThat(element("myPermissions.notice")).hasText(Words.of("ar", "permissionRequests.withdrawn"));
        assertThat(element("myPermissions.request")).isHidden();
    }

    @Test(description = "A request rejected with its reason is said rejected; one approved changes the permissions", testName = "4f9e1a27-6b3c-4d8e-a5f2-0c7b9d3e6a14",
            priority = 2, groups = "UC-008")
    public void aRequestRejectedWithItsReasonIsSaidRejectedOneApprovedChangesThePermissions() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "myPermissions");
        askToGiveUpGeneratingReports("Reports are someone else's");
        Web.openItem("requests");
        page.locator("[id^='permissionRequests.reject.']").click();
        element("permissionRequests.rejectReason").fill("Keep them for now");
        element("permissionRequests.rejectSend").click();
        assertThat(element("permissionRequests.empty")).isVisible();
        Web.openItem("myPermissions");
        assertThat(element("myPermissions.request")).containsText("Keep them for now");
        askToGiveUpGeneratingReports("Reports are someone else's");
        Web.openItem("requests");
        page.locator("[id^='permissionRequests.approve.']").click();
        assertThat(element("permissionRequests.empty")).isVisible();
        Web.openItem("myPermissions");
        assertThat(element("myPermissions.generateReports.input")).not().isChecked();
    }

    @Test(description = "A request never asks for a server-wide permission nor for reading the project", testName = "cad2a5d4-1ed3-44a7-bf10-2105aa06efdd", priority = 3, groups = "UC-007")
    public void aRequestNeverAsksForAServerWidePermissionNorForReadingTheProject() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.generateReports.input")).isVisible();
        assertThat(element("permissionRequest.approveProjects.input")).hasCount(0);
        assertThat(element("permissionRequest.changeVatRate.input")).hasCount(0);
        assertThat(element("permissionRequest.readProject.input")).isDisabled();
    }

    @Test(description = "A request starts from what the person holds so it asks only for what they lack", testName = "43576d5a-8f56-4f3b-836a-b558e0e68440", priority = 4, groups = "UC-007")
    public void aRequestStartsFromWhatThePersonHoldsSoItAsksOnlyForWhatTheyLack() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        assertThat(element("myPermissions.generateReports.input")).isChecked();
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.generateReports.input")).isChecked();
    }

    @Test(description = "A request gives up only a permission the person holds", testName = "638e8ee2-c7fb-4dd1-b0fc-e571e14f091e", priority = 5, groups = "UC-007")
    public void aRequestGivesUpOnlyAPermissionThePersonHolds() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        assertThat(element("myPermissions.removeApprovedEntries.input")).not().isChecked();
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.removeApprovedEntries.input")).not().isChecked();
    }

    @Test(description = "A request asks for a reason", testName = "3a1aa4b6-dfd9-432e-9675-17d6db7a39db", priority = 6, groups = "UC-007")
    public void aRequestAsksForAReason() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        element("myPermissions.ask").click();
        element("permissionRequest.generateReports.input").uncheck();
        element("permissionRequest.send").click();
        assertTrue(Web.refuses("permissionRequest.reason"), "no reason");
        element("permissionRequest.reason").fill("Reports are someone else's");
        assertFalse(Web.refuses("permissionRequest.reason"), "a reason");
    }

    @Test(description = "A request's reason holds the API's longest reason", testName = "8903fe52-956f-4de6-9938-47c6759e0382", priority = 7, groups = "UC-007")
    public void aRequestsReasonHoldsTheApisLongestReason() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        element("myPermissions.ask").click();
        element("permissionRequest.generateReports.input").uncheck();
        element("permissionRequest.send").click();
        assertThat(element("permissionRequest.reason")).hasAttribute("maxlength", Limits.of("permissionReasonMaxLength"));
    }

    @Test(description = "A request that changes nothing cannot be sent", testName = "ee6dbef5-2e5d-4718-bc5f-6d2e6e06df84", priority = 8, groups = "UC-007")
    public void aRequestThatChangesNothingCannotBeSent() {
        Web.on(Ledger.withNoEntries(), "myPermissions");
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.send")).isDisabled();
        element("permissionRequest.generateReports.input").uncheck();
        assertThat(element("permissionRequest.send")).isEnabled();
        element("permissionRequest.generateReports.input").check();
        assertThat(element("permissionRequest.send")).isDisabled();
    }

    @Test(description = "My permissions keeps the tables' heading over their ticks", testName = "88cacb77-eee1-4c79-82be-591d2fc41635", priority = 9, groups = "UC-007")
    public void myPermissionsKeepsTheTablesHeadingOverTheirTicks() {
        Web.on(Ledger.withEntries(List.of(1200), List.of()), "myPermissions");
        final @NotNull BoundingBox heading = element("tables.heading").boundingBox(), ticks = element("tables.ticks").boundingBox();
        assertTrue(ticks.y >= heading.y + heading.height && ticks.y < heading.y + heading.height + 40, "the ticks start under the heading");
        assertTrue(ticks.x < heading.x + heading.width && heading.x < ticks.x + ticks.width, "the ticks stand in the heading's column");
    }

    @Test(description = "A member asks to be given a permission they lack, and My permissions says what the request adds", testName = "d764f7d8-b7f4-4bed-9f85-bf6bca2a6af3", priority = 10,
            groups = "UC-008")
    public void aMemberAsksToBeGivenAPermissionTheyLackAndMyPermissionsSaysWhatTheRequestAdds() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept), "myPermissions");
        assertThat(element("myPermissions.generateReports.input")).not().isChecked();
        element("myPermissions.ask").click();
        element("permissionRequest.generateReports.input").check();
        element("permissionRequest.send").click();
        element("permissionRequest.reason").fill("I prepare the monthly report");
        element("permissionRequest.save").click();
        assertThat(element("myPermissions.notice")).hasText(Words.of("ar", "permissionRequests.sent"));
        assertThat(element("myPermissions.request")).containsText(Words.of("ar", "permissionRequests.gives").replace("{0}", Words.of("ar", "permissions.generateReports")));
    }

    @Test(description = "A request or a rejection sent with no reason is refused by its address, saying the reason is needed", testName = "163493f2-e73a-45fa-8f7c-a3d9ac56a21b", priority = 11,
            groups = "UC-008")
    public void aRequestOrARejectionSentWithNoReasonIsRefusedByItsAddressSayingTheReasonIsNeeded() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "myPermissions");
        final @NotNull RequestOptions noReason = RequestOptions.create().setForm(FormData.create().set("reason", ""));
        final @NotNull String asked = page.request().post(Web.URL + "/permission-request", noReason).text();
        assertTrue(asked.contains(Words.of("ar", "permissionRequests.reasonRequired")), asked);
        askToGiveUpGeneratingReports("Reports are someone else's");
        final @NotNull String rejected = page.request().post(Web.URL + "/permission-request/" + waitingRequest(page) + "/reject", noReason).text();
        assertTrue(rejected.contains("permissionRequests.rejectRefusal"), rejected);
        assertTrue(rejected.contains(Words.of("ar", "permissionRequests.reasonRequired")), rejected);
    }

    @Test(description = "Deciding a request without its permission, one that is not waiting, an unknown decision, and withdrawing outside a project are refused by their addresses",
            testName = "bcc4cadc-55e2-4cea-a1fa-6d34b80e642d", priority = 12, groups = "UC-008")
    public void decidingARequestWithoutItsPermissionOneThatIsNotWaitingAnUnknownDecisionAndWithdrawingOutsideAProjectAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page managers = Web.on(kept, "myPermissions");
        askToGiveUpGeneratingReports("Reports are someone else's");
        final @NotNull String waiting = waitingRequest(managers);
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        assertEquals(managers.request().get(Web.URL + "/details/permission-request/" + elsewhere + "/reject").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/permission-request/" + elsewhere + "/approve").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/permission-request/" + waiting + "/archive").status(), 404);
        final @NotNull Page member = Web.on(kept, People.in(kept), "myPermissions");
        assertEquals(member.request().get(Web.URL + "/details/permission-request/" + waiting + "/reject").status(), 404);
        assertEquals(member.request().post(Web.URL + "/permission-request/" + waiting + "/approve").status(), 403);
        final @NotNull Page outside = Web.page();
        Web.signIn(People.newcomer());
        assertEquals(outside.request().post(Web.URL + "/permission-request/withdraw").status(), 404);
        assertEquals(waitingRequest(Web.atHome(kept)), waiting);
    }

    @Test(description = "Scrolling to the end of Permission requests adds the requests after the last one shown, and the mark goes once none is left",
            testName = "8b8daa36-1391-467c-b1ba-f67c5daa0902", priority = 13, groups = "UC-008")
    public void scrollingToTheEndOfPermissionRequestsAddsTheRequestsAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> asking = new ArrayList<>();
        for (int number = 0; number <= People.NUMBER_OF_ROWS; number++) {
            final @NotNull People.Person member = People.in(kept);
            given(Api.as(People.token(member))).body(Map.of("gives", List.of("generateReports"), "reason", "I prepare the monthly report"))
                    .post("/projects/" + kept.projectId() + "/permission-requests").then().statusCode(201);
            asking.add(member.displayName());
        }
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("requests");
        assertThat(element("permissionRequests.title")).isVisible();
        Web.inAShortWindow();
        final @NotNull Locator names = page.locator("li[id^='permissionRequests.row.'] > strong");
        assertThat(names).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("requests");
        assertEquals(names.allInnerTexts(), asking);
        assertThat(element("requests.next")).hasCount(0);
    }
}
