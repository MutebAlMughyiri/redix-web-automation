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
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's «رأس المال» and «توزيعات الأرباح», built into every project with a table for each partner (redix-api #193 R33, #226), on a new manager's
 *  project made through the API. */
public class CapitalTest {
    private static final @NotNull String CAPITAL = "رأس المال", DISTRIBUTIONS = "توزيعات الأرباح", PUT_IN = "plus", TAKE_OUT = "minus";

    /** Opens New table from the ⋮ of the row of an item (the owner, 7 Dec 2026). */
    private static void newTableOf(final @NotNull Locator row) {
        Web.idle();
        row.locator("[id$='.actions']").first().click();
        row.locator("[id^='items.newTable.']").click();
    }

    /** The row of «رأس المال» on Items of kept's project (redix-api #196 R3; the owner, 7 Dec 2026). */
    private static @NotNull Locator capitalOn(final @NotNull Ledger.Kept kept) {
        return builtInOn(kept, CAPITAL);
    }

    /** The row of the built-in item named name on Items of kept's project (redix-api #226 D0). */
    private static @NotNull Locator builtInOn(final @NotNull Ledger.Kept kept, final @NotNull String name) {
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("items");
        return page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    /** Sends amount, put in or taken out as movement says, in the table named table of «رأس المال», for approval from Add entry, and approves it. */
    private static void moved(final @NotNull String table, final @NotNull String movement, final @NotNull String amount) {
        moved(table, CAPITAL, movement, amount);
    }

    /** Sends amount, put in or taken out as movement says, in the table named table of the item named item, for approval from Add entry, and approves it. */
    private static void moved(final @NotNull String table, final @NotNull String item, final @NotNull String movement, final @NotNull String amount) {
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel(table + " (" + item + ")"));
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
        Web.openItem("capital");
        assertThat(element("itemReport.total")).hasText("600.00 \u20C1");
        Web.openItem("revenue");
        assertThat(element("itemReports.total")).hasText("0.00 \u20C1");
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

    @Test(description = "The capital's own tab shows each partner's share of the whole capital to ten decimals", testName = "34a54463-dbdf-45d5-ba28-b5c9df491c0d", priority = 3, groups = "UC-016")
    public void theCapitalsOwnTabShowsEachPartnersShareOfTheWholeCapitalToTenDecimals() {
        final @NotNull Page page = Web.atHome(Ledger.withCapital("Partner A", "Partner B"));
        moved("Partner A", PUT_IN, "600");
        moved("Partner B", PUT_IN, "300");
        Web.openItem("capital");
        assertThat(element("itemReport.title")).hasText(CAPITAL);
        assertThat(element("itemReport.tables.head.share")).hasText(Words.of("ar", "reports.partnerShare"));
        final @NotNull Locator shares = page.locator("[id^='itemReport.table.'][id$='.share.percent']");
        assertThat(shares.first()).hasText("66.6666666667%");
        assertThat(shares.last()).hasText("33.3333333333%");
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

    @Test(description = "A new project holds the two built-in items with no table, and nothing of the old partners page", testName = "fe600a64-71cd-4305-b5c5-0aea4722469a", priority = 5, groups = "UC-016")
    public void aNewProjectHoldsTheTwoBuiltInItemsWithNoTableAndNothingOfTheOldPartnersPage() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        assertThat(builtInOn(kept, DISTRIBUTIONS).locator("[id^='items.chip.']")).hasCount(0);
        assertThat(element("web.item.partners")).hasCount(0);
        assertThat(capitalOn(kept).locator("[id^='items.chip.']")).hasCount(0);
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

    @Test(description = "A partner's table of the distributions names their capital table on New table, and its tab shows their lines, overdrawn below zero", testName = "4a2d1b6f-1822-4ef1-aa3b-26923f5c87c6", priority = 7, groups = "UC-016")
    public void aPartnersTableOfTheDistributionsNamesTheirCapitalTableAndItsTabShowsTheirLinesOverdrawnBelowZero() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull Locator distributions = builtInOn(kept, DISTRIBUTIONS);
        newTableOf(distributions);
        element("table.name").fill("Partner A");
        element("table.capitalTable").selectOption(new SelectOption().setLabel("Partner A"));
        element("table.save").click();
        assertThat(element("web.popup")).isHidden();
        assertThat(distributions.locator("[id^='items.chip.']")).hasText(new String[]{"Partner A"});
        moved("Partner A", PUT_IN, "900");
        moved("Partner A", DISTRIBUTIONS, TAKE_OUT, "1000");
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("distributions");
        assertThat(element("itemReport.title")).hasText(DISTRIBUTIONS);
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(1);
        page.locator("tr[id^='itemReport.table.']").click();
        final @NotNull String lines = "[id^='itemReport.partner.'][id$='.";
        assertThat(page.locator(lines + "capital.figure']")).hasText("900.00");
        assertThat(page.locator(lines + "share.figure']")).hasText("100.0000000000%");
        assertThat(page.locator(lines + "rate.figure']")).hasText("0.0000000000%");
        assertThat(page.locator(lines + "profit.figure']")).hasText("0.00");
        assertThat(page.locator(lines + "due.figure']")).hasText("900.00");
        assertThat(page.locator(lines + "remaining.figure']")).hasText("(100.00)");
        assertThat(page.locator(lines + "overdrawn']")).hasText(Words.of("ar", "reports.overdrawn"));
    }

    @Test(description = "The capital's and the distributions' tabs stand gray without seePartnersEquity and open with it", testName = "e533b472-dafc-4dfc-bc78-5b586785df1a", priority = 8, groups = "UC-016")
    public void theCapitalsAndTheDistributionsTabsStandGrayWithoutSeePartnersEquityAndOpenWithIt() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        Web.atHome(kept, People.in(kept));
        for (final @NotNull String item : List.of("capital", "distributions")) {
            assertThat(element("web.item." + item)).hasAttribute("aria-disabled", "true");
            assertThat(element("web.item." + item)).hasAttribute("title", Words.needs("seePartnersEquity"));
        }
        Web.atHome(kept, People.in(kept, "seePartnersEquity", "seeItemReports"));
        Web.openItem("capital");
        assertThat(element("itemReport.title")).hasText(CAPITAL);
    }

