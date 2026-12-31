// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.time.LocalDate;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The VAT refund page on the web (the owner, 28 Dec 2026, redix-app #113): a period, its approved expenses, and their workbook and files. */
public class VatRefundTest {
    /** Shows the VAT refund page from first to last, typed into its two days. */
    private static void period(final @NotNull LocalDate first, final @NotNull LocalDate last) {
        element("vat.from").fill(first.toString());
        Web.idle();
        element("vat.to").fill(last.toString());
        Web.idle();
    }

    @Test(description = "redix-app #113: the page lists the period's approved expenses, then how many they are, their total and how many have no file",
            testName = "1c31c718-064a-49a6-9bfb-305381b94826", priority = 1, groups = "redix-app#113")
    public void thePageListsThePeriodsApprovedExpensesThenHowManyTheyAreTheirTotalAndHowManyHaveNoFile() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of(50));
        final @NotNull Page page = Web.on(kept, "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        period(today.minusDays(30), today);
        assertThat(page.locator("#vat\\.rows tbody tr")).hasCount(2);
        assertThat(element("vat.count")).hasText(Words.of("ar", "reports.entriesCount").replace("{0}", "2"));
        assertThat(element("vat.total")).containsText("300.00");
        assertThat(element("vat.withoutFiles")).hasText(Words.of("ar", "vat.withoutFiles").replace("{0}", "2"));
        assertThat(element("vat.file.excel")).isEnabled();
        assertThat(element("vat.file.files")).isEnabled();
    }

    @Test(description = "redix-app #113: the page opens on this quarter, and a quarter's button fills its first and last days", testName = "76555d47-a5f7-47cb-9993-1e783057ee18", priority = 2,
            groups = "redix-app#113")
    public void thePageOpensOnThisQuarterAndAQuartersButtonFillsItsFirstAndLastDays() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        final int quarter = (today.getMonthValue() - 1) / 3 + 1;
        final @NotNull LocalDate start = LocalDate.of(today.getYear(), quarter * 3 - 2, 1);
        assertThat(element("vat.from")).hasValue(start.toString());
        assertThat(element("vat.to")).hasValue(start.plusMonths(3).minusDays(1).toString());
        assertThat(element("vat.quarter." + quarter)).hasAttribute("aria-pressed", "true");
        assertThat(element("vat.year." + today.getYear())).hasAttribute("aria-pressed", "true");
        element("vat.quarter.1").click();
        Web.idle();
        assertThat(element("vat.from")).hasValue(today.getYear() + "-01-01");
        assertThat(element("vat.to")).hasValue(today.getYear() + "-03-31");
        assertThat(element("vat.quarter.1")).hasAttribute("aria-pressed", "true");
    }

    @Test(description = "redix-app #113: an empty period says so and grays both downloads with that reason", testName = "cb2c0896-1cd1-4b10-8b72-7d29f4167184", priority = 3, groups = "redix-app#113")
    public void anEmptyPeriodSaysSoAndGraysBothDownloadsWithThatReason() {
        Web.on(Ledger.withNoEntries(), "vat");
        assertThat(element("vat.empty")).hasText(Words.of("ar", "vat.empty"));
        for (final @NotNull String file : List.of("vat.file.excel", "vat.file.files")) {
            assertThat(element(file)).isDisabled();
            assertThat(element(file)).hasAttribute("title", Words.of("ar", "vat.empty"));
        }
    }

    @Test(description = "redix-app #113: SeeVat opens the page, and without DownloadVatStatement both downloads are gray with what they need", testName = "cb5619c7-19e8-43de-b764-588603cd5248",
            priority = 4, groups = "redix-app#113")
    public void seeVatOpensThePageAndWithoutDownloadVatStatementBothDownloadsAreGrayWithWhatTheyNeed() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "seeVat"), "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        period(today.minusDays(30), today);
        assertThat(Web.current().locator("#vat\\.rows tbody tr")).hasCount(1);
        for (final @NotNull String file : List.of("vat.file.excel", "vat.file.files")) {
            assertThat(element(file)).isDisabled();
            assertThat(element(file)).hasAttribute("title", Words.needs("downloadVatStatement"));
        }
    }

    @Test(description = "redix-app #113: the workbook and the files download, each named for the period", testName = "21fb173d-d792-40ec-9a0b-850f6c32a07a", priority = 5, groups = "redix-app#113")
    public void theWorkbookAndTheFilesDownloadEachNamedForThePeriod() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        final @NotNull LocalDate first = today.minusDays(30);
        period(first, today);
        assertEquals(page.waitForDownload(() -> element("vat.file.excel").click()).suggestedFilename(), "vat-" + first + "-" + today + ".xlsx");
        assertEquals(page.waitForDownload(() -> element("vat.file.files").click()).suggestedFilename(), "vat-" + first + "-" + today + ".zip");
    }

    @Test(description = "redix-app #113: a period that ends before it starts is stopped by the browser, and past the browser the page refuses it with its reason and grays both downloads",
            testName = "b36e0160-0c76-49c6-8bed-6e6b0c50a223", priority = 6, groups = "redix-app#113")
    public void aPeriodThatEndsBeforeItStartsIsStoppedByTheBrowserAndRefusedPastIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        period(today, today.minusDays(1));
        assertFalse((Boolean) element("vat.to").evaluate("field => field.validity.valid"), "the browser holds the last day to the first");
        assertThat(element("vat.refusal")).hasCount(0);
        final @NotNull String past = page.request().get(Web.URL + "/tab/vat?from=" + today + "&to=" + today.minusDays(1)).text();
        assertTrue(past.contains("<p id=\"vat.refusal\" class=\"refusal\">" + Words.of("ar", "reports.invalidPeriod") + "</p>"), past);
        assertTrue(past.contains("title=\"" + Words.of("ar", "reports.invalidPeriod") + "\""), "both downloads say why they are gray");
    }

    @Test(description = "The owner, 31 Dec 2026, redix-api #225 row 689: a period longer than two years is stopped by the browser, and past the browser the page refuses it with its reason and grays both downloads",
            testName = "9e7188db-28aa-482a-bc9d-fb56fd4cddda", priority = 8, groups = "redix-app#113")
    public void aPeriodLongerThanTwoYearsIsStoppedByTheBrowserAndRefusedPastIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "vat");
        final @NotNull LocalDate today = Ledger.daysOf(kept).today();
        final @NotNull LocalDate first = today.minusYears(2).plusDays(1);
        element("vat.to").fill(today.toString());
        Web.idle();
        element("vat.from").fill(first.toString());
        Web.idle();
        assertTrue((Boolean) element("vat.to").evaluate("field => field.validity.valid"), "two years less a day is kept");
        element("vat.to").fill(today.plusDays(1).toString());
        Web.idle();
        assertFalse((Boolean) element("vat.to").evaluate("field => field.validity.valid"), "the browser holds the last day to two years less a day from the first");
        assertThat(element("vat.refusal")).hasCount(0);
        final @NotNull String past = page.request().get(Web.URL + "/tab/vat?from=" + first + "&to=" + today.plusDays(1)).text();
        assertTrue(past.contains("<p id=\"vat.refusal\" class=\"refusal\">" + Words.of("ar", "reports.invalidPeriod") + "</p>"), past);
        assertTrue(past.contains("title=\"" + Words.of("ar", "reports.invalidPeriod") + "\""), "both downloads say why they are gray");
    }

    @Test(description = "Without its permission VAT refund says what it needs and its downloads are refused, and a download of another kind is not found",
            testName = "0b476d77-d435-4710-8129-bf5f55c8c802", priority = 7, groups = "redix-app#113")
    public void withoutItsPermissionVatRefundSaysWhatItNeedsAndItsDownloadsAreRefusedAndADownloadOfAnotherKindIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page managers = Web.atHome(kept);
        assertEquals(managers.request().get(Web.URL + "/vat-file/pdf").status(), 404);
        final @NotNull Page member = Web.atHome(kept, People.bare(kept, "seeSummary"));
        assertTrue(member.request().get(Web.URL + "/tab/vat").text().contains(Words.needs("seeVat")), "the tab says what it needs");
        for (final @NotNull String format : List.of("xlsx", "zip")) {
            assertEquals(member.request().get(Web.URL + "/vat-file/" + format).status(), 403, format);
        }
    }
}
