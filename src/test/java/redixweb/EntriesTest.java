// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Entries tab and its details panel (redix-api #166, UC-028), on a new manager's project of entries made through the API. */
public class EntriesTest {
    private static @NotNull Locator rows(final @NotNull Page page) {
        return page.locator("[id^='entries.row.']");
    }

    @Test(description = "The Entries tab lists the project's entries, newest first, with their status", testName = "5adf966c-7eca-4597-84aa-a4790d73ad7b", priority = 1, groups = "UC-028")
    public void theEntriesTabListsTheProjectsEntriesNewestFirstWithTheirStatus() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        assertThat(rows(page)).hasCount(3);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(2));
        assertThat(element("entries.row." + kept.entryIds().get(2))).containsText(Words.of("ar", "entries.pendingApproval"));
        assertThat(element("entries.row." + kept.entryIds().get(0))).containsText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.row." + kept.entryIds().get(0))).containsText("100.00");
    }

    @Test(description = "A status filter narrows the list, and Clear brings it all back", testName = "802b5170-7c44-44c9-974f-a8f1c8150770", priority = 2, groups = "UC-028")
    public void aStatusFilterNarrowsTheListAndClearBringsItAllBack() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100, 200), List.of(300)), "entries");
        Web.openSearch("entries");
        element("entries.filter").click();
        element("entries.statusChoice.label").click();
        element("entries.status.approved").click();
        assertThat(rows(page)).hasCount(3);
        page.keyboard().press("Escape");
        assertThat(rows(page)).hasCount(2);
        assertThat(element("entries.count")).hasText("عدد القيود: 2 من 3");
        assertThat(element("entries.statusChoice.chosen")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.status.approved").locator("input")).isChecked();
        element("entries.clear").click();
        assertThat(rows(page)).hasCount(3);
        assertThat(element("entries.clear")).hasCount(0);
    }

    @Test(description = "A row opens its entry in the details panel, the arrows move it, and Esc hides it", testName = "0e022588-fe31-45e4-be14-43e0055801e2", priority = 3, groups = "UC-028")
    public void aRowOpensItsEntryInTheDetailsPanelTheArrowsMoveItAndEscHidesIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(2)).click();
        assertThat(element("entry.amount")).hasText("300.00");
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.pendingApproval"));
        page.keyboard().press("ArrowDown");
        assertThat(element("entry.amount")).hasText("200.00");
        assertThat(element("entries.row." + kept.entryIds().get(1))).hasAttribute("aria-selected", "true");
        page.keyboard().press("Escape");
        assertThat(element("entry.amount")).hasCount(0);
        assertThat(element("entries.row." + kept.entryIds().get(1))).isFocused();
    }

    @Test(description = "The search finds an entry by its amount", testName = "4c2089c2-4059-4063-9def-12ccc4938883", priority = 4, groups = "UC-028")
    public void theSearchFindsAnEntryByItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        Web.openSearch("entries");
        element("entries.search").fill("4,875");
        assertThat(rows(page)).hasCount(1);
        assertThat(element("entries.row." + kept.entryIds().get(1))).isVisible();
    }

    @Test(description = "The manager approves a waiting entry from the panel, and its row follows", testName = "018988e4-a613-491b-bb5a-5edae4905477", priority = 5, groups = "UC-028")
    public void theManagerApprovesAWaitingEntryFromThePanelAndItsRowFollows() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(1)).click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.pendingApproval"));
        panelAction("entry", "entry.approve").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.row." + kept.entryIds().get(1))).containsText(Words.of("ar", "entries.approved"));
        assertThat(element("entry.approve")).hasCount(0);
    }

    @Test(description = "The details panel follows the tab in front: each tab brings back what it selected", testName = "f3d82fe5-d344-4323-9c8e-71c07a7f2e1d", priority = 10, groups = "UC-028")
    public void theDetailsPanelFollowsTheTabInFrontEachTabBringsBackWhatItSelected() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of());
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.amount")).hasText("100.00");
        element("web.item.accounts").click();
        assertThat(element("accounts.title")).isVisible();
        assertThat(page.locator("[id='entry.amount']")).hasCount(0);
        page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Bank")).click();
        assertThat(element("account.title")).hasText("Bank");
        element("web.tab.entries.title").click();
        assertThat(element("entry.amount")).hasText("100.00");
        assertThat(element("entries.row." + kept.entryIds().get(0))).hasAttribute("aria-selected", "true");
        element("web.tab.accounts.title").click();
        assertThat(element("account.title")).hasText("Bank");
    }

    @Test(description = "The search is folded until «بحث» or / opens it, typing keeps it open, and closing it clears its filter",
            testName = "fa664b3d-b281-4687-9310-fd58bcea39b5", priority = 12, groups = "UC-028")
    public void theSearchIsFoldedUntilAskedForTypingKeepsItOpenAndClosingClearsItsFilter() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        assertThat(element("entries.search")).hasCount(0);
        assertThat(element("entries.searchToggle")).hasAttribute("aria-expanded", "false");
        page.keyboard().press("/");
        assertThat(element("entries.search")).isFocused();
        page.keyboard().type("4,875");
        assertThat(rows(page)).hasCount(1);
        assertThat(element("entries.search")).hasValue("4,875");
        element("entries.searchToggle").click();
        assertThat(element("entries.search")).hasCount(0);
        assertThat(rows(page)).hasCount(3);
    }

    @Test(description = "The details panel follows the selected row until it is closed, then stays closed until a row is chosen again",
            testName = "d9594a88-ff02-4cbb-8f46-56ba250187dc", priority = 13, groups = "UC-028")
    public void theDetailsPanelFollowsTheSelectedRowUntilItIsClosed() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(1)).click();
        assertThat(element("entry.title")).isVisible();
        Web.openSearch("entries");
        assertThat(element("entry.title")).isVisible();
        element("entry.close").click();
        assertThat(element("web.details")).isEmpty();
        element("entries.searchToggle").click();
        assertThat(rows(page)).hasCount(3);
        assertThat(element("web.details")).isEmpty();
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.title")).isVisible();
    }

    @Test(description = "Scrolling to the end adds the page after the last row, and the mark goes once no older entry is left", testName = "0cd1a799-b173-4cf7-ac98-0653117eb155", priority = 16, groups = "UC-028")
    public void scrollingToTheEndAddsThePageAfterTheLastRowAndTheMarkGoesOnceNoOlderEntryIsLeft() {
        final int size = People.NUMBER_OF_ROWS;
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), java.util.stream.IntStream.rangeClosed(1, size + 1).boxed().toList());
        final @NotNull Page page = Web.on(kept, "entries");
        // A window shorter than a page of rows, so the mark is out of view until the test scrolls to it.
        page.setViewportSize(Web.WIDTH, 400);
        page.reload();
        assertThat(rows(page)).hasCount(size);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(size));
        element("entries.next").scrollIntoViewIfNeeded();
        assertThat(rows(page)).hasCount(size + 1);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(size));
        assertThat(rows(page).last()).hasId("entries.row." + kept.entryIds().get(0));
        assertThat(element("entries.next")).hasCount(0);
    }

    @Test(description = "The next page after an entry the project no longer holds draws the entries again from the first page, and the next page and the count outside a project are refused by their addresses",
            testName = "8606ce71-45a8-43f6-bc38-9729d38838bc", priority = 126, groups = "UC-028")
    public void theNextPageAfterAnEntryTheProjectNoLongerHoldsDrawsTheEntriesAgainAndTheNextPageAndTheCountOutsideAProjectAreRefused() {
        final @NotNull Page managers = Web.on(Ledger.withEntries(List.of(), List.of(100)), "entries");
        final @NotNull APIResponse changed = managers.request().get(Web.URL + "/next/entries?before=" + UUID.randomUUID());
        Assert.assertEquals(changed.status(), 200);
        Assert.assertEquals(changed.headers().get("hx-retarget"), "[id='web.content']");
        final @NotNull Page outside = Web.page();
        Web.signIn(People.newcomer());
        Assert.assertEquals(outside.request().get(Web.URL + "/next/entries").status(), 404);
        Assert.assertEquals(outside.request().get(Web.URL + "/entries-count").status(), 404);
    }

    @Test(description = "The kind filter counts more than two chosen, and the period says from or until a date alone", testName = "cde5004c-963c-46eb-88e8-57a881db2fbd", priority = 128, groups = "UC-028")
    public void theKindFilterCountsMoreThanTwoChosenAndThePeriodSaysFromOrUntilADateAlone() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "entries");
        Web.openSearch("entries");
        element("entries.filter").click();
        element("entries.kindChoice.label").click();
        for (final @NotNull String kind : List.of("purchase", "contractorPayment", "revenue")) {
            element("entries.kind." + kind).click();
        }
        page.keyboard().press("Escape");
        assertThat(element("entries.kindChoice.chosen")).hasText(Words.of("ar", "filters.chosenCount").replace("{0}", "3"));
        final @NotNull LocalDate day = LocalDate.now().minusDays(40);
        final @NotNull String said = day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        for (final @NotNull List<String> typed : List.of(List.of("entries.from", "filters.since"), List.of("entries.to", "filters.until"))) {
            element("entries.filter").click();
            element("entries.period.label").click();
            element("entries.from").fill("");
            element("entries.to").fill("");
            element(typed.get(0)).fill(day.toString());
            page.keyboard().press("Escape");
            assertThat(element("entries.period.chosen")).hasText(Words.of("ar", typed.get(1)).replace("{0}", said));
        }
    }

    @Test(description = "A filter written wrong is refused by its address, in the list, its next page and its count, while an empty one narrows nothing (findings row 748)",
            testName = "7c0fd3c9-d695-4b3c-82a3-98e50aa31c96", priority = 129, groups = "UC-028")
    public void aFilterWrittenWrongIsRefusedByItsAddressInTheListItsNextPageAndItsCountWhileAnEmptyOneNarrowsNothing() {
        final @NotNull Page managers = Web.on(Ledger.withEntries(List.of(), List.of(100)), "entries");
        for (final @NotNull String query : List.of("from=31-12-2026", "to=2026-13-40", "number=abc")) {
            for (final @NotNull String address : List.of("/tab/entries?", "/next/entries?", "/entries-count?")) {
                Assert.assertEquals(managers.request().get(Web.URL + address + query).status(), 400, address + query);
            }
        }
        Assert.assertEquals(managers.request().get(Web.URL + "/tab/entries?from=&to=&number=").status(), 200);
        Assert.assertEquals(managers.request().get(Web.URL + "/entries-count?from=&to=&number=").status(), 200);
    }
}
