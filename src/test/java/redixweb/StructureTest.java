// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Categories and items (redix-api #174, UC-012), on a new manager's project made through the API. */
public class StructureTest {
    /** Categories and items of a new manager's project, signed in as its manager. */
    private static @NotNull Page onCategories() {
        return onCategories(Ledger.withEntries(List.of(), List.of()));
    }

    /** Categories and items of kept's project, signed in as its manager. */
    private static @NotNull Page onCategories(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("categories");
        assertThat(element("categories.title")).isVisible();
        return page;
    }

    /** Adds the category named name through New category; its panel shows it. */
    private static void newCategory(final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("category.save").click();
        assertThat(element("category.title")).hasText(name);
    }

    /** Adds, from the category's panel in front, the item named name with one table, through Add item in its ⋮ menu; its panel shows it. */
    private static void addItem(final @NotNull Page page, final @NotNull String name) {
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        element("item.name").fill(name);
        element("item.save").click();
        assertThat(element("item.title")).hasText(name);
    }

    /** The panel of the first table of the item named name, on its Tables. */
    private static @NotNull Page onTable(final @NotNull String name) {
        final @NotNull Page page = onCategories();
        itemRow(page, name).click();
        panelAction("item", "categories.tables").click();
        page.locator("tr[id^='tables.row.']").first().click();
        assertThat(element("table.title")).isVisible();
        return page;
    }

    /** The Tables of the item named name of a new manager's project. */
    private static @NotNull Page onTables(final @NotNull String name) {
        return onTables(Ledger.withEntries(List.of(), List.of()), name);
    }

    /** The Tables of the item named name of kept's project. */
    private static @NotNull Page onTables(final @NotNull Ledger.Kept kept, final @NotNull String name) {
        final @NotNull Page page = onCategories(kept);
        itemRow(page, name).click();
        panelAction("item", "categories.tables").click();
        assertThat(element("tables.title")).containsText(name);
        return page;
    }

    /** The names of an item's tables, in order. */
    private static @NotNull Locator tableNames(final @NotNull Page page) {
        return page.locator("[id^='tables.name.']");
    }

    /** Adds the table named name through Add table; its panel shows it. */
    private static void newTable(final @NotNull String name) {
        element("tables.add").click();
        element("table.0.name").fill(name);
        element("table.save").click();
        assertThat(element("table.title")).hasText(name);
    }

    /** Sends a contract of value to Contractor through Add table. */
    private static void newContract(final @NotNull String value) {
        element("tables.add").click();
        element("table.0.contract.input").check();
        element("table.0.contractor").selectOption(optionOf("table.0.contractor", "Contractor"));
        element("table.0.value").fill(value);
        element("table.save").click();
    }

    /** A new manager's project with the suppliers names. */
    private static @NotNull Ledger.Kept withSuppliers(final @NotNull String... names) {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        for (final @NotNull String name : names) {
            Ledger.addSupplier(kept, name);
        }
        return kept;
    }

    /** Deletes the only table of the Tables in front, refused because it holds entries. */
    private static void refusesToGo(final @NotNull Page page) {
        page.locator("tr[id^='tables.row.']").click();
        panelAction("table", "tables.delete").click();
        element("table.deleteConfirm").click();
        assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.tableHasEntries"));
        assertThat(tableNames(page)).hasCount(1);
    }

    /** Asks for Excavation to be of the revenue, taken out of its main category first. */
    private static void asksForRevenue(final @NotNull Page page) {
        itemRow(page, "Excavation").click();
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        panelAction("item", "categories.item.side").click();
        element("categories.side.revenue.input").check();
        element("item.save").click();
    }

    /** The row of the item named name. */
    private static @NotNull Locator itemRow(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='categories.item.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    /** The choice named name of the select whose id is select: its value. */
    private static @NotNull String optionOf(final @NotNull String select, final @NotNull String name) {
        return element(select).locator("option").filter(new Locator.FilterOptions().setHasText(name)).getAttribute("value");
    }

    /** Adds the revenue category named name through New category; its panel shows it. */
    private static void newRevenueCategory(final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("categories.categorySide.revenue.input").check();
        element("category.save").click();
        assertThat(element("category.title")).hasText(name);
    }

    @Test(description = "New category, Add item and Rename work as the app's dialogs", testName = "a7e2c9d4-1b3f-4e6a-9c8d-2f5b7e0a1c36", priority = 1)
    public void newCategoryAddItemAndRenameWorkAsTheAppsDialogs() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        addItem(page, "Paint");
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideExpenses"));
        assertThat(itemRow(page, "Paint")).isVisible();
        panelAction("item", "categories.item.rename").click();
        element("item.name").fill("Painting");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Painting");
        assertThat(itemRow(page, "Painting")).isVisible();
    }

