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
import java.util.Collections;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;
import static org.testng.Assert.assertEquals;

/** The web's Approvals and Reject in the details panel (redix-api #167, UC-032), on a new manager's project of entries made through the API. */
public class ApprovalsTest {
    private static @NotNull Locator rows(final @NotNull Page page) {
        return page.locator("[id^='approvals.card.']");
    }

    @Test(description = "Approvals lists what waits, and a filter narrows it", testName = "4d3331c9-2e20-4e05-92e0-01611bd3f686", priority = 1, groups = "UC-032")
    public void approvalsListsWhatWaitsAndAFilterNarrowsIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of(200, 300));
        final @NotNull Page page = Web.on(kept, "approvals");
        assertThat(rows(page)).hasCount(2);
        assertThat(element("approvals.card." + kept.entryIds().get(0))).hasCount(0);
        Web.openSearch("approvals");
        element("approvals.filter").click();
        element("approvals.filterChoice.label").click();
        element("approvals.contractorPayments").click();
        page.keyboard().press("Escape");
        assertThat(element("approvals.empty")).hasText(Words.of("ar", "approvals.empty"));
    }

    @Test(description = "Approve selected approves the ticked entry, and it leaves the list", testName = "57953f12-d431-4a08-ab9f-f5cdb92dbe07", priority = 2, groups = "UC-032")
    public void approveSelectedApprovesTheTickedEntryAndItLeavesTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(200, 300));
        final @NotNull Page page = Web.on(kept, "approvals");
        assertThat(element("approvals.approveSelected")).isHidden();
        element("approvals.select." + kept.entryIds().get(0)).check();
        element("approvals.approveSelected").click();
        assertThat(rows(page)).hasCount(1);
        assertThat(element("approvals.card." + kept.entryIds().get(1))).isVisible();
    }

    @Test(description = "Reject with a quick reason sends the entry back, and it leaves Approvals", testName = "e46b5d9d-efaa-4bf1-a88c-92890ea1ec80", priority = 3, groups = "UC-032")
    public void rejectWithAQuickReasonSendsTheEntryBackAndItLeavesApprovals() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(200));
        final @NotNull Page page = Web.on(kept, "approvals");
        element("approvals.item." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.reject").click();
        element("reasonSheet.quickReason.3").click();
        element("reasonSheet.send").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.rejected"));
        assertThat(element("entry.reason")).hasText(Words.of("ar", "approvals.reasonDuplicate"));
        assertThat(rows(page)).hasCount(0);
    }

    @Test(description = "The approval history tells what was approved and by whom", testName = "1f1f6406-e92e-4745-bcf8-12bf71fedff2", priority = 4, groups = "UC-032")
    public void theApprovalHistoryTellsWhatWasApprovedAndByWhom() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "approvals");
        element("approvals.history").click();
        assertThat(element("approvalHistory.title")).isVisible();
        final @NotNull Locator lines = page.locator("[id^='approvalHistory.line.']");
        assertThat(lines).hasCount(1);
        assertThat(lines.first()).containsText("Excavation");
        assertThat(lines.first()).containsText(kept.manager().displayName());
    }

    @Test(description = "The approval history tells an entry rejected with its reason", testName = "27614ec3-4b7e-493d-852d-966ddd823268", priority = 5, groups = "UC-032")
    public void theApprovalHistoryTellsAnEntryRejectedWithItsReason() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(200));
        given(Api.as(People.token(kept.manager()))).body(Map.of("reason", "Duplicate invoice")).post("/projects/" + kept.projectId() + "/entries/" + kept.entryIds().getFirst() + "/reject")
                .then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "approvals");
        element("approvals.history").click();
        assertThat(page.locator("td.rejected")).hasCount(1);
        assertThat(page.locator("td.rejected")).containsText("Duplicate invoice");
    }

    @Test(description = "The approval history narrows to a kind of entry", testName = "5dcd7575-38a8-4190-beaa-89dec6859dcb", priority = 6, groups = "UC-032")
    public void theApprovalHistoryNarrowsToAKindOfEntry() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "approvals");
        element("approvals.history").click();
        final @NotNull Locator lines = page.locator("[id^='approvalHistory.line.']");
        assertThat(lines).hasCount(1);
        Web.openSearch("approvalHistory");
        for (final @NotNull String kind : List.of("contractorPayment", "purchase")) {
            element("approvalHistory.filter").click();
            element("approvalHistory.kindChoice.label").click();
            element("approvalHistory.kind." + kind).click();
            page.keyboard().press("Escape");
            assertThat(lines).hasCount(kind.equals("purchase") ? 1 : 0);
        }
        assertThat(element("approvalHistory.kindChoice.chosen")).hasText(Words.of("ar", "approvals.purchases"));
    }

    @Test(description = "A reason typed is the rejection's reason, over a quick one chosen", testName = "632b9c02-49ff-47ad-b4aa-89449d442ceb", priority = 7, groups = "UC-032")
    public void aReasonTypedIsTheRejectionsReasonOverAQuickOneChosen() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(200));
        Web.on(kept, "approvals");
        element("approvals.item." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.reject").click();
        element("reasonSheet.quickReason.3").click();
        element("reasonSheet.reason").fill("The invoice is of another project");
        element("reasonSheet.send").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.rejected"));
        assertThat(element("entry.reason")).hasText("The invoice is of another project");
    }

    @Test(description = "Select all ticks every entry shown, and clears them again", testName = "6dbaa186-a231-4688-bc19-ee5b8df9d6e9", priority = 8, groups = "UC-032")
    public void selectAllTicksEveryEntryShownAndClearsThemAgain() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(200, 300));
        Web.on(kept, "approvals");
        assertThat(element("approvals.selectAll")).hasAttribute("title", Words.of("ar", "approvals.selectAll"));
        element("approvals.selectAll").check();
        for (final @NotNull String entry : kept.entryIds()) {
            assertThat(element("approvals.select." + entry)).isChecked();
        }
        assertThat(element("approvals.approveSelected")).isVisible();
        element("approvals.selectAll").uncheck();
        for (final @NotNull String entry : kept.entryIds()) {
            assertThat(element("approvals.select." + entry)).not().isChecked();
        }
        assertThat(element("approvals.approveSelected")).isHidden();
    }

    @Test(description = "Scrolling to the end of Approvals adds the entries after the last one shown, and the mark goes once none is left",
            testName = "a5c6af4b-d8b3-49b8-8011-033c3f801b96", priority = 9, groups = "UC-032")
    public void scrollingToTheEndOfApprovalsAddsTheEntriesAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), Collections.nCopies(People.NUMBER_OF_ROWS + 1, 100));
        final @NotNull Page page = Web.on(kept, "approvals");
        Web.inAShortWindow();
        assertThat(rows(page)).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("approvals");
        assertEquals(rows(page).evaluateAll("rows => rows.map(row => row.id)"), kept.entryIds().stream().map(entry -> "approvals.card." + entry).toList());
        assertThat(element("approvals.next")).hasCount(0);
    }
}
