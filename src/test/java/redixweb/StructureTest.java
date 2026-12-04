// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import redix.support.Limits;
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

import static io.restassured.RestAssured.given;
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
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Contractor")).post("/projects/" + kept.projectId() + "/suppliers").then().statusCode(201);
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
}