    @Test(description = "An item moved with Alt+Down, or dragged, keeps its new place", testName = "d4b8f1e3-6c2a-4b7d-8e9f-3a1c5d7b2e60", priority = 2)
    public void anItemMovedWithAltDownOrDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        addItem(page, "Paint");
        page.locator("tr[id^='categories.tile.']").filter(new Locator.FilterOptions().setHasText("Finishing")).click();
        addItem(page, "Tiles");
        itemRow(page, "Paint").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(page.locator("tr[id^='categories.item.']").filter(new Locator.FilterOptions().setHasText("Tiles")).locator("xpath=following-sibling::tr[1]"))
                .containsText("Paint");
        page.waitForResponse(listed -> listed.url().contains("/tab/categories"), () -> Web.openItem("categories"));
        assertThat(itemRow(page, "Tiles").locator("xpath=following-sibling::tr[1]")).containsText("Paint");
        Web.idle();
        itemRow(page, "Paint").dragTo(itemRow(page, "Tiles"), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(itemRow(page, "Paint").locator("xpath=following-sibling::tr[1]")).containsText("Tiles");
        page.waitForResponse(listed -> listed.url().contains("/tab/categories"), () -> Web.openItem("categories"));
        assertThat(itemRow(page, "Paint").locator("xpath=following-sibling::tr[1]")).containsText("Tiles");
    }

    @Test(description = "Add table, Edit, a table moved with Alt+Up, and Delete asked first, on an item's Tables", testName = "3c7a9e15-8b2d-4f6c-a1e9-5d0b7f2c4e83", priority = 3)
    public void addTableEditATableMovedWithAltUpAndDeleteAskedFirstOnAnItemsTables() {
        final @NotNull Page page = onCategories();
        itemRow(page, "Excavation").click();
        panelAction("item", "categories.tables").click();
        assertThat(element("tables.title")).containsText("Excavation");
        element("tables.add").click();
        element("table.0.name").fill("Ground floor");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Ground floor");
        panelAction("table", "tables.edit").click();
        element("table.0.name").fill("Basement");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Basement");
        final @NotNull Locator rows = page.locator("tr[id^='tables.row.']");
        final @NotNull Locator basement = rows.filter(new Locator.FilterOptions().setHasText("Basement"));
        basement.focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(rows.first()).containsText("Basement");
        page.locator("[id='web.tab.itemTables.title']").click();
        assertThat(element("table.title")).isHidden();
        assertThat(rows.first()).containsText("Basement");
        basement.click();
        panelAction("table", "tables.delete").click();
        assertThat(element("table.deleteQuestion.0")).hasText(Words.of("ar", "swipe.question"));
        element("table.deleteConfirm").click();
        assertThat(basement).isHidden();
    }

