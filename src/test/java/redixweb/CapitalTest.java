// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.Limits;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's «رأس المال», an ordinary revenue item with a table for each partner (redix-api #193 R33), on a new manager's project made through the API. */
public class CapitalTest {
    private static final @NotNull String CAPITAL = "رأس المال", PUT_IN = "إضافة مبلغ", TAKE_OUT = "سحب مبلغ";

    /** The home of kept's project, signed in as its manager. */
    private static @NotNull Page onHome(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        return page;
    }

    /** The tables of «رأس المال» of kept's project. */
    private static @NotNull Locator tablesOf(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = onHome(kept);
        Web.openItem("categories");
        page.locator("tr[id^='categories.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL)).click();
        panelAction("item", "categories.tables").click();
        assertThat(element("tables.title")).containsText(CAPITAL);
        return page.locator("tr[id^='tables.row.']");
    }

    /** Sends amount, put in or taken out as choice says, in the table named table, for approval from Add entry, and approves it. */
    private static void moved(final @NotNull Page page, final @NotNull String table, final @NotNull String choice, final @NotNull String amount) {
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel(table + " (" + CAPITAL + ")"));
        Web.idle();
        page.locator("select[id^='addEntry.column.']").selectOption(new SelectOption().setLabel(choice));
        Web.idle();
        element("addEntry.amount").fill(amount);
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        panelAction("entry", "entry.approve").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.approved"));
    }

    @Test(description = "Money put in and taken out are entered from Add entry, and each is named by its table", testName = "4d8151a3-e15b-4e97-864e-3c05ebfa7633", priority = 1)
    public void moneyPutInAndTakenOutAreEnteredFromAddEntryAndEachIsNamedByItsTable() {
        final @NotNull Page page = onHome(Ledger.withCapital("Partner A", "Partner B"));
        moved(page, "Partner A", PUT_IN, "900");
        moved(page, "Partner A", TAKE_OUT, "300");
        element("web.item.entries").click();
        assertThat(page.locator("tr[id^='entries.row.']").filter(new Locator.FilterOptions().setHasText("Partner A (" + CAPITAL + ")"))).hasCount(2);
        Web.openItem("revenue");
        assertThat(element("itemReports.total")).hasText("600.00 \u20C1");
    }

    @Test(description = "Add table adds a partner, and one with no money in it is deleted, asked first", testName = "c764702a-cfc1-48c1-9831-d495a69ea3ab", priority = 2)
    public void addTableAddsAPartnerAndOneWithNoMoneyInItIsDeletedAskedFirst() {
        final @NotNull Locator rows = tablesOf(Ledger.withCapital("Partner A"));
        element("tables.add").click();
        assertThat(element("table.0.contract")).hasCount(0);
        element("table.0.name").fill("Partner B");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Partner B");
        assertThat(rows.last()).containsText("Partner B");
        panelAction("table", "tables.delete").click();
        element("table.deleteConfirm").click();
        assertThat(rows).hasCount(1);
    }

    @Test(description = "The report of the item shows the share of each of its tables", testName = "34a54463-dbdf-45d5-ba28-b5c9df491c0d", priority = 3)
    public void theReportOfTheItemShowsTheShareOfEachOfItsTables() {
        final @NotNull Page page = onHome(Ledger.withCapital("Partner A", "Partner B"));
        moved(page, "Partner A", PUT_IN, "600");
        moved(page, "Partner B", PUT_IN, "300");
        Web.openItem("revenue");
        page.locator("tr[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL)).first().click();
        assertThat(element("itemReport.title")).hasText(CAPITAL);
        final @NotNull Locator shares = page.locator("[id^='itemReport.table.'][id$='.share.percent']");
        assertThat(shares.first()).hasText("66.67%");
        assertThat(shares.last()).hasText("33.33%");
    }

    @Test(description = "A table's name is one no other table of its item has and holds the API's longest name", testName = "19ba4d4d-e789-4e6e-ada8-3c677154c879", priority = 4)
    public void aTablesNameIsOneNoOtherTableOfItsItemHasAndHoldsTheApisLongestName() {
        final @NotNull Locator rows = tablesOf(Ledger.withCapital("Partner A"));
        element("tables.add").click();
        assertThat(element("table.0.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        element("table.0.name").fill("Partner A");
        element("table.save").click();
        assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        assertThat(rows).hasCount(1);
    }

    @Test(description = "A new project has no capital and nothing of the old partners page", testName = "fe600a64-71cd-4305-b5c5-0aea4722469a", priority = 5)
    public void aNewProjectHasNoCapitalAndNothingOfTheOldPartnersPage() {
        final @NotNull Page page = onHome(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("web.item.partners")).hasCount(0);
        Web.openItem("categories");
        assertThat(element("categories.title")).isVisible();
        assertThat(page.locator("tr[id^='categories.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL))).hasCount(0);
    }
}