    @Test(description = "The home shows the capital in a box of its own and no partners' equity box, the distributions in Sales and profit", testName = "78065617-48f5-463a-b068-9012d08ef590", priority = 9,
            groups = "UC-049")
    public void theHomeShowsTheCapitalInABoxOfItsOwnAndNoPartnersEquityBox() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addDistribution(kept, "Partner A", Ledger.addCapital(kept, "Partner A").getFirst());
        Web.atHome(kept);
        moved("Partner A", PUT_IN, "800");
        moved("Partner A", DISTRIBUTIONS, TAKE_OUT, "50");
        final @NotNull Page page = Web.atHome(kept);
        assertThat(element("summary.capital")).containsText("800.00");
        assertThat(page.locator("[id^='summary.partners']")).hasCount(0);
        Ledger.sells(kept, true);
        Web.atHome(kept);
        assertThat(element("summary.sales.netProfit.figure")).hasText("(100.00)");
        assertThat(element("summary.sales.distributions.figure")).hasText("50.00");
    }

    @Test(description = "Add entry's table list and New user's table ticks name a built-in item in the person's language", testName = "a8674e3f-6750-48b0-a85b-3d47932a041f", priority = 10,
            groups = "UC-016")
    public void addEntrysTableListAndNewUsersTableTicksNameABuiltInItemInThePersonsLanguage() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull String capital = Words.of("en", "items.capital");
        Web.atHome(kept, "en");
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        assertThat(element("addEntry.table").locator("option").filter(new Locator.FilterOptions().setHasText("Partner A"))).hasText("Partner A (" + capital + ")");
        Web.openItem("users");
        element("users.new").click();
        assertThat(element("tables.item." + Ledger.builtIn(kept, "capitalItemId") + ".title")).hasText(capital);
    }

    @Test(description = "A partner's table of the distributions shows its capital table on its Edit, and another chosen there is kept", testName = "0ae90b18-f859-4d19-9b00-b9975b15235c", priority = 11,
            groups = "UC-016")
    public void aPartnersTableOfTheDistributionsShowsItsCapitalTableOnItsEditAndAnotherChosenThereIsKept() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital();
        final @NotNull List<String> capital = Ledger.addCapital(kept, "Partner A", "Partner B");
        final @NotNull String table = Ledger.addDistribution(kept, "Partner A", capital.getFirst());
        final @NotNull Locator chip = builtInOn(kept, DISTRIBUTIONS).locator("[id='items.chip." + table + "']");
        Web.idle();
        chip.click();
        assertThat(element("table.capitalTable")).hasValue(capital.getFirst());
        element("table.capitalTable").selectOption(capital.getLast());
        element("table.save").click();
        assertThat(element("web.popup")).isHidden();
        Web.idle();
        chip.click();
        assertThat(element("table.capitalTable")).hasValue(capital.getLast());
    }
    @Test(description = "An English reader finds a built-in item named in English on an entry's row, in History and in its report", testName = "3c8d989b-cd55-4274-83e4-db2929d3a4fe",
            priority = 12, groups = "UC-016")
    public void anEnglishReaderFindsABuiltInItemNamedInEnglishOnAnEntrysRowInHistoryAndInItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital();
        final @NotNull String entry = Ledger.putIn(kept, Ledger.addCapital(kept, "Partner A").getFirst(), 500);
        final @NotNull String capital = Words.of("en", "items.capital");
        final @NotNull Page page = Web.atHome(kept, "en");
        element("web.item.entries").click();
        assertThat(element("entries.row." + entry)).containsText("Partner A (" + capital + ")");
        assertThat(element("entries.row." + entry)).not().containsText(CAPITAL);
        Web.openItem("projectHistory");
        assertThat(page.locator("[id^='projectHistory.line.']").filter(new Locator.FilterOptions().setHasText(capital)).first()).isVisible();
        assertThat(element("projectHistory.lines")).not().containsText(CAPITAL);
        Web.openItem("capital");
        assertThat(element("itemReport.total")).hasText("500.00 \u20C1");
    }
}