    @Test(description = "Every name in the structure is required and holds the API's longest name", testName = "fe06e797-a4d6-414f-b92a-04c76e950107", priority = 4)
    public void everyNameInTheStructureIsRequiredAndHoldsTheApisLongestName() {
        final @NotNull Page page = onCategories();
        element("categories.add").click();
        assertThat(element("category.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("category.name"), "an empty category");
        element("category.name").fill("Finishing");
        element("category.save").click();
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("item.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("item.name"), "an empty item");
    }

    @Test(description = "An item stands alone under its side until it is moved to a main category, and out again", testName = "87c9eb08-65c4-4218-954c-3041c6a23d3a", priority = 5)
    public void anItemStandsAloneUnderItsSideUntilItIsMovedToAMainCategoryAndOutAgain() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        element("categories.addItem").click();
        element("item.name").fill("Safety");
        element("categories.side.expenses.input").check();
        element("item.save").click();
        assertThat(element("item.title")).hasText("Safety");
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        assertThat(page.locator("[id='categories.table.expenses']")).containsText("Safety");
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption(optionOf("categories.itemCategory", "Finishing"));
        element("item.save").click();
        assertThat(element("item.category")).hasText("Finishing");
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
    }

    @Test(description = "A revenue item stands among the revenue and an item in a category takes its side", testName = "32c0b452-d948-4ec3-96bb-46ed82ac05d6", priority = 6)
    public void aRevenueItemStandsAmongTheRevenueAndAnItemInACategoryTakesItsSide() {
        final @NotNull Page page = onCategories();
        newRevenueCategory("Sales");
        assertThat(element("category.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("categories.side.expenses")).hasCount(0);
        assertThat(element("item.table.0.contract")).hasCount(0);
        element("item.name").fill("Villa sales");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Villa sales");
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        assertThat(page.locator("[id='categories.table.revenue']")).containsText("Villa sales");
        assertThat(page.locator("[id='categories.table.expenses']")).not().containsText("Villa sales");
    }

    @Test(description = "A main category is deleted, asked first, only while it is empty", testName = "b012d0cc-a010-44c0-a3a8-3c9eae37bedc", priority = 7)
    public void aMainCategoryIsDeletedAskedFirstOnlyWhileItIsEmpty() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        final @NotNull Locator row = page.locator("tr[id^='categories.tile.']").filter(new Locator.FilterOptions().setHasText("Finishing"));
        addItem(page, "Paint");
        row.click();
        assertThat(element("category.title")).hasText("Finishing");
        element("category.actions").click();
        page.locator("[id^='categories.delete.']").click();
        element("category.deleteConfirm").click();
        assertThat(element("category.refusal")).hasText(Words.of("ar", "categories.categoryHasItems"));
        itemRow(page, "Paint").click();
        panelAction("item", "categories.item.category").click();
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        assertThat(element("item.category")).hasText(Words.of("ar", "categories.standsAlone"));
        row.click();
        assertThat(element("category.title")).hasText("Finishing");
        element("category.actions").click();
        page.locator("[id^='categories.delete.']").click();
        element("category.deleteConfirm").click();
        assertThat(row).hasCount(0);
    }

    @Test(description = "A table is given columns of its own, a copy of its set", testName = "56d98c72-98f1-4f1f-946b-4f9e3dc31be1", priority = 8)
    public void aTableIsGivenColumnsOfItsOwnACopyOfItsSet() {
        final @NotNull Page page = onTable("Excavation");
        assertThat(element("table.columns.name")).hasText("Purchases");
        element("table.columns.own").click();
        assertThat(element("table.columns.name")).hasText("Excavation");
        element("table.columns.open").click();
        assertThat(element("columns.title")).containsText("Excavation");
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(8);
    }

    @Test(description = "A table points at another set of the project's", testName = "ef5be514-b84f-4969-9394-453ce5d104ee", priority = 9)
    public void aTablePointsAtAnotherSetOfTheProjects() {
        onTable("Excavation");
        panelAction("table", "tables.edit").click();
        element("table.0.set").selectOption(optionOf("table.0.set", "Payments"));
        element("table.save").click();
        assertThat(element("table.columns.name")).hasText("Payments");
    }

    @Test(description = "Add item asks its tables, each with its name and its columns", testName = "9a3f5506-c939-41ba-8b89-0f5c6a7ec34c", priority = 10)
    public void addItemAsksItsTablesEachWithItsNameAndItsColumns() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.name").fill("Materials");
        element("item.table.0.set").selectOption(optionOf("item.table.0.set", "Purchases"));
        element("item.table.add").click();
        assertThat(element("item.table.1.name")).isVisible();
        element("item.table.1.name").fill("Wages");
        element("item.table.1.set").selectOption(optionOf("item.table.1.set", "Payments"));
        element("item.table.add").click();
        element("item.table.2.remove").click();
        assertThat(element("item.table.2.name")).hasCount(0);
        assertThat(element("item.table.0.name")).hasValue("Materials");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Plumbing");
        panelAction("item", "categories.tables").click();
        final @NotNull Locator rows = page.locator("tr[id^='tables.row.']");
        assertThat(rows).hasCount(2);
        assertThat(rows.first()).containsText("Materials");
        assertThat(rows.first()).containsText("Purchases");
        assertThat(rows.last()).containsText("Wages");
        assertThat(rows.last()).containsText("Payments");
    }

    @Test(description = "A table ticked a contract asks its contractor and its value", testName = "47d470b2-23bd-4927-a05a-287963ae6a5b", priority = 11)
    public void aTableTickedAContractAsksItsContractorAndItsValue() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Ledger.addSupplier(kept, "Contractor");
        final @NotNull Page page = onCategories(kept);
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        assertThat(element("item.table.0.contractor")).hasCount(0);
        element("item.table.0.contract.input").check();
        assertThat(element("item.table.0.name")).hasCount(0);
        element("item.table.0.contractor").selectOption(optionOf("item.table.0.contractor", "Contractor"));
        element("item.table.0.value").fill("5,000");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Plumbing");
        element("web.item.contracts").click();
        final @NotNull Locator row = page.locator("[id^='contracts.row.']").filter(new Locator.FilterOptions().setHasText("Contractor"));
        assertThat(row.locator("[id^='contracts.valueOf.']")).hasText("5,000.00");
        assertThat(row).containsText("Plumbing");
    }

    @Test(description = "A contract with no contractor or no value is refused with its words", testName = "302a32d1-cc79-4939-8e0d-0dfcc7aef3f1", priority = 12)
    public void aContractWithNoContractorOrNoValueIsRefusedWithItsWords() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.contract.input").check();
        element("item.table.0.value").fill("0");
        element("item.save").click();
        assertThat(element("item.refusal")).isVisible();
        assertThat(element("item.name")).hasValue("Plumbing");
        assertThat(itemRow(page, "Plumbing")).hasCount(0);
    }

