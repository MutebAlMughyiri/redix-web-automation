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
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;
import static redix.support.TablePopup.inTable;
import static redix.support.TablePopup.required;
import static redix.support.Web.panelAction;

/**
 * The web's Main categories and Items (UC-012, redix-api #196 R1, R3, R5), every form in the one popup, on a new manager's project made through the API:
 * its Works holds Excavation, whose one table ticks the supplier, the payment method and the attachment besides the five fixed columns.
 */
public class StructureTest {
    /** The five columns every table ticks, as a new project names them (R7). */
    private static final @NotNull List<String> FIXED = List.of("التاريخ", "الوصف", "نوع الحركة", "الحساب", "المبلغ");

    /** The page the side menu's item opens, whose title is title, for kept's manager. */
    private static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull String title) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem(item);
        assertThat(element(title)).isVisible();
        return page;
    }

    /** Main categories of a new manager's project. */
    private static @NotNull Page onCategories() {
        return onCategories(Ledger.withEntries(List.of(), List.of()));
    }

    /** Main categories of kept's project. */
    private static @NotNull Page onCategories(final @NotNull Ledger.Kept kept) {
        return on(kept, "categories", "categories.title");
    }

    /** Items of a new manager's project. */
    private static @NotNull Page onItems() {
        return onItems(Ledger.withEntries(List.of(), List.of()));
    }

    /** Items of kept's project. */
    private static @NotNull Page onItems(final @NotNull Ledger.Kept kept) {
        return on(kept, "items", "items.title");
    }

    /** Excavation's panel on Items of kept's project. */
    private static @NotNull Page onExcavation(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = onItems(kept);
        openItem(page, "Excavation");
        return page;
    }

    /** Excavation's panel on Items of a new manager's project. */
    private static @NotNull Page onExcavation() {
        return onExcavation(Ledger.withEntries(List.of(), List.of()));
    }

    /** A new manager's project with the suppliers names. */
    private static @NotNull Ledger.Kept withSuppliers(final @NotNull String... names) {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        for (final @NotNull String name : names) {
            Ledger.addSupplier(kept, name);
        }
        return kept;
    }

    /** The popup is closed: a form was kept, or left. */
    private static void popupClosed() {
        assertThat(element("web.popup")).isHidden();
    }

    /** Adds the expense category named name through New main category; its panel shows it. */
    private static void newCategory(final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("category.save").click();
        popupClosed();
        assertThat(element("category.title")).hasText(name);
    }

    /** Adds the revenue category named name through New main category; its panel shows it. */
    private static void newRevenueCategory(final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("categories.categorySide.revenue.input").check();
        element("category.save").click();
        popupClosed();
        assertThat(element("category.title")).hasText(name);
    }

    /** Adds, from the category's panel in front, the item named name in it, through New item; its panel shows it. */
    private static void addItem(final @NotNull Page page, final @NotNull String name) {
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        element("item.name").fill(name);
        element("item.save").click();
        popupClosed();
        assertThat(element("item.title")).hasText(name);
    }

    /** Adds from Items the expense item named name, standing alone; its panel shows it. */
    private static void newItem(final @NotNull String name) {
        element("items.add").click();
        element("item.name").fill(name);
        element("item.save").click();
        popupClosed();
        assertThat(element("item.title")).hasText(name);
    }

    /** Adds from Items the revenue item named name, standing alone; its panel shows it. */
    private static void newRevenueItem(final @NotNull String name) {
        element("items.add").click();
        element("item.name").fill(name);
        element("categories.side.revenue.input").check();
        assertThat(element("categories.side.revenue.input")).isChecked();
        element("item.save").click();
        popupClosed();
        assertThat(element("item.title")).hasText(name);
    }

    /** The row of Items whose item is named name, exactly. */
    private static @NotNull Locator itemRow(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHas(page.locator("[id^='items.name.']",
                new Page.LocatorOptions().setHasText(Pattern.compile("^" + Web.literal(name) + "$")))));
    }

    /** The line of Main categories named name. */
    private static @NotNull Locator line(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='categories.line.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    /** Opens the item named name in the details panel, from its row on Items. */
    private static void openItem(final @NotNull Page page, final @NotNull String name) {
        itemRow(page, name).locator("[id^='items.name.']").click();
        assertThat(element("item.title")).hasText(name);
    }

    /** The names of the tables of the item in the details panel, in order. */
    private static @NotNull Locator tableNames(final @NotNull Page page) {
        return page.locator("button[id^='item.table.'][id$='.open']");
    }

    /** The tables of the item in the details panel, in order. */
    private static @NotNull Locator tables(final @NotNull Page page) {
        return page.locator("[id='item.tables'] > li");
    }

    /** Opens in the popup the table named name of the item in the details panel. */
    private static void openTable(final @NotNull Page page, final @NotNull String name) {
        tableNames(page).filter(new Locator.FilterOptions().setHasText(name)).click();
        assertThat(element("table.popupTitle")).hasText(Words.of("ar", "tables.edit"));
    }

    /** Opens New table for the item in the details panel. */
    private static void askNewTable() {
        panelAction("item", "categories.newTable").click();
        assertThat(element("table.popupTitle")).hasText(Words.of("ar", "tables.new"));
    }

    /** Adds the table named name to the item in the details panel through New table. */
    private static void newTable(final @NotNull String name) {
        askNewTable();
        element("table.name").fill(name);
        element("table.save").click();
        popupClosed();
    }

    /** Asks New table for the item in the details panel to be a contract to the supplier named contractor. */
    private static void askContract(final @NotNull String contractor) {
        askNewTable();
        element("table.contract.input").check();
        element("table.contractor").selectOption(new SelectOption().setLabel(contractor));
    }

    /** Deletes, asked first, the only table of the item in the panel, refused because it holds entries. */
    private static void refusesToGo(final @NotNull Page page) {
        tableNames(page).first().click();
        element("table.delete").click();
        element("table.deletion.save").click();
        assertThat(element("table.deleteForm.refusal")).hasText(Words.of("ar", "categories.tableHasEntries"));
        element("table.deletion.cancel").click();
        assertThat(tables(page)).hasCount(1);
    }

    /** Asks for Excavation, in the panel, to be of the revenue, taken out of its main category first. */
    private static void asksForRevenue() {
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        panelAction("item", "categories.item.side").click();
        element("categories.side.revenue.input").check();
        element("item.save").click();
    }

    @Test(description = "New main category, New item in it and Rename work in the popup, which each closes", testName = "a7e2c9d4-1b3f-4e6a-9c8d-2f5b7e0a1c36", priority = 1)
    public void newMainCategoryNewItemInItAndRenameWorkInThePopupWhichEachCloses() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        addItem(page, "Paint");
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideExpenses"));
        assertThat(element("item.category")).hasText("Finishing");
        panelAction("item", "categories.item.rename").click();
        assertThat(element("item.name")).hasValue("Paint");
        element("item.name").fill("Painting");
        element("item.save").click();
        popupClosed();
        assertThat(element("item.title")).hasText("Painting");
        assertThat(line(page, "Finishing")).containsText("1");
        Web.openItem("items");
        assertThat(itemRow(page, "Painting")).isVisible();
    }

    @Test(description = "An item moved with Alt+Down, or dragged, keeps its new place", testName = "d4b8f1e3-6c2a-4b7d-8e9f-3a1c5d7b2e60", priority = 2)
    public void anItemMovedWithAltDownOrDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onItems();
        element("items.add").click();
        element("item.name").fill("Tiles");
        element("categories.itemCategory").selectOption(new SelectOption().setLabel("Works"));
        element("item.save").click();
        popupClosed();
        final @NotNull Locator works = page.locator("tbody[id^='items.group.']").filter(new Locator.FilterOptions().setHasText("Works")).locator("[id^='items.name.']");
        assertThat(works).hasText(new String[]{"Excavation", "Tiles"});
        itemRow(page, "Excavation").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(works).hasText(new String[]{"Tiles", "Excavation"});
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(works).hasText(new String[]{"Tiles", "Excavation"});
        Web.idle();
        itemRow(page, "Excavation").dragTo(itemRow(page, "Tiles"), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(works).hasText(new String[]{"Excavation", "Tiles"});
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(works).hasText(new String[]{"Excavation", "Tiles"});
    }

    @Test(description = "New table, a table's Edit, a table moved with Alt+Up, and Delete asked first, from an item's panel", testName = "3c7a9e15-8b2d-4f6c-a1e9-5d0b7f2c4e83", priority = 3)
    public void newTableATablesEditATableMovedWithAltUpAndDeleteAskedFirstFromAnItemsPanel() {
        final @NotNull Page page = onExcavation();
        newTable("Ground floor");
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Ground floor"});
        openTable(page, "Ground floor");
        assertThat(element("table.name")).hasValue("Ground floor");
        element("table.name").fill("Basement");
        element("table.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Basement"});
        assertThat(itemRow(page, "Excavation").locator("[id^='items.chip.']")).hasText(new String[]{"Excavation", "Basement"});
        tableNames(page).last().focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(tableNames(page)).hasText(new String[]{"Basement", "Excavation"});
        Web.idle();
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(itemRow(page, "Excavation").locator("[id^='items.chip.']")).hasText(new String[]{"Basement", "Excavation"});
        openItem(page, "Excavation");
        openTable(page, "Basement");
        element("table.delete").click();
        assertThat(element("table.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("table.deletion.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation"});
    }

    @Test(description = "Every name in the structure is required and holds the API's longest name", testName = "fe06e797-a4d6-414f-b92a-04c76e950107", priority = 4)
    public void everyNameInTheStructureIsRequiredAndHoldsTheApisLongestName() {
        final @NotNull Page page = onCategories();
        element("categories.add").click();
        assertThat(element("category.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("category.name"), "an empty category");
        element("category.name").fill("Finishing");
        element("category.save").click();
        popupClosed();
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("item.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("item.name"), "an empty item");
        element("item.cancel").click();
        popupClosed();
        Web.openItem("items");
        openItem(page, "Excavation");
        askNewTable();
        assertThat(element("table.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
    }

    @Test(description = "An item stands alone under its side, a line of its own on Main categories, until it is moved to a main category, and out again",
            testName = "87c9eb08-65c4-4218-954c-3041c6a23d3a", priority = 5)
    public void anItemStandsAloneUnderItsSideALineOfItsOwnOnMainCategoriesUntilItIsMovedToAMainCategoryAndOutAgain() {
        final @NotNull Page page = onItems();
        newItem("Safety");
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        assertThat(element("items.group.alone.expenses")).containsText("Safety");
        Web.openItem("categories");
        assertThat(line(page, "Safety")).containsText(Words.of("ar", "categories.standsAlone"));
        assertThat(line(page, "Works")).containsText("1");
        line(page, "Safety").click();
        assertThat(element("item.title")).hasText("Safety");
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption(new SelectOption().setLabel("Works"));
        element("item.save").click();
        popupClosed();
        assertThat(element("item.category")).hasText("Works");
        assertThat(line(page, "Safety")).hasCount(0);
        assertThat(line(page, "Works")).containsText("2");
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        assertThat(line(page, "Safety")).isVisible();
    }

    @Test(description = "An item added in a revenue category takes its side", testName = "32c0b452-d948-4ec3-96bb-46ed82ac05d6", priority = 6)
    public void anItemAddedInARevenueCategoryTakesItsSide() {
        final @NotNull Page page = onCategories();
        newRevenueCategory("Sales");
        assertThat(element("category.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("categories.side.revenue.input")).isChecked();
        assertThat(element("categories.itemCategory").locator("option:checked")).hasText("Sales");
        element("item.name").fill("Villa sales");
        element("item.save").click();
        popupClosed();
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        Web.openItem("items");
        assertThat(element("items.table.revenue")).containsText("Villa sales");
        assertThat(element("items.table.expenses")).not().containsText("Villa sales");
    }

    @Test(description = "A main category is deleted, asked first, only while it is empty", testName = "b012d0cc-a010-44c0-a3a8-3c9eae37bedc", priority = 7)
    public void aMainCategoryIsDeletedAskedFirstOnlyWhileItIsEmpty() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        addItem(page, "Paint");
        line(page, "Finishing").click();
        assertThat(element("category.title")).hasText("Finishing");
        element("category.actions").click();
        page.locator("[id^='categories.delete.']").click();
        element("category.deleteConfirm").click();
        assertThat(element("category.refusal")).hasText(Words.of("ar", "categories.categoryHasItems"));
        Web.openItem("items");
        openItem(page, "Paint");
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        Web.openItem("categories");
        line(page, "Finishing").click();
        assertThat(element("category.title")).hasText("Finishing");
        element("category.actions").click();
        page.locator("[id^='categories.delete.']").click();
        assertThat(element("category.deleteQuestion.0")).hasText(Words.of("ar", "swipe.question"));
        element("category.deleteConfirm").click();
        assertThat(line(page, "Finishing")).hasCount(0);
    }

    @Test(description = "A table holds the five fixed columns, locked, the four besides the description required and locked", testName = "a2961b12-cfdc-428d-b8a8-23242021b8fb",
            priority = 8)
    public void aTableHoldsTheFiveFixedColumnsLockedTheFourBesidesTheDescriptionRequiredAndLocked() {
        final @NotNull Page page = onExcavation();
        askNewTable();
        for (final @NotNull String fixed : FIXED) {
            assertThat(inTable(page, fixed)).isChecked();
            assertThat(inTable(page, fixed)).isDisabled();
        }
        assertThat(required(page, "الوصف")).not().isChecked();
        assertThat(required(page, "الوصف")).isEnabled();
        for (final @NotNull String asked : List.of("التاريخ", "نوع الحركة", "الحساب", "المبلغ")) {
            assertThat(required(page, asked)).isChecked();
            assertThat(required(page, asked)).isDisabled();
        }
        required(page, "الوصف").check();
        element("table.name").fill("Visits");
        element("table.save").click();
        popupClosed();
        openTable(page, "Visits");
        assertThat(inTable(page, "التاريخ")).isChecked();
        assertThat(required(page, "الوصف")).isChecked();
    }

    @Test(description = "A new project's first table holds the five fixed columns alone", testName = "27a60cdb-5b14-411a-837b-78e528000c3a", priority = 9)
    public void aNewProjectsFirstTableHoldsTheFiveFixedColumnsAlone() {
        final @NotNull Page page = onItems(Ledger.empty());
        assertThat(element("items.empty.expenses")).isVisible();
        newItem("Plumbing");
        askNewTable();
        assertThat(page.locator("tr[id^='table.column.']")).hasCount(5);
        for (final @NotNull String fixed : FIXED) {
            assertThat(inTable(page, fixed)).isChecked();
        }
        element("table.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Plumbing"});
    }

    @Test(description = "Column missing? opens Columns and closes the popup", testName = "0774b015-c6a8-49fb-96f0-7ae25d6faa54", priority = 10)
    public void columnMissingOpensColumnsAndClosesThePopup() {
        onExcavation();
        askNewTable();
        assertThat(element("table.missingColumn")).hasText(Words.of("ar", "tables.missingColumn"));
        element("table.missingColumn").click();
        assertThat(element("columns.title")).isVisible();
        popupClosed();
    }

    @Test(description = "New table ticked a contract asks its contractor and its value", testName = "47d470b2-23bd-4927-a05a-287963ae6a5b", priority = 11)
    public void newTableTickedAContractAsksItsContractorAndItsValue() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askNewTable();
        assertThat(element("table.contractor")).hasCount(0);
        element("table.name").fill("Typed first");
        element("table.contract.input").check();
        assertThat(element("table.name")).hasValue("Typed first");
        element("table.contractor").selectOption(new SelectOption().setLabel("Contractor"));
        element("table.value").fill("5,000");
        element("table.save").click();
        popupClosed();
        element("web.item.contracts").click();
        final @NotNull Locator row = page.locator("[id^='contracts.row.']").filter(new Locator.FilterOptions().setHasText("Contractor"));
        assertThat(row.locator("[id^='contracts.valueOf.']")).hasText("5,000.00");
        assertThat(row).containsText("Excavation");
    }

    @Test(description = "A contract with no contractor or no value is refused with its words, and what was typed stays", testName = "302a32d1-cc79-4939-8e0d-0dfcc7aef3f1",
            priority = 12)
    public void aContractWithNoContractorOrNoValueIsRefusedWithItsWordsAndWhatWasTypedStays() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askNewTable();
        element("table.contract.input").check();
        element("table.value").fill("0");
        element("table.save").click();
        assertThat(element("table.form.refusal")).isVisible();
        assertThat(element("table.value")).hasValue("0");
        assertThat(element("table.contract.input")).isChecked();
        element("table.popupClose").click();
        popupClosed();
        assertThat(tables(page)).hasCount(1);
    }

    @Test(description = "An item's side changes while nothing is entered in it", testName = "71a73b21-c8db-4da5-a7c1-419a9880f074", priority = 13)
    public void anItemsSideChangesWhileNothingIsEnteredInIt() {
        onItems();
        newItem("Rent");
        panelAction("item", "categories.item.side").click();
        element("categories.side.revenue.input").check();
        element("item.save").click();
        popupClosed();
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        assertThat(element("items.table.revenue")).containsText("Rent");
    }

    @Test(description = "Unticking a column whose values entries hold asks first, then takes the values from that table alone", testName = "0d0ead63-b3b1-4d0d-8f63-8063d5393e17",
            priority = 14)
    public void untickingAColumnWhoseValuesEntriesHoldAsksFirstThenTakesTheValuesFromThatTableAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String truck = Ledger.withColumn(kept, "Truck", "text", false);
        Ledger.draftWith(kept, Map.of(truck, "T-1"));
        final @NotNull Page page = onExcavation(kept);
        openTable(page, "Excavation");
        inTable(page, "Truck").uncheck();
        inTable(page, "طريقة الدفع").uncheck();
        element("table.save").click();
        assertThat(element("table.warning.0")).hasText(Words.of("ar", "tables.untickWarning").replace("{0}", "Truck").replace("{1}", "1"));
        assertThat(element("table.warning.1")).hasCount(0);
        assertThat(inTable(page, "Truck")).not().isChecked();
        element("table.popupClose").click();
        openTable(page, "Excavation");
        assertThat(inTable(page, "Truck")).isChecked();
        inTable(page, "Truck").uncheck();
        element("table.save").click();
        assertThat(element("table.warning.0")).isVisible();
        element("table.save").click();
        popupClosed();
        openTable(page, "Excavation");
        assertThat(inTable(page, "Truck")).not().isChecked();
    }

    @Test(description = "A table without a name shows the name of its item, whatever the item is called", testName = "cc3817e7-24f7-4238-9a2d-11f823f2ca78", priority = 17)
    public void aTableWithoutANameShowsTheNameOfItsItemWhateverTheItemIsCalled() {
        final @NotNull Page page = onItems();
        newItem("Plumbing");
        newTable("   ");
        assertThat(tableNames(page)).hasText(new String[]{"Plumbing"});
        panelAction("item", "categories.item.rename").click();
        element("item.name").fill("Pipes");
        element("item.save").click();
        popupClosed();
        assertThat(element("item.title")).hasText("Pipes");
        assertThat(tableNames(page)).hasText(new String[]{"Pipes"});
        assertThat(itemRow(page, "Pipes").locator("[id^='items.chip.']")).hasText(new String[]{"Pipes"});
    }

    @Test(description = "A second table without a name, or named as the item, is refused", testName = "4bf2b192-5ba1-4e90-adf9-f05118ced5f9", priority = 19)
    public void aSecondTableWithoutANameOrNamedAsTheItemIsRefused() {
        final @NotNull Page page = onExcavation();
        for (final @NotNull String taken : List.of("", "Excavation", "  Excavation  ")) {
            askNewTable();
            element("table.name").fill(taken);
            element("table.save").click();
            assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
            element("table.cancel").click();
            popupClosed();
        }
        assertThat(tables(page)).hasCount(1);
    }

    @Test(description = "A table renamed to the name of another keeps its own", testName = "b28d4a02-6e60-4685-bba2-d52548dc9bd8", priority = 20)
    public void aTableRenamedToTheNameOfAnotherKeepsItsOwn() {
        final @NotNull Page page = onExcavation();
        newTable("Ground floor");
        openTable(page, "Ground floor");
        element("table.name").fill("Excavation");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        element("table.cancel").click();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Ground floor"});
    }

    @Test(description = "A table name with signs is shown as it was typed", testName = "c5326ed5-76b0-4666-9fa1-ca6c202dab1f", priority = 21)
    public void aTableNameWithSignsIsShownAsItWasTyped() {
        final @NotNull Page page = onExcavation();
        newTable("<b>Bold</b> & \"quoted\"");
        assertThat(element("item.tables").locator("b")).hasCount(0);
        assertThat(tableNames(page).last()).hasText("<b>Bold</b> & \"quoted\"");
        assertThat(itemRow(page, "Excavation").locator("[id^='items.chip.']").last()).hasText("<b>Bold</b> & \"quoted\"");
    }

    @Test(description = "A table holding entries is not deleted and does not become a contract", testName = "bd3b1137-c470-4de8-bfef-be413f1b36c7", priority = 22)
    public void aTableHoldingEntriesIsNotDeletedAndDoesNotBecomeAContract() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addSupplier(kept, "Contractor");
        final @NotNull Page page = onExcavation(kept);
        refusesToGo(page);
        openTable(page, "Excavation");
        element("table.contract.input").check();
        element("table.contractor").selectOption(new SelectOption().setLabel("Contractor"));
        element("table.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableHasEntries"));
        element("table.cancel").click();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation"});
    }

    @Test(description = "A table with an entry waiting for approval is not deleted", testName = "50ae5c7e-21a5-4171-812b-651ba2050f33", priority = 23)
    public void aTableWithAnEntryWaitingForApprovalIsNotDeleted() {
        refusesToGo(onExcavation(Ledger.withEntries(List.of(), List.of(100))));
    }

    @Test(description = "A table whose entry was removed after its approval is not deleted, and the message says why", testName = "a417c914-6d9f-4d2a-a370-7f8743ab58dd", priority = 24)
    public void aTableWhoseEntryWasRemovedAfterItsApprovalIsNotDeletedAndTheMessageSaysWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.removeApproved(kept, kept.entryIds().getFirst());
        final @NotNull Page page = onExcavation(kept);
        assertThat(page.locator("[id^='item.table.'][id$='.line']").first()).containsText(Words.of("ar", "reports.entriesCount").replace("{0}", "0"));
        tableNames(page).first().click();
        element("table.delete").click();
        element("table.deletion.save").click();
        assertThat(element("table.deleteForm.refusal")).containsText("حُذفت بعد اعتمادها");
    }

    @Test(description = "An item holding entries, or one removed after its approval, does not change its side", testName = "9e43edab-e6a1-46f7-ba80-ee270d1f6b6c", priority = 25)
    public void anItemHoldingEntriesOrOneRemovedAfterItsApprovalDoesNotChangeItsSide() {
        for (final boolean isRemoved : List.of(false, true)) {
            final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
            if (isRemoved) {
                Ledger.removeApproved(kept, kept.entryIds().getFirst());
            }
            onExcavation(kept);
            asksForRevenue();
            assertThat(element("item.form.refusal")).hasText(Words.of("ar", "categories.itemHasEntries"));
            assertThat(element("item.form.refusal")).containsText("حُذفت بعد اعتمادها");
        }
    }

    @Test(description = "An item holding a contract does not change its side", testName = "dcba2887-baf3-4e19-aa0f-67a79f568811", priority = 26)
    public void anItemHoldingAContractDoesNotChangeItsSide() {
        onExcavation(Ledger.withContract(1000));
        asksForRevenue();
        assertThat(element("item.form.refusal")).hasText(Words.of("ar", "categories.itemHasContract"));
    }

    @Test(description = "A revenue item's table is never a contract", testName = "c8d37a58-1cc6-4bda-893f-a02de2b1a48b", priority = 27)
    public void aRevenueItemsTableIsNeverAContract() {
        onItems(withSuppliers("Contractor"));
        newRevenueItem("Rent");
        askNewTable();
        assertThat(element("table.contract")).hasCount(0);
        assertThat(element("table.contractor")).hasCount(0);
        assertThat(element("table.name")).isVisible();
    }

    @Test(description = "New table makes a contract, which says what remains of it", testName = "6771504a-6efe-4062-b6b0-94bddfa1a4f7", priority = 28)
    public void newTableMakesAContractWhichSaysWhatRemainsOfIt() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askContract("Contractor");
        element("table.value").fill("5,000");
        element("table.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Contractor"});
        final @NotNull Locator said = page.locator("[id^='item.table.'][id$='.line']").last();
        assertThat(said).containsText(Words.of("ar", "tables.isContract"));
        assertThat(said).containsText("5,000.00");
        assertThat(itemRow(page, "Excavation").locator("[id^='items.chip.']").last()).hasClass(Pattern.compile("contract"));
    }

    @Test(description = "A contract of open value asks no value and says what it is", testName = "2d84e1be-26bd-4dc7-982c-ddd5494e2f84", priority = 29)
    public void aContractOfOpenValueAsksNoValueAndSaysWhatItIs() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askContract("Contractor");
        element("table.openValue.input").check();
        element("table.save").click();
        popupClosed();
        final @NotNull Locator said = page.locator("[id^='item.table.'][id$='.line']").last();
        assertThat(said).containsText(Words.of("ar", "contracts.openValue"));
        assertThat(said).not().containsText(Words.of("ar", "contracts.remaining"));
    }

    @Test(description = "A contract takes a value above zero with two decimals at most", testName = "6662c124-4235-4d53-b0d3-8e13b49ebe8e", priority = 30)
    public void aContractTakesAValueAboveZeroWithTwoDecimalsAtMost() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askContract("Contractor");
        for (final @NotNull String wrong : List.of("abc", "-5", "1.234")) {
            element("table.value").fill(wrong);
            assertTrue(Web.refuses("table.value"), wrong);
        }
        for (final @NotNull String wrong : List.of("0", "")) {
            element("table.value").fill(wrong);
            element("table.save").click();
            assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.invalidValue"));
            Web.idle();
        }
        element("table.cancel").click();
        assertThat(tables(page)).hasCount(1);
    }

    @Test(description = "A contract with no contractor is refused with its words", testName = "686d5ff5-8b83-4e57-92c3-d6c43ea0db2d", priority = 31)
    public void aContractWithNoContractorIsRefusedWithItsWords() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        askNewTable();
        element("table.contract.input").check();
        element("table.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.unknownSupplier"));
        assertThat(element("table.value")).hasValue("1000");
        element("table.cancel").click();
        assertThat(tables(page)).hasCount(1);
    }

    @Test(description = "An empty table becomes a contract, and a table again", testName = "c9b2baf9-e446-43b0-9e24-95c36e5876d1", priority = 32)
    public void anEmptyTableBecomesAContractAndATableAgain() {
        final @NotNull Page page = onExcavation(withSuppliers("Contractor"));
        newTable("Ground floor");
        openTable(page, "Ground floor");
        element("table.contract.input").check();
        element("table.contractor").selectOption(new SelectOption().setLabel("Contractor"));
        element("table.value").fill("1000");
        element("table.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Contractor"});
        openTable(page, "Contractor");
        element("table.contract.input").uncheck();
        assertThat(element("table.contractor")).hasCount(0);
        element("table.name").fill("Ground floor");
        element("table.save").click();
        popupClosed();
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Ground floor"});
        element("web.item.contracts").click();
        assertThat(element("contracts.title")).isVisible();
        assertThat(page.locator("[id^='contracts.row.']")).hasCount(0);
    }

    @Test(description = "Cancel keeps a table whose deletion was asked", testName = "b9e3bf87-c2f8-4021-b598-6d30bc27eb3e", priority = 33)
    public void cancelKeepsATableWhoseDeletionWasAsked() {
        final @NotNull Page page = onExcavation();
        newTable("Ground floor");
        openTable(page, "Ground floor");
        element("table.delete").click();
        element("table.deletion.cancel").click();
        popupClosed();
        assertThat(tables(page)).hasCount(2);
    }

    @Test(description = "The search finds an item by its name or its main category's, and says when none matches", testName = "3e610dac-dd4e-4da6-9789-a7fd39606ba5",
            priority = 34)
    public void theSearchFindsAnItemByItsNameOrItsMainCategorysAndSaysWhenNoneMatches() {
        final @NotNull Page page = onItems();
        newItem("Safety");
        Web.openSearch("items");
        element("items.search").fill("Exca");
        assertThat(itemRow(page, "Excavation")).isVisible();
        assertThat(itemRow(page, "Safety")).hasCount(0);
        element("items.search").fill("Works");
        assertThat(itemRow(page, "Excavation")).isVisible();
        element("items.search").fill("No such item");
        assertThat(element("items.empty.expenses")).hasText(Words.of("ar", "categories.empty"));
        element("items.search").fill("");
        assertThat(page.locator("tr[id^='items.item.']")).hasCount(2);
    }

    @Test(description = "A table dragged keeps its new place", testName = "cf6e04f3-6d46-4ba6-aa69-fdc3f4c2985e", priority = 35)
    public void aTableDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onExcavation();
        newTable("Ground floor");
        tables(page).last().dragTo(tables(page).first(), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(tableNames(page)).hasText(new String[]{"Ground floor", "Excavation"});
        Web.idle();
        page.reload();
        assertThat(element("items.title")).isVisible();
        openItem(page, "Excavation");
        assertThat(tableNames(page)).hasText(new String[]{"Ground floor", "Excavation"});
    }

    @Test(description = "The search of the contractors narrows them", testName = "9e052c71-478d-452d-9aa3-a9d8ff437267", priority = 36)
    public void theSearchOfTheContractorsNarrowsThem() {
        onExcavation(withSuppliers("Contractor", "Builder"));
        askNewTable();
        element("table.contract.input").check();
        assertThat(element("table.contractor")).containsText("Contractor");
        element("table.contractorSearch").fill("Build");
        assertThat(element("table.contractor").locator("option")).hasCount(2);
        assertThat(element("table.contractor")).containsText("Builder");
        assertThat(element("table.contractor")).not().containsText("Contractor");
    }

    @Test(description = "Whoever may not keep the settings adds no contract and changes none", testName = "f5b9da27-b9ad-413a-92d6-d594697c36b7", priority = 37)
    public void whoeverMayNotKeepTheSettingsAddsNoContractAndChangesNone() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(1000);
        final @NotNull Page page = Web.page();
        Web.signIn(People.in(kept, "manageStructure"));
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("items");
        openItem(page, "Excavation");
        askNewTable();
        assertThat(element("table.contract")).hasCount(0);
        assertThat(element("table.name")).isVisible();
        element("table.cancel").click();
        openTable(page, "Contractor");
        assertThat(element("table.save")).isDisabled();
        assertThat(element("table.delete")).isDisabled();
    }

    @Test(description = "A new table is offered the columns of the newest table of its side", testName = "93541dc5-40d4-42ea-a388-b32f58b5c273", priority = 38)
    public void aNewTableIsOfferedTheColumnsOfTheNewestTableOfItsSide() {
        final @NotNull Page page = onItems();
        newItem("Plumbing");
        askNewTable();
        assertThat(inTable(page, "المورد")).isChecked();
        assertThat(inTable(page, "الاتفاقية")).not().isChecked();
        inTable(page, "الاتفاقية").check();
        element("table.save").click();
        popupClosed();
        newRevenueItem("Rent");
        askNewTable();
        assertThat(inTable(page, "المورد")).not().isChecked();
        element("table.cancel").click();
        Web.openItem("items");
        openItem(page, "Excavation");
        askNewTable();
        assertThat(inTable(page, "الاتفاقية")).isChecked();
    }

    @Test(description = "Escape closes the popup and leaves the details panel, then closes the panel", testName = "8ade6a5e-c709-4a82-8bd7-ea7f6ac14ad4", priority = 39)
    public void escapeClosesThePopupAndLeavesTheDetailsPanelThenClosesThePanel() {
        final @NotNull Page page = onExcavation();
        openTable(page, "Excavation");
        page.keyboard().press("Escape");
        popupClosed();
        assertThat(element("item.title")).isVisible();
        page.keyboard().press("Escape");
        assertThat(element("item.title")).isHidden();
    }

    @Test(description = "An item is added with no table, and one is added to it after from its row", testName = "1fb6929f-b27c-439b-9569-9ecfcc25187f", priority = 43)
    public void anItemIsAddedWithNoTableAndOneIsAddedToItAfterFromItsRow() {
        final @NotNull Page page = onItems();
        newItem("Plumbing");
        assertThat(tables(page)).hasCount(0);
        assertThat(itemRow(page, "Plumbing").locator("[id^='items.chip.']")).hasCount(0);
        itemRow(page, "Plumbing").locator("[id^='items.newTable.']").click();
        assertThat(element("table.popupTitle")).hasText(Words.of("ar", "tables.new"));
        element("table.save").click();
        popupClosed();
        assertThat(itemRow(page, "Plumbing").locator("[id^='items.chip.']")).hasText(new String[]{"Plumbing"});
        assertThat(tableNames(page)).hasText(new String[]{"Plumbing"});
    }

    @Test(description = "A finished project keeps its categories, items and tables as they are", testName = "b77c4d7a-cb19-4ec7-8f87-ed63c5841484", priority = 44)
    public void aFinishedProjectKeepsItsCategoriesItemsAndTablesAsTheyAre() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Ledger.close(kept);
        final @NotNull Page page = onCategories(kept);
        assertThat(element("categories.add")).isDisabled();
        assertThat(page.locator("tr[id^='categories.line.'][draggable=true]")).hasCount(0);
        Web.openItem("items");
        assertThat(element("items.add")).isDisabled();
        assertThat(page.locator("tr[id^='items.item.'][draggable=true]")).hasCount(0);
        assertThat(page.locator("[id^='items.newTable.']")).hasCount(0);
        assertThat(itemRow(page, "Excavation").locator("[id^='items.chip.']")).isDisabled();
    }
}
