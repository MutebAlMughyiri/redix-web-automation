// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's My permissions, Ask for permissions and Permission requests (redix-api #112, #173), on a new manager's project made through the API. */
public class PermissionRequestsTest {
    /** My permissions of kept's project, signed in as its manager. */
    private static @NotNull Page onMyPermissions(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("myPermissions");
        assertThat(element("myPermissions.title")).isVisible();
        return page;
    }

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

    @Test(description = "Ask for permissions sends a request, My permissions says it waits, and Withdraw takes it back", testName = "8d2c7b51-3e4a-4f6b-9c1d-7a5e2f8b0c63",
            priority = 1)
    public void askForPermissionsSendsARequestMyPermissionsSaysItWaitsAndWithdrawTakesItBack() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("myPermissions.generateReports.input")).isChecked();
        askToGiveUpGeneratingReports("Reports are someone else's");
        assertThat(element("myPermissions.request")).containsText(Words.of("ar", "permissionRequests.waiting"));
        assertThat(element("myPermissions.request")).containsText("Reports are someone else's");
        element("myPermissions.withdraw").click();
        assertThat(element("myPermissions.notice")).hasText(Words.of("ar", "permissionRequests.withdrawn"));
        assertThat(element("myPermissions.request")).isHidden();
    }

    @Test(description = "A request rejected with its reason is said rejected; one approved changes the permissions", testName = "4f9e1a27-6b3c-4d8e-a5f2-0c7b9d3e6a14",
            priority = 2)
    public void aRequestRejectedWithItsReasonIsSaidRejectedOneApprovedChangesThePermissions() {
        final @NotNull Page page = onMyPermissions(Ledger.withEntries(List.of(), List.of()));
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

    @Test(description = "A request never asks for approving projects nor for reading the project", testName = "cad2a5d4-1ed3-44a7-bf10-2105aa06efdd", priority = 3)
    public void aRequestNeverAsksForApprovingProjectsNorForReadingTheProject() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.generateReports.input")).isVisible();
        assertThat(element("permissionRequest.approveProjects.input")).hasCount(0);
        assertThat(element("permissionRequest.readProject.input")).isDisabled();
    }

    @Test(description = "A request starts from what the person holds so it asks only for what they lack", testName = "43576d5a-8f56-4f3b-836a-b558e0e68440", priority = 4)
    public void aRequestStartsFromWhatThePersonHoldsSoItAsksOnlyForWhatTheyLack() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("myPermissions.generateReports.input")).isChecked();
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.generateReports.input")).isChecked();
    }

    @Test(description = "A request gives up only a permission the person holds", testName = "638e8ee2-c7fb-4dd1-b0fc-e571e14f091e", priority = 5)
    public void aRequestGivesUpOnlyAPermissionThePersonHolds() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("myPermissions.removeApprovedEntries.input")).not().isChecked();
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.removeApprovedEntries.input")).not().isChecked();
    }

    @Test(description = "A request asks for a reason", testName = "3a1aa4b6-dfd9-432e-9675-17d6db7a39db", priority = 6)
    public void aRequestAsksForAReason() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        element("myPermissions.ask").click();
        element("permissionRequest.generateReports.input").uncheck();
        element("permissionRequest.send").click();
        assertTrue(Web.refuses("permissionRequest.reason"), "no reason");
        element("permissionRequest.reason").fill("Reports are someone else's");
        assertFalse(Web.refuses("permissionRequest.reason"), "a reason");
    }

    @Test(description = "A request's reason holds the API's longest reason", testName = "8903fe52-956f-4de6-9938-47c6759e0382", priority = 7)
    public void aRequestsReasonHoldsTheApisLongestReason() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        element("myPermissions.ask").click();
        element("permissionRequest.generateReports.input").uncheck();
        element("permissionRequest.send").click();
        assertThat(element("permissionRequest.reason")).hasAttribute("maxlength", Limits.of("permissionReasonMaxLength"));
    }

    @Test(description = "A request that changes nothing cannot be sent", testName = "ee6dbef5-2e5d-4718-bc5f-6d2e6e06df84", priority = 8)
    public void aRequestThatChangesNothingCannotBeSent() {
        onMyPermissions(Ledger.withEntries(List.of(), List.of()));
        element("myPermissions.ask").click();
        assertThat(element("permissionRequest.send")).isDisabled();
        element("permissionRequest.generateReports.input").uncheck();
        assertThat(element("permissionRequest.send")).isEnabled();
        element("permissionRequest.generateReports.input").check();
        assertThat(element("permissionRequest.send")).isDisabled();
    }

    @Test(description = "My permissions keeps the tables' heading over their ticks", testName = "88cacb77-eee1-4c79-82be-591d2fc41635", priority = 9)
    public void myPermissionsKeepsTheTablesHeadingOverTheirTicks() {
        onMyPermissions(Ledger.withEntries(List.of(1200), List.of()));
        final @NotNull BoundingBox heading = element("tables.heading").boundingBox(), ticks = element("tables.ticks").boundingBox();
        assertTrue(ticks.y >= heading.y + heading.height && ticks.y < heading.y + heading.height + 40, "the ticks start under the heading");
        assertTrue(ticks.x < heading.x + heading.width && heading.x < ticks.x + ticks.width, "the ticks stand in the heading's column");
    }
}