    @Test(description = "An item's side changes while nothing is entered in it", testName = "71a73b21-c8db-4da5-a7c1-419a9880f074", priority = 13)
    public void anItemsSideChangesWhileNothingIsEnteredInIt() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Rent");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Rent");
        panelAction("item", "categories.item.side").click();
        element("categories.side.revenue.input").check();
        element("item.save").click();
        assertThat(element("item.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        assertThat(page.locator("[id='categories.table.revenue']")).containsText("Rent");
    }

    @Test(description = "A table is refused while the project has no column set", testName = "947ac260-6d7b-471a-8a80-26d3b2166e8e", priority = 14)
    public void aTableIsRefusedWhileTheProjectHasNoColumnSet() {
        final @NotNull Page page = onCategories(Ledger.empty());
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        assertThat(element("item.table.0.set")).hasCount(0);
        element("item.save").click();
        assertThat(element("item.refusal")).hasText(Words.of("ar", "categories.setNeeded"));
        assertThat(itemRow(page, "Plumbing")).hasCount(0);
    }

    @Test(description = "A tables columns are added where they are asked, and what was typed stays", testName = "f2d0362d-c226-5704-8a37-9f06b0e88b0f", priority = 15)
    public void aTablesColumnsAreAddedWhereTheyAreAskedAndWhatWasTypedStays() {
        final @NotNull Page page = onCategories(Ledger.empty());
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        assertThat(element("item.table.0.set.new")).containsText(Words.of("ar", "columns.addHere"));
        element("item.table.0.set.new").click();
        assertThat(element("item.table.0.set.newName")).hasValue("Plumbing");
        element("item.table.0.set.newName").fill("Plumbing columns");
        element("item.table.0.set.newSave").click();
        assertThat(element("columns.title")).containsText("Plumbing columns");
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(4);
        assertThat(element("item.name")).hasValue("Plumbing");
        assertThat(element("item.table.0.set").locator("option[selected]")).hasText("Plumbing columns");
        element("item.save").click();
        assertThat(itemRow(page, "Plumbing")).isVisible();
    }

    @Test(description = "A new sets name is taken once where a tables columns are asked", testName = "555cd766-7d5a-5165-ae74-4b7d6aa79414", priority = 16)
    public void aNewSetsNameIsTakenOnceWhereATablesColumnsAreAsked() {
        onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        assertThat(element("item.table.0.set.new")).containsText(Words.of("ar", "columns.newSet"));
        element("item.table.0.set.new").click();
        assertThat(element("item.table.0.set.newName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        element("item.table.0.set.newName").fill("Purchases");
        element("item.table.0.set.newSave").click();
        assertThat(element("item.table.0.set.refusal")).hasText(Words.of("ar", "columnSets.setNameTaken"));
        element("item.table.0.set.newCancel").click();
        assertThat(element("item.table.0.set.newName")).hasCount(0);
        assertThat(element("item.name")).hasValue("Plumbing");
    }

    @Test(description = "A table without a name shows the name of its item, whatever the item is called", testName = "cc3817e7-24f7-4238-9a2d-11f823f2ca78", priority = 17)
    public void aTableWithoutANameShowsTheNameOfItsItemWhateverTheItemIsCalled() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.name").fill("   ");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Plumbing");
        panelAction("item", "categories.item.rename").click();
        element("item.name").fill("Pipes");
        element("item.save").click();
        assertThat(element("item.title")).hasText("Pipes");
        panelAction("item", "categories.tables").click();
        assertThat(tableNames(page)).hasText(new String[]{"Pipes"});
    }

    @Test(description = "Two tables of one name are refused on Add item, and what was typed stays", testName = "13f6643b-208b-4cc2-b98d-81fc16229a59", priority = 18)
    public void twoTablesOfOneNameAreRefusedOnAddItemAndWhatWasTypedStays() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.name").fill("Materials");
        element("item.table.add").click();
        element("item.table.1.name").fill("Materials");
        element("item.save").click();
        assertThat(element("item.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        assertThat(element("item.name")).hasValue("Plumbing");
        assertThat(element("item.table.1.name")).hasValue("Materials");
        assertThat(itemRow(page, "Plumbing")).hasCount(0);
    }

    @Test(description = "A second table without a name, or named as the item, is refused", testName = "4bf2b192-5ba1-4e90-adf9-f05118ced5f9", priority = 19)
    public void aSecondTableWithoutANameOrNamedAsTheItemIsRefused() {
        final @NotNull Page page = onTables("Excavation");
        for (final @NotNull String taken : List.of("", "Excavation", "  Excavation  ")) {
            element("tables.add").click();
            element("table.0.name").fill(taken);
            element("table.save").click();
            assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        }
        assertThat(tableNames(page)).hasCount(1);
    }

    @Test(description = "A table renamed to the name of another keeps its own", testName = "b28d4a02-6e60-4685-bba2-d52548dc9bd8", priority = 20)
    public void aTableRenamedToTheNameOfAnotherKeepsItsOwn() {
        final @NotNull Page page = onTables("Excavation");
        newTable("Ground floor");
        panelAction("table", "tables.edit").click();
        element("table.0.name").fill("Excavation");
        element("table.save").click();
        assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Ground floor"});
    }

    @Test(description = "A table name with signs is shown as it was typed", testName = "c5326ed5-76b0-4666-9fa1-ca6c202dab1f", priority = 21)
    public void aTableNameWithSignsIsShownAsItWasTyped() {
        final @NotNull Page page = onTables("Excavation");
        newTable("<b>Bold</b> & \"quoted\"");
        assertThat(element("tables.table").locator("b")).hasCount(0);
        assertThat(tableNames(page).last()).hasText("<b>Bold</b> & \"quoted\"");
    }

    @Test(description = "A table holding entries is not deleted and does not become a contract", testName = "bd3b1137-c470-4de8-bfef-be413f1b36c7", priority = 22)
    public void aTableHoldingEntriesIsNotDeletedAndDoesNotBecomeAContract() {
        final @NotNull Page page = onTables(Ledger.withEntries(List.of(100), List.of()), "Excavation");
        refusesToGo(page);
        panelAction("table", "tables.edit").click();
        element("table.0.contract.input").check();
        element("table.0.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.tableHasEntries"));
        assertThat(tableNames(page)).hasText(new String[]{"Excavation"});
    }

    @Test(description = "A table with an entry waiting for approval is not deleted", testName = "50ae5c7e-21a5-4171-812b-651ba2050f33", priority = 23)
    public void aTableWithAnEntryWaitingForApprovalIsNotDeleted() {
        refusesToGo(onTables(Ledger.withEntries(List.of(), List.of(100)), "Excavation"));
    }

    @Test(description = "A table whose entry was removed after its approval is not deleted, and the message says why", testName = "a417c914-6d9f-4d2a-a370-7f8743ab58dd", priority = 24)
    public void aTableWhoseEntryWasRemovedAfterItsApprovalIsNotDeletedAndTheMessageSaysWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.removeApproved(kept, kept.entryIds().getFirst());
        final @NotNull Page page = onTables(kept, "Excavation");
        assertThat(page.locator("[id^='tables.details.']").first()).containsText(Words.of("ar", "reports.entriesCount").replace("{0}", "0"));
        refusesToGo(page);
        assertThat(element("table.refusal")).containsText("حُذفت بعد اعتمادها");
    }

    @Test(description = "An item holding entries, or one removed after its approval, does not change its side", testName = "9e43edab-e6a1-46f7-ba80-ee270d1f6b6c", priority = 25)
    public void anItemHoldingEntriesOrOneRemovedAfterItsApprovalDoesNotChangeItsSide() {
        for (final boolean isRemoved : List.of(false, true)) {
            final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
            if (isRemoved) {
                Ledger.removeApproved(kept, kept.entryIds().getFirst());
            }
            asksForRevenue(onCategories(kept));
            assertThat(element("item.refusal")).hasText(Words.of("ar", "categories.itemHasEntries"));
            assertThat(element("item.refusal")).containsText("حُذفت بعد اعتمادها");
        }
    }

    @Test(description = "An item holding a contract does not change its side", testName = "dcba2887-baf3-4e19-aa0f-67a79f568811", priority = 26)
    public void anItemHoldingAContractDoesNotChangeItsSide() {
        asksForRevenue(onCategories(Ledger.withContract(1000)));
        assertThat(element("item.refusal")).hasText(Words.of("ar", "categories.itemHasContract"));
    }

    @Test(description = "Choosing revenue takes the contract away, and a revenue table is never one", testName = "c8d37a58-1cc6-4bda-893f-a02de2b1a48b", priority = 27)
    public void choosingRevenueTakesTheContractAwayAndARevenueTableIsNeverOne() {
        onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Rent");
        element("item.table.0.contract.input").check();
        assertThat(element("item.table.0.contractor")).isVisible();
        element("categories.side.revenue.input").check();
        assertThat(element("item.table.0.contract")).hasCount(0);
        assertThat(element("item.table.0.contractor")).hasCount(0);
        assertThat(element("item.table.0.name")).isVisible();
        assertThat(element("item.name")).hasValue("Rent");
        element("categories.side.expenses.input").check();
        assertThat(element("item.table.0.contract.input")).not().isChecked();
    }

    @Test(description = "Add table makes a contract, which says what remains of it", testName = "6771504a-6efe-4062-b6b0-94bddfa1a4f7", priority = 28)
    public void addTableMakesAContractWhichSaysWhatRemainsOfIt() {
        final @NotNull Page page = onTables(withSuppliers("Contractor"), "Excavation");
        newContract("5,000");
        assertThat(element("table.title")).hasText("Contractor");
        assertThat(element("table.holds")).containsText(Words.of("ar", "tables.isContract"));
        assertThat(element("table.holds")).containsText("5,000.00");
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Contractor"});
    }

    @Test(description = "A contract of open value asks no value and says what it is", testName = "2d84e1be-26bd-4dc7-982c-ddd5494e2f84", priority = 29)
    public void aContractOfOpenValueAsksNoValueAndSaysWhatItIs() {
        onTables(withSuppliers("Contractor"), "Excavation");
        element("tables.add").click();
        element("table.0.contract.input").check();
        element("table.0.contractor").selectOption(optionOf("table.0.contractor", "Contractor"));
        element("table.0.openValue.input").check();
        element("table.save").click();
        assertThat(element("table.title")).hasText("Contractor");
        assertThat(element("table.holds")).containsText(Words.of("ar", "contracts.openValue"));
        assertThat(element("table.holds")).not().containsText(Words.of("ar", "contracts.remaining"));
    }

    @Test(description = "A contract takes a value above zero with two decimals at most", testName = "6662c124-4235-4d53-b0d3-8e13b49ebe8e", priority = 30)
    public void aContractTakesAValueAboveZeroWithTwoDecimalsAtMost() {
        final @NotNull Page page = onTables(withSuppliers("Contractor"), "Excavation");
        element("tables.add").click();
        element("table.0.contract.input").check();
        element("table.0.contractor").selectOption(optionOf("table.0.contractor", "Contractor"));
        for (final @NotNull String wrong : List.of("abc", "-5", "1.234")) {
            element("table.0.value").fill(wrong);
            assertTrue(Web.refuses("table.0.value"), wrong);
        }
        for (final @NotNull String wrong : List.of("0", "")) {
            element("table.0.value").fill(wrong);
            element("table.save").click();
            assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.invalidValue"));
            Web.idle();
        }
        assertThat(tableNames(page)).hasCount(1);
    }

    @Test(description = "A contract with no contractor is refused with its words", testName = "686d5ff5-8b83-4e57-92c3-d6c43ea0db2d", priority = 31)
    public void aContractWithNoContractorIsRefusedWithItsWords() {
        final @NotNull Page page = onTables(withSuppliers("Contractor"), "Excavation");
        element("tables.add").click();
        element("table.0.contract.input").check();
        element("table.0.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.refusal")).hasText(Words.of("ar", "categories.unknownSupplier"));
        assertThat(element("table.0.value")).hasValue("1000");
        assertThat(tableNames(page)).hasCount(1);
    }

    @Test(description = "An empty table becomes a contract, and a table again", testName = "c9b2baf9-e446-43b0-9e24-95c36e5876d1", priority = 32)
    public void anEmptyTableBecomesAContractAndATableAgain() {
        final @NotNull Page page = onTables(withSuppliers("Contractor"), "Excavation");
        newTable("Ground floor");
        panelAction("table", "tables.edit").click();
        element("table.0.contract.input").check();
        element("table.0.contractor").selectOption(optionOf("table.0.contractor", "Contractor"));
        element("table.0.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Contractor");
        panelAction("table", "tables.edit").click();
        element("table.0.contract.input").uncheck();
        element("table.0.name").fill("Ground floor");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Ground floor");
        assertThat(tableNames(page)).hasText(new String[]{"Excavation", "Ground floor"});
        element("web.item.contracts").click();
        assertThat(element("contracts.title")).isVisible();
        assertThat(page.locator("[id^='contracts.row.']")).hasCount(0);
    }

    @Test(description = "Cancel keeps a table whose deletion was asked", testName = "b9e3bf87-c2f8-4021-b598-6d30bc27eb3e", priority = 33)
    public void cancelKeepsATableWhoseDeletionWasAsked() {
        final @NotNull Page page = onTables("Excavation");
        newTable("Ground floor");
        panelAction("table", "tables.delete").click();
        element("table.deleteCancel").click();
        assertThat(element("table.deleteConfirm")).hasCount(0);
        assertThat(tableNames(page)).hasCount(2);
    }

    @Test(description = "The search finds a table by its name, and says when none matches", testName = "0f5de7ab-4680-46bf-8211-8d423e9ce7e2", priority = 34)
    public void theSearchFindsATableByItsNameAndSaysWhenNoneMatches() {
        final @NotNull Page page = onTables("Excavation");
        newTable("Ground floor");
        Web.openSearch("tables");
        element("tables.search").fill("Ground");
        assertThat(tableNames(page)).hasText(new String[]{"Ground floor"});
        element("tables.search").fill("No such table");
        assertThat(element("tables.empty")).hasText(Words.of("ar", "categories.noTableMatch"));
        element("tables.search").fill("");
        assertThat(tableNames(page)).hasCount(2);
    }

    @Test(description = "A table dragged keeps its new place", testName = "cf6e04f3-6d46-4ba6-aa69-fdc3f4c2985e", priority = 35)
    public void aTableDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onTables("Excavation");
        newTable("Ground floor");
        final @NotNull Locator rows = page.locator("tr[id^='tables.row.']");
        rows.last().dragTo(rows.first(), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(tableNames(page)).hasText(new String[]{"Ground floor", "Excavation"});
        Web.idle();
        page.reload();
        assertThat(tableNames(page)).hasText(new String[]{"Ground floor", "Excavation"});
    }

    @Test(description = "The search of the contractors narrows them", testName = "9e052c71-478d-452d-9aa3-a9d8ff437267", priority = 36)
    public void theSearchOfTheContractorsNarrowsThem() {
        onTables(withSuppliers("Contractor", "Builder"), "Excavation");
        element("tables.add").click();
        element("table.0.contract.input").check();
        assertThat(element("table.0.contractor")).containsText("Contractor");
        element("table.0.contractorSearch").fill("Build");
        assertThat(element("table.0.contractor").locator("option")).hasCount(2);
        assertThat(element("table.0.contractor")).containsText("Builder");
        assertThat(element("table.0.contractor")).not().containsText("Contractor");
    }

    @Test(description = "Whoever may not keep the settings adds no contract and changes none", testName = "f5b9da27-b9ad-413a-92d6-d594697c36b7", priority = 37)
    public void whoeverMayNotKeepTheSettingsAddsNoContractAndChangesNone() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(1000);
        final @NotNull Page page = Web.page();
        Web.signIn(People.in(kept, "manageStructure"));
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("categories");
        itemRow(page, "Excavation").click();
        panelAction("item", "categories.tables").click();
        element("tables.add").click();
        assertThat(element("table.0.contract.input")).isDisabled();
        assertThat(element("table.0.name")).isVisible();
        page.locator("tr[id^='tables.row.']").filter(new Locator.FilterOptions().setHasText("Contractor")).click();
        assertThat(element("table.title")).hasText("Contractor");
        assertThat(panelAction("table", "tables.edit")).isDisabled();
        assertThat(element("tables.delete")).isDisabled();
    }

    @Test(description = "A new table is offered the columns of the newest table of its side", testName = "93541dc5-40d4-42ea-a388-b32f58b5c273", priority = 38)
    public void aNewTableIsOfferedTheColumnsOfTheNewestTableOfItsSide() {
        onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        assertThat(element("item.table.0.set").locator("option[selected]")).hasText("Purchases");
        element("item.table.0.set").selectOption(optionOf("item.table.0.set", "Payments"));
        element("item.save").click();
        assertThat(element("item.title")).hasText("Plumbing");
        element("categories.addItem").click();
        assertThat(element("item.table.0.set").locator("option[selected]")).hasText("Payments");
    }

    @Test(description = "A new set made from Add table is offered the name of the table, else of its item", testName = "1c09109a-2ca3-4518-958a-1d8a9c839fb4", priority = 39)
    public void aNewSetMadeFromAddTableIsOfferedTheNameOfTheTableElseOfItsItem() {
        onTables("Excavation");
        element("tables.add").click();
        element("table.0.name").fill("Ground floor");
        element("table.0.set.new").click();
        assertThat(element("table.0.set.newName")).hasValue("Ground floor");
        element("table.0.set.newCancel").click();
        element("table.0.name").fill("");
        element("table.0.set.new").click();
        assertThat(element("table.0.set.newName")).hasValue("Excavation");
    }

    @Test(description = "A new set needs a name, and Enter keeps it", testName = "e548000e-29e7-43ce-867b-30c8fd0435cc", priority = 40)
    public void aNewSetNeedsANameAndEnterKeepsIt() {
        final @NotNull Page page = onTables("Excavation");
        element("tables.add").click();
        element("table.0.name").fill("Ground floor");
        element("table.0.set.new").click();
        element("table.0.set.newName").fill("   ");
        element("table.0.set.newSave").click();
        assertThat(element("table.0.set.refusal")).hasText(Words.of("ar", "columnSets.invalidName"));
        element("table.0.set.newName").fill("Visits");
        element("table.0.set.newName").press("Enter");
        assertThat(element("columns.title")).containsText("Visits");
        assertThat(element("table.0.set").locator("option[selected]")).hasText("Visits");
        assertThat(element("table.0.name")).hasValue("Ground floor");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Ground floor");
        assertThat(element("table.columns.name")).hasText("Visits");
        assertThat(tableNames(page)).hasCount(2);
    }

    @Test(description = "The columns of a new set are added beside the form, which stays as typed", testName = "3df1211c-748c-46fd-9a58-3d3873fe2934", priority = 41)
    public void theColumnsOfANewSetAreAddedBesideTheFormWhichStaysAsTyped() {
        final @NotNull Page page = onCategories(Ledger.empty());
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.set.new").click();
        element("item.table.0.set.newSave").click();
        assertThat(element("columns.title")).containsText("Plumbing");
        element("columns.add.description").click();
        assertThat(element("columns.add.description")).isDisabled();
        element("columns.add.text").click();
        element("columns.newName").fill("Truck");
        element("columns.addSave").click();
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(6);
        assertThat(element("item.name")).hasValue("Plumbing");
        element("item.save").click();
        assertThat(itemRow(page, "Plumbing")).isVisible();
        Web.openItem("columnSets");
        assertThat(page.locator("[id^='columnSets.details.']")).hasText(Words.of("ar", "columnSets.counts").replace("{0}", "6").replace("{1}", "1"));
    }

    @Test(description = "Columns of its own given twice are numbered, and reach no other table", testName = "b56ecb32-8e42-4dd8-b4f0-f3b5f06ccfa8", priority = 42)
    public void columnsOfItsOwnGivenTwiceAreNumberedAndReachNoOtherTable() {
        final @NotNull Page page = onTable("Excavation");
        element("table.columns.own").click();
        assertThat(element("table.columns.name")).hasText("Excavation");
        element("table.columns.own").click();
        assertThat(element("table.columns.name")).hasText("Excavation 2");
        element("table.columns.open").click();
        assertThat(element("columns.title")).containsText("Excavation 2");
        element("columns.add.text").click();
        element("columns.newName").fill("Truck");
        element("columns.addSave").click();
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(9);
        Web.openItem("columnSets");
        for (final @NotNull String other : List.of("Purchases", "Payments")) {
            assertThat(page.locator("tr[id^='columnSets.row.']").filter(new Locator.FilterOptions().setHasText(other)))
                    .containsText(Words.of("ar", "columnSets.counts").replace("{0}", "8").split(" · ")[0]);
        }
    }

    @Test(description = "An item is added with no table, and one is added to it after", testName = "1fb6929f-b27c-439b-9569-9ecfcc25187f", priority = 43)
    public void anItemIsAddedWithNoTableAndOneIsAddedToItAfter() {
        final @NotNull Page page = onCategories();
        element("categories.addItem").click();
        element("item.name").fill("Plumbing");
        element("item.table.0.remove").click();
        assertThat(element("item.table.0.name")).hasCount(0);
        element("item.save").click();
        assertThat(element("item.title")).hasText("Plumbing");
        panelAction("item", "categories.tables").click();
        assertThat(element("tables.empty")).isVisible();
        element("tables.add").click();
        element("table.save").click();
        assertThat(element("table.title")).hasText("Plumbing");
        assertThat(tableNames(page)).hasText(new String[]{"Plumbing"});
    }

    @Test(description = "A finished project keeps its tables as they are", testName = "b77c4d7a-cb19-4ec7-8f87-ed63c5841484", priority = 44)
    public void aFinishedProjectKeepsItsTablesAsTheyAre() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Ledger.close(kept);
        final @NotNull Page page = onCategories(kept);
        assertThat(element("categories.addItem")).isDisabled();
        assertThat(element("categories.add")).isDisabled();
        assertThat(element("categories.title")).isVisible();
        assertThat(page.locator("tr[id^='categories.item.'][draggable=true]")).hasCount(0);
    }
}
