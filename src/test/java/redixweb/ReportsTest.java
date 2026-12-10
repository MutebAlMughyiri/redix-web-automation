// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's Reports, a side's item reports and an item's report (redix-api #171, UC-053, UC-050), on a new manager's project made through the API. */
public class ReportsTest {
    @Test(description = "Issue report 1, asked first, lists report 1 and offers report 2", testName = "e9ba8cbe-e48c-47c3-b882-7efbb1123c01", priority = 1)
    public void issueReport1AskedFirstListsReport1AndOffersReport2() {
        Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        assertThat(element("reports.noneIssued")).hasText(Words.of("ar", "reports.noneIssued"));
        element("reports.issue").click();
        assertThat(element("reports.askQuestion")).isVisible();
        element("reports.issueConfirm").click();
        assertThat(element("reports.notice")).hasText(Words.of("ar", "reports.issued"));
        assertThat(element("reports.periodic.1")).isVisible();
        assertThat(element("reports.issue")).containsText("2");
    }

    @Test(description = "An item holding one table opens on it at once, and the way back names neither its lone category nor the table", testName = "7b9e8311-1644-4299-867d-4f9a0eff8d47",
            priority = 2)
    public void anItemOfOneTableOpensOnItAndTheWayBackNamesNeitherCategoryNorTable() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        openExcavation(page);
        assertThat(page.locator("tr[id^='itemReport.row.']").filter(new Locator.FilterOptions().setHasText("Payment 1")).first()).isVisible();
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(0);
        assertThat(element("itemReport.path.category")).hasCount(0);
        assertThat(element("itemReport.path.here")).hasCount(0);
        assertThat(page.locator("span[id='itemReport.path.item']")).hasText("Excavation");
    }

    @Test(description = "Expenses, from the side menu, folds its categories open onto their items; an item of several tables lists them under its category, and a table opens alone with its payments",
            testName = "806982f0-58f0-492f-9ce8-3084fa7e4e9a", priority = 2)
    public void anItemOfSeveralTablesListsThemAndATableOpensAloneUnderItsCategory() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addContractToExcavation(kept, "Finishing", 500);
        Ledger.addSheetToWorks(kept, "Concrete");
        final @NotNull Page page = Web.on(kept, "reports");
        openExcavation(page);
        assertThat(element("web.tab.itemReport.title")).hasText("Excavation");
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(2);
        assertThat(element("itemReport.path.category")).hasText("Works");
        page.locator("tr[id^='itemReport.table.']").first().click();
        assertThat(element("itemReport.path.item")).hasText("Excavation");
        assertThat(element("itemReport.path.here")).hasText("Excavation");
        assertThat(page.locator("tr[id^='itemReport.row.']").filter(new Locator.FilterOptions().setHasText("Payment 1")).first()).isVisible();
        element("itemReport.path.item").click();
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(2);
    }

    /** Expenses, opened from the side menu with its total, Works folded open, and Excavation's report. */
    private static void openExcavation(final @NotNull Page page) {
        Web.openItem("expenses");
        assertThat(element("itemReports.total")).hasText("100.00 \u20C1");
        final @NotNull Locator excavation = page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first();
        assertThat(excavation).isHidden();
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        excavation.click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "Report 1, once issued, opens with its expenses against the previous report", testName = "fcace67f-7155-4843-b16e-3f459e2a804a", priority = 3)
    public void report1OnceIssuedOpensWithItsExpensesAgainstThePreviousReport() {
        Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).containsText("1");
        assertThat(element("periodicReport.difference")).hasText("100.00");
    }

    @Test(description = "Report 1 hands its PDF and its Excel", testName = "d14c3940-84ef-4331-9b97-9e8ebaf0d228", priority = 4)
    public void report1HandsItsPdfAndItsExcel() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).isVisible();
        final @NotNull Download pdf = page.waitForDownload(() -> element("periodicReport.file.pdf").click());
        Assert.assertEquals(pdf.suggestedFilename(), "report-1.pdf");
        final @NotNull Download excel = page.waitForDownload(() -> element("periodicReport.file.excel").click());
        Assert.assertEquals(excel.suggestedFilename(), "report-1.xlsx");
    }

    @Test(description = "Back on Expenses from an item's report, Expenses stays in front", testName = "117c7313-7171-4156-8402-64aee15b3f9e", priority = 5)
    public void backOnExpensesFromAnItemsReportExpensesStaysInFront() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        Web.openItem("expenses");
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
        element("web.tab.expenses.title").click();
        assertThat(element("itemReports.total")).hasText("100.00 \u20C1");
        page.waitForTimeout(1000);
        assertThat(element("web.tab.expenses")).hasAttribute("aria-selected", "true");
        assertThat(element("itemReport.title")).not().isAttached();
    }

    @Test(description = "An item's report, after a reload and Expenses, still shows its item", testName = "c24ba704-3b4d-4460-af7f-50e080db5bc0", priority = 6)
    public void anItemsReportAfterAReloadAndExpensesStillShowsItsItem() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        Web.openItem("expenses");
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
        page.reload();
        assertThat(element("itemReport.title")).hasText("Excavation");
        element("web.tab.expenses.title").click();
        assertThat(element("itemReports.total")).isVisible();
        element("web.tab.itemReport.title").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "Reports, Issue and a report's files each ask their own permission, gray with its reason without it",
            testName = "3bf0bf72-3fee-46de-97c3-b0d3b6f5bfdb", priority = 7)
    public void reportsIssueAndAReportsFilesEachAskTheirOwnPermissionGrayWithItsReasonWithoutIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        onReportsAs(kept, People.in(kept, "seeReports"));
        assertThat(element("reports.issue")).isDisabled();
        assertThat(element("reports.issue")).hasAttribute("title", needs("generateReports"));
        onReportsAs(kept, People.in(kept, "seeReports", "generateReports"));
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.file.pdf")).isDisabled();
        assertThat(element("periodicReport.file.pdf")).hasAttribute("title", needs("downloadReports"));
        final @NotNull Page page = onReportsAs(kept, People.in(kept, "seeReports", "downloadReports"));
        element("reports.periodic.1").click();
        Assert.assertEquals(page.waitForDownload(() -> element("periodicReport.file.pdf").click()).suggestedFilename(), "report-1.pdf");
        Web.page();
        Web.signIn(People.in(kept));
        element("projects.card." + kept.projectId()).click();
        assertThat(element("web.item.reports")).hasAttribute("aria-disabled", "true");
        assertThat(element("web.item.reports")).hasAttribute("title", needs("seeReports"));
    }

    /** The reason a control is gray for whoever lacks permission: «يحتاج» and its name (redix-api #208 R1). */
    private static @NotNull String needs(final @NotNull String permission) {
        return Words.of("ar", "permissions.needs") + " «" + Words.of("ar", "permissions." + permission) + "»";
    }

    /** A fresh page on which person signed in and opened the Reports of kept's project. */
    private static @NotNull Page onReportsAs(final @NotNull Ledger.Kept kept, final @NotNull People.Person person) {
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("projects.card." + kept.projectId()).click();
        Web.openItem("reports");
        assertThat(element("reports.title")).isVisible();
        return page;
    }
}
