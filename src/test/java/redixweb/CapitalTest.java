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
    private static final @NotNull String CAPITAL = "رأس المال", PUT_IN = "plus", TAKE_OUT = "minus";

    /** Opens New table from the ⋮ of the row of an item (the owner, 7 Dec 2026). */
    private static void newTableOf(final @NotNull Locator row) {
        Web.idle();
        row.locator("[id$='.actions']").first().click();
        row.locator("[id^='items.newTable.']").click();
    }

    /** The row of «رأس المال» on Items of kept's project (redix-api #196 R3; the owner, 7 Dec 2026). */
    private static @NotNull Locator capitalOn(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("items");
        return page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL));
    }

    /** Sends amount, put in or taken out as movement says, in the table named table, for approval from Add entry, and approves it. */
    private static void moved(final @NotNull String table, final @NotNull String movement, final @NotNull String amount) {
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel(table + " (" + CAPITAL + ")"));
        Web.idle();
        element("addEntry.movement." + movement + ".input").check();
        Web.idle();
        element("addEntry.amount").fill(amount);
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        panelAction("entry", "entry.approve").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.approved"));
    }

    @Test(description = "Money put in and taken out are entered from Add entry, and each is named by its table", testName = "4d8151a3-e15b-4e97-864e-3c05ebfa7633", priority = 1, groups = "UC-016")
    public void moneyPutInAndTakenOutAreEnteredFromAddEntryAndEachIsNamedByItsTable() {
        final @NotNull Page page = Web.atHome(Ledger.withCapital("Partner A", "Partner B"));
        moved("Partner A", PUT_IN, "900");
        moved("Partner A", TAKE_OUT, "300");
        element("web.item.entries").click();
        assertThat(page.locator("tr[id^='entries.row.']").filter(new Locator.FilterOptions().setHasText("Partner A (" + CAPITAL + ")"))).hasCount(2);
        Web.openItem("revenue");
        assertThat(element("itemReports.total")).hasText("600.00 \u20C1");
    }

    @Test(description = "New table adds a partner, and one with no money in it is deleted, asked first", testName = "c764702a-cfc1-48c1-9831-d495a69ea3ab", priority = 2, groups = "UC-016")
    public void newTableAddsAPartnerAndOneWithNoMoneyInItIsDeletedAskedFirst() {
        final @NotNull Locator capital = capitalOn(Ledger.withCapital("Partner A"));
        final @NotNull Locator tables = capital.locator("[id^='items.chip.']");
        newTableOf(capital);
        assertThat(element("table.contract")).hasCount(0);
        element("table.name").fill("Partner B");
        element("table.save").click();
        assertThat(element("web.popup")).isHidden();
        assertThat(tables).hasText(new String[]{"Partner A", "Partner B"});
        tables.last().click();
        element("table.delete").click();
        element("table.deletion.save").click();
        assertThat(element("web.popup")).isHidden();
        assertThat(tables).hasText(new String[]{"Partner A"});
    }

    @Test(description = "The report of the item shows the share of each of its tables", testName = "34a54463-dbdf-45d5-ba28-b5c9df491c0d", priority = 3, groups = "UC-016")
    public void theReportOfTheItemShowsTheShareOfEachOfItsTables() {
        final @NotNull Page page = Web.atHome(Ledger.withCapital("Partner A", "Partner B"));
        moved("Partner A", PUT_IN, "600");
        moved("Partner B", PUT_IN, "300");
        Web.openItem("revenue");
        page.locator("tr[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL)).first().click();
        assertThat(element("itemReport.title")).hasText(CAPITAL);
        final @NotNull Locator shares = page.locator("[id^='itemReport.table.'][id$='.share.percent']");
        assertThat(shares.first()).hasText("66.67%");
        assertThat(shares.last()).hasText("33.33%");
    }

    @Test(description = "A table's name is one no other table of its item has and holds the API's longest name", testName = "19ba4d4d-e789-4e6e-ada8-3c677154c879", priority = 4, groups = "UC-031")
    public void aTablesNameIsOneNoOtherTableOfItsItemHasAndHoldsTheApisLongestName() {
        final @NotNull Locator capital = capitalOn(Ledger.withCapital("Partner A"));
        newTableOf(capital);
        assertThat(element("table.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        element("table.name").fill("Partner A");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        element("table.cancel").click();
        assertThat(element("web.popup")).isHidden();
        assertThat(capital.locator("[id^='items.chip.']")).hasCount(1);
    }

    @Test(description = "A new project has no capital and nothing of the old partners page", testName = "fe600a64-71cd-4305-b5c5-0aea4722469a", priority = 5, groups = "UC-016")
    public void aNewProjectHasNoCapitalAndNothingOfTheOldPartnersPage() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        assertThat(element("web.item.partners")).hasCount(0);
        Web.openItem("items");
        assertThat(element("items.title")).isVisible();
        assertThat(page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHasText(CAPITAL))).hasCount(0);
    }

    @Test(description = "The home shows completion as the app does with a half rounded away from zero", testName = "0565f08f-c830-407b-bccf-27116197f4e5", priority = 6, groups = "UC-016")
    public void theHomeShowsCompletionAsTheAppDoesWithAHalfRoundedAwayFromZero() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(1), List.of());
        Ledger.addCapital(kept, "Partner A");
        Web.atHome(kept);
        moved("Partner A", PUT_IN, "800");
        Web.atHome(kept);
        assertThat(element("summary.completion")).hasText(Words.of("ar", "summary.completion") + ": 0.13%");
    }
}
