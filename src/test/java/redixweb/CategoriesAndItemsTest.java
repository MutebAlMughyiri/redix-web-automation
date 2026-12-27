// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SelectOption;
import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.Limits;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;
import static redix.support.TablePopup.inTable;
import static redix.support.TablePopup.required;

/**
 * The web's Items, the one page of the structure (UC-012, redix-api #196 R1, R3, R4, R5; the owner, 7 Dec 2026: Main categories folded into it, no item
 * popup, each row's actions in its ⋮), every form in the one popup, on a new manager's project made through the API: its Works holds Excavation, whose
 * one table ticks the movement type, the supplier, the payment method and the attachment besides the four fixed columns.
 */
public class CategoriesAndItemsTest {
    /** The four columns every table ticks, as a new project names them (R7, redix-api #211 D7). */
    private static final @NotNull List<String> FIXED = List.of("التاريخ", "الوصف", "الحساب", "المبلغ");

    /** Items of a new manager's project. */
    private static @NotNull Page onItems() {
        return Web.on(Ledger.withNoEntries(), "items");
    }

    /** The popup is closed: a form was kept, or left. */
    private static void popupClosed() {
        assertThat(element("web.popup")).isHidden();
    }

    /** name, exactly, as a pattern. */
    private static @NotNull Pattern exactly(final @NotNull String name) {
        return Pattern.compile("^" + Web.literal(name) + "$");
    }

    /** The row of Items whose item is named name, exactly. */
    private static @NotNull Locator itemRow(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHas(page.locator("[id^='items.name.']",
                new Page.LocatorOptions().setHasText(exactly(name)))));
    }

    /** The line of Items holding the main category named name, exactly: its head and its items. */
    private static @NotNull Locator category(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tbody[id^='items.group.']").filter(new Locator.FilterOptions().setHas(page.locator("[id^='items.groupName.']",
                new Page.LocatorOptions().setHasText(exactly(name)))));
    }

    /** The line of Items holding the item named name, standing alone. */
    private static @NotNull Locator aloneLine(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tbody[id^='items.line.']").filter(new Locator.FilterOptions().setHas(itemRow(page, name)));
    }

    /** The lines of the expenses, in order: each main category's and each item's standing alone. */
    private static @NotNull Locator expenseLines(final @NotNull Page page) {
        return page.locator("[id='items.table.expenses'] > tbody");
    }

    /** The names of the items of the main category named name, in order. */
    private static @NotNull Locator itemsOf(final @NotNull Page page, final @NotNull String name) {
        return category(page, name).locator("[id^='items.name.']");
    }

    /** Chooses, from the ⋮ of line, a main category's or an item's, the action whose id starts with action. */
    private static void act(final @NotNull Locator line, final @NotNull String action) {
        Web.idle();
        line.locator("[id$='.actions']").first().click();
        line.locator("[id^='" + action + ".']").click();
    }

    /** Chooses action from the ⋮ of the main category named name. */
    private static void categoryAct(final @NotNull Page page, final @NotNull String name, final @NotNull String action) {
        act(category(page, name), "categories." + action);
    }

    /** Chooses action from the ⋮ of the item named name. */
    private static void itemAct(final @NotNull Page page, final @NotNull String name, final @NotNull String action) {
        act(itemRow(page, name), "items." + action);
    }

    /** Adds the expense category named name through New main category, beside New item; Items shows it. */
    private static void newCategory(final @NotNull Page page, final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("category.save").click();
        popupClosed();
        assertThat(category(page, name)).isVisible();
    }

    /** Adds the revenue category named name through New main category; Items shows it with the revenue. */
    private static void newRevenueCategory(final @NotNull String name) {
        element("categories.add").click();
        element("category.name").fill(name);
        element("categories.categorySide.revenue.input").check();
        element("category.save").click();
        popupClosed();
        assertThat(element("items.table.revenue").locator("[id^='items.groupName.']")).containsText(new String[]{name});
    }

    /** Adds the item named name in the main category named category, from its ⋮; Items shows it there. */
    private static void addItem(final @NotNull Page page, final @NotNull String category, final @NotNull String name) {
        categoryAct(page, category, "addItem");
        element("item.name").fill(name);
        element("item.save").click();
        popupClosed();
        assertThat(category(page, category)).containsText(name);
    }

    /** Adds the expense item named name through New item, standing alone; Items shows it. */
    private static void newItem(final @NotNull Page page, final @NotNull String name) {
        element("items.add").click();
        element("item.name").fill(name);
        element("item.save").click();
        popupClosed();
        assertThat(itemRow(page, name)).isVisible();
    }

    /** Adds the revenue item named name through New item, standing alone; Items shows it with the revenue. */
    private static void newRevenueItem(final @NotNull String name) {
        element("items.add").click();
        element("item.name").fill(name);
        element("categories.side.revenue.input").check();
        assertThat(element("categories.side.revenue.input")).isChecked();
        element("item.save").click();
        popupClosed();
        assertThat(element("items.table.revenue")).containsText(name);
    }

    /** The tables of the item named item, its chips on its row, in order. */
    private static @NotNull Locator chips(final @NotNull Page page, final @NotNull String item) {
        return itemRow(page, item).locator("[id^='items.chip.']");
    }

    /** Opens the table named name of the item named item, from its chip. */
    private static void openTable(final @NotNull Page page, final @NotNull String item, final @NotNull String name) {
        chips(page, item).filter(new Locator.FilterOptions().setHasText(exactly(name))).click();
        assertThat(element("table.popupTitle")).hasText(Words.of("ar", "tables.edit"));
    }

    /** Opens New table from the ⋮ of the item named item. */
    private static void askNewTable(final @NotNull Page page, final @NotNull String item) {
        itemAct(page, item, "newTable");
        assertThat(element("table.popupTitle")).hasText(Words.of("ar", "tables.new"));
    }

    /** Adds the table named name to the item named item through New table; the popup closes. */
    private static void newTable(final @NotNull Page page, final @NotNull String item, final @NotNull String name) {
        askNewTable(page, item);
        element("table.name").fill(name);
        element("table.save").click();
        popupClosed();
    }

    /** Asks New table for Excavation to be a contract named name. */
    private static void askContract(final @NotNull Page page, final @NotNull String name) {
        askNewTable(page, "Excavation");
        element("table.name").fill(name);
        element("table.contract.input").check();
    }

    /** Deletes, asked first, the only table of Excavation, refused because it holds entries; Cancel closes the popup, and the table stays. */
    private static void refusesToGo(final @NotNull Page page) {
        chips(page, "Excavation").first().click();
        element("table.delete").click();
        element("table.deletion.save").click();
        assertThat(element("table.deleteForm.refusal")).hasText(Words.of("ar", "categories.tableHasEntries"));
        element("table.deletion.cancel").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasCount(1);
    }

    /** Asks for Excavation to be of the revenue, taken out of its main category first. */
    private static void asksForRevenue(final @NotNull Page page) {
        itemAct(page, "Excavation", "category");
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        assertThat(aloneLine(page, "Excavation")).isVisible();
        itemAct(page, "Excavation", "side");
        element("categories.side.revenue.input").check();
        element("item.save").click();
    }

    /** What the popup of Excavation's table named name says under the item, opened from its chip. */
    private static @NotNull Locator lineOf(final @NotNull Page page, final @NotNull String name) {
        openTable(page, "Excavation", name);
        return element("table.line");
    }

    @Test(description = "New main category, beside New item on Items, closes its popup once kept, and New item in it and Rename show the item there",
            testName = "a7e2c9d4-1b3f-4e6a-9c8d-2f5b7e0a1c36", priority = 1, groups = "UC-012")
    public void newMainCategoryBesideNewItemClosesItsPopupOnceKeptAndNewItemInItAndRenameShowTheItemThere() {
        final @NotNull Page page = onItems();
        assertThat(element("web.item.categories")).hasCount(0);
        assertThat(element("items.actions").locator("[id='categories.add'] + [id='items.add']")).isVisible();
        newCategory(page, "Finishing");
        assertThat(category(page, "Finishing")).containsText(Words.of("ar", "categories.noItems"));
        addItem(page, "Finishing", "Paint");
        itemAct(page, "Paint", "rename");
        assertThat(element("item.name")).hasValue("Paint");
        element("item.name").fill("Painting");
        element("item.save").click();
        popupClosed();
        assertThat(itemsOf(page, "Finishing")).hasText(new String[]{"Painting"});
        assertThat(element("items.table.expenses")).containsText("Finishing");
    }

    @Test(description = "An item moved with Alt+Down, or dragged, keeps its new place", testName = "d4b8f1e3-6c2a-4b7d-8e9f-3a1c5d7b2e60", priority = 2, groups = "UC-012")
    public void anItemMovedWithAltDownOrDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onItems();
        addItem(page, "Works", "Tiles");
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Excavation", "Tiles"});
        itemRow(page, "Excavation").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Tiles", "Excavation"});
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Tiles", "Excavation"});
        Web.idle();
        itemRow(page, "Excavation").dragTo(itemRow(page, "Tiles").locator("[id^='items.name.']"), new Locator.DragToOptions().setTargetPosition(2, 2));
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Excavation", "Tiles"});
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Excavation", "Tiles"});
    }

    @Test(description = "A main category, or an item standing alone, moved with Alt+Down or dragged keeps its new place among its side's lines, the order of the periodic report",
            testName = "b549666a-f400-471b-8411-cfa05ef30272", priority = 46, groups = "UC-012")
    public void aMainCategoryOrAnItemStandingAloneMovedWithAltDownOrDraggedKeepsItsNewPlaceAmongItsSidesLines() {
        final @NotNull Page page = onItems();
        newItem(page, "Safety");
        assertThat(expenseLines(page)).hasCount(2);
        assertThat(expenseLines(page).first()).containsText("Works");
        assertThat(expenseLines(page).last()).containsText("Safety");
        category(page, "Works").locator("tr[id^='items.groupHead.']").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(expenseLines(page).first()).containsText("Safety");
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(expenseLines(page).first()).containsText("Safety");
        assertThat(expenseLines(page).last()).containsText("Works");
        Web.idle();
        category(page, "Works").locator("tr[id^='items.groupHead.']").dragTo(aloneLine(page, "Safety").locator("[id^='items.name.']"),
                new Locator.DragToOptions().setTargetPosition(2, 2));
        assertThat(expenseLines(page).first()).containsText("Works");
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(expenseLines(page).first()).containsText("Works");
        assertThat(expenseLines(page).last()).containsText("Safety");
    }

    @Test(description = "New table from an item's ⋮, and from a table's chip its Edit, a move with Alt+Up and Delete asked first", testName = "3c7a9e15-8b2d-4f6c-a1e9-5d0b7f2c4e83",
            priority = 3, groups = "UC-012")
    public void newTableFromAnItemsMenuAndFromATablesChipItsEditAMoveWithAltUpAndDeleteAskedFirst() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "Ground floor");
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Ground floor"});
        openTable(page, "Excavation", "Ground floor");
        assertThat(element("table.name")).hasValue("Ground floor");
        element("table.name").fill("Basement");
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Basement"});
        chips(page, "Excavation").last().focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Basement", "Excavation"});
        Web.idle();
        page.waitForResponse(listed -> listed.url().contains("/tab/items"), () -> Web.openItem("items"));
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Basement", "Excavation"});
        openTable(page, "Excavation", "Basement");
        element("table.delete").click();
        assertThat(element("table.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("table.deletion.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation"});
    }

    @Test(description = "Every name in the structure is required and holds the API's longest name", testName = "fe06e797-a4d6-414f-b92a-04c76e950107", priority = 4, groups = "UC-008")
    public void everyNameInTheStructureIsRequiredAndHoldsTheApisLongestName() {
        final @NotNull Page page = onItems();
        element("categories.add").click();
        assertThat(element("category.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("category.name"), "an empty category");
        element("category.name").fill("Finishing");
        element("category.save").click();
        popupClosed();
        categoryAct(page, "Finishing", "addItem");
        assertThat(element("item.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("item.name"), "an empty item");
        element("item.cancel").click();
        popupClosed();
        askNewTable(page, "Excavation");
        assertThat(element("table.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
    }

    @Test(description = "An item stands alone under its side, a line of its own on Items, until it is moved to a main category, and out again",
            testName = "87c9eb08-65c4-4218-954c-3041c6a23d3a", priority = 5, groups = "UC-012")
    public void anItemStandsAloneUnderItsSideALineOfItsOwnOnItemsUntilItIsMovedToAMainCategoryAndOutAgain() {
        final @NotNull Page page = onItems();
        newItem(page, "Safety");
        assertThat(aloneLine(page, "Safety")).containsText(Words.of("ar", "categories.standsAlone"));
        assertThat(element("items.table.expenses")).containsText("Safety");
        itemAct(page, "Safety", "category");
        element("categories.itemCategory").selectOption(new SelectOption().setLabel("Works"));
        element("item.save").click();
        popupClosed();
        assertThat(aloneLine(page, "Safety")).hasCount(0);
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Excavation", "Safety"});
        itemAct(page, "Safety", "category");
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        assertThat(aloneLine(page, "Safety")).isVisible();
        assertThat(itemsOf(page, "Works")).hasText(new String[]{"Excavation"});
    }

    @Test(description = "An item added in a revenue category takes its side", testName = "32c0b452-d948-4ec3-96bb-46ed82ac05d6", priority = 6, groups = "UC-012")
    public void anItemAddedInARevenueCategoryTakesItsSide() {
        final @NotNull Page page = onItems();
        newRevenueCategory("Sales");
        categoryAct(page, "Sales", "addItem");
        assertThat(element("categories.side.revenue.input")).isChecked();
        assertThat(element("categories.itemCategory").locator("option:checked")).hasText("Sales");
        element("item.name").fill("Villa sales");
        element("item.save").click();
        popupClosed();
        assertThat(itemsOf(page, "Sales")).hasText(new String[]{"Villa sales"});
        assertThat(element("items.table.revenue")).containsText("Villa sales");
        assertThat(element("items.table.expenses")).not().containsText("Villa sales");
    }

    @Test(description = "A main category is deleted, asked first, only while it is empty", testName = "b012d0cc-a010-44c0-a3a8-3c9eae37bedc", priority = 7, groups = "UC-012")
    public void aMainCategoryIsDeletedAskedFirstOnlyWhileItIsEmpty() {
        final @NotNull Page page = onItems();
        newCategory(page, "Finishing");
        addItem(page, "Finishing", "Paint");
        categoryAct(page, "Finishing", "delete");
        assertThat(element("category.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("category.deletion.save").click();
        assertThat(element("category.deleteForm.refusal")).hasText(Words.of("ar", "categories.categoryHasItems"));
        element("category.deletion.cancel").click();
        popupClosed();
        itemAct(page, "Paint", "category");
        element("categories.itemCategory").selectOption("");
        element("item.save").click();
        popupClosed();
        categoryAct(page, "Finishing", "delete");
        element("category.deletion.save").click();
        popupClosed();
        assertThat(category(page, "Finishing")).hasCount(0);
        assertThat(aloneLine(page, "Paint")).isVisible();
    }

    @Test(description = "A main category and an item are disabled and enabled again from their ⋮", testName = "a5125f3d-04a7-45eb-8809-c16deb1fb3e8", priority = 47, groups = "UC-012")
    public void aMainCategoryAndAnItemAreDisabledAndEnabledAgainFromTheirMenu() {
        final @NotNull Page page = onItems();
        final @NotNull String disabled = Words.of("ar", "categories.disabled");
        categoryAct(page, "Works", "disable");
        assertThat(category(page, "Works").locator("tr[id^='items.groupHead.']")).hasClass(Pattern.compile("disabled"));
        assertThat(category(page, "Works").locator("[id^='items.groupDisabled.']")).hasText(disabled);
        categoryAct(page, "Works", "enable");
        assertThat(category(page, "Works").locator("[id^='items.groupDisabled.']")).hasCount(0);
        itemAct(page, "Excavation", "disable");
        assertThat(itemRow(page, "Excavation").locator("[id^='items.details.']")).hasText(disabled);
        itemAct(page, "Excavation", "enable");
        assertThat(itemRow(page, "Excavation").locator("[id^='items.details.']")).hasText(Words.of("ar", "reports.tablesCount").replace("{0}", "1"));
    }

    @Test(description = "An item's ⋮ holds New table, Rename, Change side, Main category, Disable and Delete, gray on a built-in item but New table; its row opens no popup",
            testName = "e6a07581-ca51-42ea-a0ed-5110e5bd583f", priority = 45, groups = "UC-012")
    public void anItemsMenuHoldsItsActionsGrayOnABuiltInItemButNewTableAndItsRowOpensNoPopup() {
        final @NotNull Page page = onItems();
        itemRow(page, "Excavation").locator("[id^='items.name.']").click();
        Web.idle();
        popupClosed();
        final @NotNull String[] actions = {Words.of("ar", "tables.new"), Words.of("ar", "categories.rename"), Words.of("ar", "categories.changeSide"),
                Words.of("ar", "categories.mainCategory"), Words.of("ar", "categories.disable"), Words.of("ar", "swipe.remove")};
        itemRow(page, "Excavation").locator("[id$='.actions']").click();
        assertThat(itemRow(page, "Excavation").locator("[id$='.actionsMenu'] > *")).hasText(actions);
        assertThat(itemRow(page, "Excavation").locator("[id$='.actionsMenu'] > [disabled]")).hasCount(1);
        page.keyboard().press("Escape");
        final @NotNull Locator capital = itemRow(page, "رأس المال");
        capital.locator("[id$='.actions']").click();
        assertThat(capital.locator("[id$='.actionsMenu'] > *")).hasText(actions);
        assertThat(capital.locator("[id^='items.newTable.']")).isEnabled();
        assertThat(capital.locator("[id$='.actionsMenu'] > [disabled]")).hasCount(5);
        assertThat(capital.locator("[id^='items.rename.']")).hasAttribute("title", Words.of("ar", "categories.builtInItem"));
    }

    @Test(description = "An item holding no table is deleted from its ⋮, asked first, and Cancel keeps it", testName = "07c6dbf9-d1af-4869-bcd0-ad83ebeb0c9e", priority = 59, groups = "UC-012")
    public void anItemHoldingNoTableIsDeletedFromItsMenuAskedFirstAndCancelKeepsIt() {
        final @NotNull Page page = onItems();
        newItem(page, "Scaffolding");
        itemAct(page, "Scaffolding", "delete");
        assertThat(element("item.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("item.deletion.cancel").click();
        popupClosed();
        assertThat(itemRow(page, "Scaffolding")).isVisible();
        itemAct(page, "Scaffolding", "delete");
        element("item.deletion.save").click();
        popupClosed();
        assertThat(itemRow(page, "Scaffolding")).hasCount(0);
    }

    @Test(description = "An item's Delete is gray while it holds a table, on a built-in item, and without its permission", testName = "11306efc-3894-42e2-b0c2-19664771bf3f", priority = 60,
            groups = "UC-012")
    public void anItemsDeleteIsGrayWhileItHoldsATableOnABuiltInItemAndWithoutItsPermission() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "items");
        newItem(page, "Scaffolding");
        assertThat(itemRow(page, "Scaffolding").locator("[id^='items.delete.']")).isEnabled();
        assertThat(itemRow(page, "Excavation").locator("[id^='items.delete.']")).hasAttribute("title", Words.of("ar", "categories.itemHasTables"));
        assertThat(itemRow(page, "رأس المال").locator("[id^='items.delete.']")).hasAttribute("title", Words.of("ar", "categories.builtInItem"));
        final @NotNull Page other = Web.on(kept, People.in(kept, "seeStructure", "deleteCategories", "disableItems"), "items");
        assertThat(itemRow(other, "Scaffolding").locator("[id^='items.delete.']")).hasAttribute("title", Words.needs("deleteItems"));
        assertThat(itemRow(other, "Scaffolding").locator("[id^='items.delete.']")).isDisabled();
    }

    @Test(description = "A table holds the four fixed columns, locked, the three besides the description required and locked", testName = "a2961b12-cfdc-428d-b8a8-23242021b8fb",
            priority = 8, groups = "UC-012")
    public void aTableHoldsTheFourFixedColumnsLockedTheThreeBesidesTheDescriptionRequiredAndLocked() {
        final @NotNull Page page = onItems();
        askNewTable(page, "Excavation");
        for (final @NotNull String fixed : FIXED) {
            assertThat(inTable(page, fixed)).isChecked();
            assertThat(inTable(page, fixed)).isDisabled();
        }
        assertThat(required(page, "الوصف")).not().isChecked();
        assertThat(required(page, "الوصف")).isEnabled();
        for (final @NotNull String asked : List.of("التاريخ", "الحساب", "المبلغ")) {
            assertThat(required(page, asked)).isChecked();
            assertThat(required(page, asked)).isDisabled();
        }
        required(page, "الوصف").check();
        element("table.name").fill("Visits");
        element("table.save").click();
        popupClosed();
        openTable(page, "Excavation", "Visits");
        assertThat(inTable(page, "التاريخ")).isChecked();
        assertThat(required(page, "الوصف")).isChecked();
    }

    @Test(description = "A new project's first table holds the four fixed columns alone", testName = "27a60cdb-5b14-411a-837b-78e528000c3a", priority = 9, groups = "UC-012")
    public void aNewProjectsFirstTableHoldsTheFourFixedColumnsAlone() {
        final @NotNull Page page = Web.on(Ledger.empty(), "items");
        assertThat(element("items.empty.expenses")).isVisible();
        newItem(page, "Plumbing");
        askNewTable(page, "Plumbing");
        assertThat(page.locator("tr[id^='table.column.']")).hasCount(5);
        for (final @NotNull String fixed : FIXED) {
            assertThat(inTable(page, fixed)).isChecked();
        }
        assertThat(inTable(page, "نوع الحركة")).not().isChecked();
        assertThat(inTable(page, "نوع الحركة")).isEnabled();
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Plumbing"});
    }

    @Test(description = "Column missing? opens Columns and closes the popup", testName = "0774b015-c6a8-49fb-96f0-7ae25d6faa54", priority = 10, groups = "UC-012")
    public void columnMissingOpensColumnsAndClosesThePopup() {
        askNewTable(onItems(), "Excavation");
        assertThat(element("table.missingColumn")).hasText(Words.of("ar", "tables.missingColumn"));
        element("table.missingColumn").click();
        assertThat(element("columns.title")).isVisible();
        popupClosed();
    }

    @Test(description = "New table ticked a contract asks its value and no contractor", testName = "47d470b2-23bd-4927-a05a-287963ae6a5b", priority = 11, groups = "UC-012")
    public void newTableTickedAContractAsksItsValueAndNoContractor() {
        final @NotNull Page page = onItems();
        askContract(page, "Earthworks");
        assertThat(element("table.name")).hasValue("Earthworks");
        assertThat(page.locator("[id^='table.contractor'], [id^='table.openValue']")).hasCount(0);
        element("table.value").fill("5,000");
        element("table.save").click();
        popupClosed();
        element("web.item.contracts").click();
        final @NotNull Locator row = page.locator("[id^='contracts.row.']").filter(new Locator.FilterOptions().setHasText("Earthworks"));
        assertThat(row.locator("[id^='contracts.valueOf.']")).hasText("5,000.00");
        assertThat(row).containsText("Excavation");
    }

    @Test(description = "A contract named as another table of its item is refused with its words, and what was typed stays", testName = "302a32d1-cc79-4939-8e0d-0dfcc7aef3f1",
            priority = 12, groups = "UC-012")
    public void aContractNamedAsAnotherTableOfItsItemIsRefusedWithItsWordsAndWhatWasTypedStays() {
        final @NotNull Page page = onItems();
        askNewTable(page, "Excavation");
        element("table.contract.input").check();
        element("table.value").fill("1000");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        assertThat(element("table.value")).hasValue("1000");
        assertThat(element("table.contract.input")).isChecked();
        element("table.popupClose").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasCount(1);
    }

    @Test(description = "An item's side changes while nothing is entered in it", testName = "71a73b21-c8db-4da5-a7c1-419a9880f074", priority = 13, groups = "UC-012")
    public void anItemsSideChangesWhileNothingIsEnteredInIt() {
        final @NotNull Page page = onItems();
        newItem(page, "Rent");
        itemAct(page, "Rent", "side");
        element("categories.side.revenue.input").check();
        element("item.save").click();
        popupClosed();
        assertThat(element("items.table.revenue")).containsText("Rent");
        assertThat(element("items.table.expenses")).not().containsText("Rent");
    }

    @Test(description = "Unticking a column whose values entries hold asks first, then takes the values from that table alone", testName = "0d0ead63-b3b1-4d0d-8f63-8063d5393e17",
            priority = 14, groups = "UC-012")
    public void untickingAColumnWhoseValuesEntriesHoldAsksFirstThenTakesTheValuesFromThatTableAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String truck = Ledger.withColumn(kept, "Truck", "text", false);
        Ledger.draftWith(kept, Map.of(truck, "T-1"));
        final @NotNull Page page = Web.on(kept, "items");
        openTable(page, "Excavation", "Excavation");
        inTable(page, "Truck").uncheck();
        inTable(page, "طريقة الدفع").uncheck();
        element("table.save").click();
        assertThat(element("table.warning.0")).hasText(Words.of("ar", "tables.untickWarning").replace("{0}", "Truck").replace("{1}", "1"));
        assertThat(element("table.warning.1")).hasCount(0);
        assertThat(inTable(page, "Truck")).not().isChecked();
        element("table.popupClose").click();
        popupClosed();
        openTable(page, "Excavation", "Excavation");
        assertThat(inTable(page, "Truck")).isChecked();
        inTable(page, "Truck").uncheck();
        element("table.save").click();
        assertThat(element("table.warning.0")).isVisible();
        element("table.save").click();
        popupClosed();
        openTable(page, "Excavation", "Excavation");
        assertThat(inTable(page, "Truck")).not().isChecked();
    }

    @Test(description = "A table without a name shows the name of its item, whatever the item is called", testName = "cc3817e7-24f7-4238-9a2d-11f823f2ca78", priority = 17, groups = "UC-012")
    public void aTableWithoutANameShowsTheNameOfItsItemWhateverTheItemIsCalled() {
        final @NotNull Page page = onItems();
        newItem(page, "Plumbing");
        newTable(page, "Plumbing", "   ");
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Plumbing"});
        itemAct(page, "Plumbing", "rename");
        element("item.name").fill("Pipes");
        element("item.save").click();
        popupClosed();
        assertThat(chips(page, "Pipes")).hasText(new String[]{"Pipes"});
    }

    @Test(description = "A second table without a name, or named as the item, is refused", testName = "4bf2b192-5ba1-4e90-adf9-f05118ced5f9", priority = 19, groups = "UC-012")
    public void aSecondTableWithoutANameOrNamedAsTheItemIsRefused() {
        final @NotNull Page page = onItems();
        for (final @NotNull String taken : List.of("", "Excavation", "  Excavation  ")) {
            askNewTable(page, "Excavation");
            element("table.name").fill(taken);
            element("table.save").click();
            assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
            element("table.cancel").click();
            popupClosed();
        }
        assertThat(chips(page, "Excavation")).hasCount(1);
    }

    @Test(description = "A table renamed to the name of another keeps its own", testName = "b28d4a02-6e60-4685-bba2-d52548dc9bd8", priority = 20, groups = "UC-012")
    public void aTableRenamedToTheNameOfAnotherKeepsItsOwn() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "Ground floor");
        openTable(page, "Excavation", "Ground floor");
        element("table.name").fill("Excavation");
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        element("table.cancel").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Ground floor"});
    }

    @Test(description = "A table name with signs is shown as it was typed", testName = "c5326ed5-76b0-4666-9fa1-ca6c202dab1f", priority = 21, groups = "UC-012")
    public void aTableNameWithSignsIsShownAsItWasTyped() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "<b>Bold</b> & \"quoted\"");
        assertThat(element("items.table.expenses").locator("b")).hasCount(0);
        assertThat(chips(page, "Excavation").last()).hasText("<b>Bold</b> & \"quoted\"");
    }

    @Test(description = "A table holding entries becomes a contract its entries paid into but is not deleted", testName = "bd3b1137-c470-4de8-bfef-be413f1b36c7", priority = 22, groups = "UC-012")
    public void aTableHoldingEntriesBecomesAContractItsEntriesPaidIntoButIsNotDeleted() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "items");
        refusesToGo(page);
        openTable(page, "Excavation", "Excavation");
        element("table.contract.input").check();
        element("table.value").fill("1000");
        element("table.save").click();
        popupClosed();
        final @NotNull Locator said = lineOf(page, "Excavation");
        assertThat(said).containsText(Words.of("ar", "tables.isContract"));
        assertThat(said).containsText("900.00");
        element("table.popupClose").click();
        popupClosed();
        refusesToGo(page);
    }

    @Test(description = "A table with an entry waiting for approval is not deleted", testName = "50ae5c7e-21a5-4171-812b-651ba2050f33", priority = 23, groups = "UC-012")
    public void aTableWithAnEntryWaitingForApprovalIsNotDeleted() {
        refusesToGo(Web.on(Ledger.withEntries(List.of(), List.of(100)), "items"));
    }

    @Test(description = "A table whose entry was removed after its approval is not deleted, and the message says why", testName = "a417c914-6d9f-4d2a-a370-7f8743ab58dd", priority = 24, groups = "UC-012")
    public void aTableWhoseEntryWasRemovedAfterItsApprovalIsNotDeletedAndTheMessageSaysWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.removeApproved(kept, kept.entryIds().getFirst());
        final @NotNull Page page = Web.on(kept, "items");
        assertThat(lineOf(page, "Excavation")).containsText(Words.of("ar", "reports.entriesCount").replace("{0}", "0"));
        element("table.delete").click();
        element("table.deletion.save").click();
        assertThat(element("table.deleteForm.refusal")).containsText("حُذفت بعد اعتمادها");
    }

    @Test(description = "An item holding entries, or one removed after its approval, does not change its side", testName = "9e43edab-e6a1-46f7-ba80-ee270d1f6b6c", priority = 25, groups = "UC-012")
    public void anItemHoldingEntriesOrOneRemovedAfterItsApprovalDoesNotChangeItsSide() {
        for (final boolean isRemoved : List.of(false, true)) {
            final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
            if (isRemoved) {
                Ledger.removeApproved(kept, kept.entryIds().getFirst());
            }
            asksForRevenue(Web.on(kept, "items"));
            assertThat(element("item.form.refusal")).hasText(Words.of("ar", "categories.itemHasEntries"));
            assertThat(element("item.form.refusal")).containsText("حُذفت بعد اعتمادها");
        }
    }

    @Test(description = "An item holding a contract does not change its side", testName = "dcba2887-baf3-4e19-aa0f-67a79f568811", priority = 26, groups = "UC-012")
    public void anItemHoldingAContractDoesNotChangeItsSide() {
        asksForRevenue(Web.on(Ledger.withContract(1000), "items"));
        assertThat(element("item.form.refusal")).hasText(Words.of("ar", "categories.itemHasContract"));
    }

    @Test(description = "A revenue item's table is never a contract", testName = "c8d37a58-1cc6-4bda-893f-a02de2b1a48b", priority = 27, groups = "UC-012")
    public void aRevenueItemsTableIsNeverAContract() {
        final @NotNull Page page = onItems();
        newRevenueItem("Rent");
        askNewTable(page, "Rent");
        assertThat(element("table.contract")).hasCount(0);
        assertThat(element("table.name")).isVisible();
    }

    @Test(description = "New table makes a contract, which says what remains of it", testName = "6771504a-6efe-4062-b6b0-94bddfa1a4f7", priority = 28, groups = "UC-012")
    public void newTableMakesAContractWhichSaysWhatRemainsOfIt() {
        final @NotNull Page page = onItems();
        askContract(page, "Earthworks");
        element("table.value").fill("5,000");
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Earthworks"});
        assertThat(chips(page, "Excavation").last()).hasClass(Pattern.compile("contract"));
        final @NotNull Locator said = lineOf(page, "Earthworks");
        assertThat(said).containsText(Words.of("ar", "tables.isContract"));
        assertThat(said).containsText("5,000.00");
    }

    @Test(description = "A contract with its value left empty has none and says so", testName = "2d84e1be-26bd-4dc7-982c-ddd5494e2f84", priority = 29, groups = "UC-012")
    public void aContractWithItsValueLeftEmptyHasNoneAndSaysSo() {
        final @NotNull Page page = onItems();
        askContract(page, "Earthworks");
        assertThat(element("table.value")).hasValue("");
        element("table.save").click();
        popupClosed();
        final @NotNull Locator said = lineOf(page, "Earthworks");
        assertThat(said).containsText(Words.of("ar", "contracts.noValue"));
        assertThat(said).not().containsText(Words.of("ar", "contracts.remaining"));
    }

    @Test(description = "A contract takes a value not below zero with two decimals at most", testName = "6662c124-4235-4d53-b0d3-8e13b49ebe8e", priority = 30, groups = "UC-012")
    public void aContractTakesAValueNotBelowZeroWithTwoDecimalsAtMost() {
        final @NotNull Page page = onItems();
        askContract(page, "Earthworks");
        for (final @NotNull String wrong : List.of("abc", "-5", "1.234")) {
            element("table.value").fill(wrong);
            assertTrue(Web.refuses("table.value"), wrong);
        }
        element("table.value").fill("12.5");
        assertFalse(Web.refuses("table.value"), "two places at most");
        element("table.save").click();
        popupClosed();
        assertThat(lineOf(page, "Earthworks")).containsText("12.50");
    }

    @Test(description = "An empty table becomes a contract, and a table again", testName = "c9b2baf9-e446-43b0-9e24-95c36e5876d1", priority = 32, groups = "UC-012")
    public void anEmptyTableBecomesAContractAndATableAgain() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "Ground floor");
        openTable(page, "Excavation", "Ground floor");
        element("table.contract.input").check();
        assertThat(element("table.name")).hasValue("Ground floor");
        element("table.value").fill("1000");
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Ground floor"});
        assertThat(chips(page, "Excavation").last()).hasClass(Pattern.compile("contract"));
        openTable(page, "Excavation", "Ground floor");
        element("table.contract.input").uncheck();
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation", "Ground floor"});
        assertThat(chips(page, "Excavation").last()).not().hasClass(Pattern.compile("contract"));
        element("web.item.contracts").click();
        assertThat(element("contracts.title")).isVisible();
        assertThat(page.locator("[id^='contracts.row.']")).hasCount(0);
    }

    @Test(description = "Cancel keeps a table whose deletion was asked", testName = "b9e3bf87-c2f8-4021-b598-6d30bc27eb3e", priority = 33, groups = "UC-012")
    public void cancelKeepsATableWhoseDeletionWasAsked() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "Ground floor");
        openTable(page, "Excavation", "Ground floor");
        element("table.delete").click();
        element("table.deletion.cancel").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasCount(2);
    }

    @Test(description = "The search finds an item by its name or its main category's, and says when none matches", testName = "3e610dac-dd4e-4da6-9789-a7fd39606ba5",
            priority = 34, groups = "UC-012")
    public void theSearchFindsAnItemByItsNameOrItsMainCategorysAndSaysWhenNoneMatches() {
        final @NotNull Page page = onItems();
        newItem(page, "Safety");
        Web.openSearch("items");
        element("items.search").fill("Exca");
        assertThat(itemRow(page, "Excavation")).isVisible();
        assertThat(itemRow(page, "Safety")).hasCount(0);
        element("items.search").fill("Works");
        assertThat(itemRow(page, "Excavation")).isVisible();
        element("items.search").fill("No such item");
        assertThat(element("items.empty.expenses")).hasText(Words.of("ar", "categories.empty"));
        element("items.search").fill("");
        assertThat(page.locator("tr[id^='items.item.']")).hasCount(4);
    }

    @Test(description = "A table dragged keeps its new place", testName = "cf6e04f3-6d46-4ba6-aa69-fdc3f4c2985e", priority = 35, groups = "UC-012")
    public void aTableDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onItems();
        newTable(page, "Excavation", "Ground floor");
        Web.idle();
        chips(page, "Excavation").last().dragTo(chips(page, "Excavation").first(), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Ground floor", "Excavation"});
        Web.idle();
        page.reload();
        assertThat(element("items.title")).isVisible();
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Ground floor", "Excavation"});
    }

    @Test(description = "An items tables move for whoever edits tables and stay put for whoever edits items alone", testName = "5a6baaa4-726b-4a59-8e7f-6d98973e734a", priority = 61,
            groups = "UC-012")
    public void anItemsTablesMoveForWhoeverEditsTablesAndStayPutForWhoeverEditsItemsAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page tables = Web.on(kept, People.in(kept, "seeStructure", "editTables"), "items");
        assertThat(chips(tables, "Excavation").first()).hasAttribute("draggable", "true");
        final @NotNull Page items = Web.on(kept, People.in(kept, "seeStructure", "editItems"), "items");
        assertThat(chips(items, "Excavation").first()).not().hasAttribute("draggable", "true");
    }

    @Test(description = "A sides lines move for whoever edits categories and a categorys items for whoever edits items", testName = "5014ba9c-56f2-47f2-b807-060207088be7",
            priority = 62, groups = "UC-012")
    public void aSidesLinesMoveForWhoeverEditsCategoriesAndACategorysItemsForWhoeverEditsItems() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        newItem(Web.on(kept, "items"), "Safety");
        final @NotNull Page categories = Web.on(kept, People.in(kept, "seeStructure", "editCategories"), "items");
        assertThat(category(categories, "Works")).hasAttribute("draggable", "true");
        assertThat(aloneLine(categories, "Safety")).hasAttribute("draggable", "true");
        assertThat(itemRow(categories, "Excavation")).not().hasAttribute("draggable", "true");
        final @NotNull Page items = Web.on(kept, People.in(kept, "seeStructure", "editItems"), "items");
        assertThat(itemRow(items, "Excavation")).hasAttribute("draggable", "true");
        assertThat(category(items, "Works")).not().hasAttribute("draggable", "true");
        assertThat(aloneLine(items, "Safety")).not().hasAttribute("draggable", "true");
    }

    @Test(description = "A contracts Delete asks to delete contracts beside deleting tables", testName = "b62d12fb-9ed6-4191-bfc2-c33ebe962b7b", priority = 62, groups = "UC-012")
    public void aContractsDeleteAsksToDeleteContractsBesideDeletingTables() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(1000);
        openTable(Web.on(kept, People.in(kept, "seeStructure", "editTables", "deleteTables", "editContracts"), "items"), "Excavation", "Earthworks");
        assertThat(element("table.delete")).isDisabled();
        assertThat(element("table.delete")).hasAttribute("title", Words.needs("deleteContracts"));
        openTable(Web.on(kept, People.in(kept, "seeStructure", "editTables", "deleteTables", "deleteContracts"), "items"), "Excavation", "Earthworks");
        assertThat(element("table.delete")).isEnabled();
    }

    @Test(description = "Whoever holds no contract permission adds no contract and changes none", testName = "f5b9da27-b9ad-413a-92d6-d594697c36b7", priority = 37, groups = "UC-012")
    public void whoeverHoldsNoContractPermissionAddsNoContractAndChangesNone() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(1000);
        final @NotNull Page page = Web.on(kept, People.in(kept, "seeStructure", "addTables", "editTables", "deleteTables"), "items");
        askNewTable(page, "Excavation");
        assertThat(element("table.contract.input")).isDisabled();
        assertThat(element("table.name")).isVisible();
        element("table.cancel").click();
        popupClosed();
        openTable(page, "Excavation", "Earthworks");
        assertThat(element("table.save")).isDisabled();
        assertThat(element("table.delete")).isDisabled();
    }

    @Test(description = "A new table is offered the columns of the newest table of its side", testName = "93541dc5-40d4-42ea-a388-b32f58b5c273", priority = 38, groups = "UC-012")
    public void aNewTableIsOfferedTheColumnsOfTheNewestTableOfItsSide() {
        final @NotNull Page page = onItems();
        newItem(page, "Plumbing");
        askNewTable(page, "Plumbing");
        assertThat(inTable(page, "المورد")).isChecked();
        assertThat(inTable(page, "الاتفاقية")).not().isChecked();
        inTable(page, "الاتفاقية").check();
        element("table.save").click();
        popupClosed();
        newRevenueItem("Rent");
        askNewTable(page, "Rent");
        assertThat(inTable(page, "المورد")).not().isChecked();
        element("table.cancel").click();
        popupClosed();
        askNewTable(page, "Excavation");
        assertThat(inTable(page, "الاتفاقية")).isChecked();
    }

    @Test(description = "An item is added with no table, and one is added to it after from its ⋮", testName = "1fb6929f-b27c-439b-9569-9ecfcc25187f", priority = 43, groups = "UC-012")
    public void anItemIsAddedWithNoTableAndOneIsAddedToItAfterFromItsMenu() {
        final @NotNull Page page = onItems();
        newItem(page, "Plumbing");
        assertThat(chips(page, "Plumbing")).hasCount(0);
        askNewTable(page, "Plumbing");
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Plumbing"});
    }

    @Test(description = "A finished project keeps its categories, items and tables as they are", testName = "b77c4d7a-cb19-4ec7-8f87-ed63c5841484", priority = 44, groups = "UC-012")
    public void aFinishedProjectKeepsItsCategoriesItemsAndTablesAsTheyAre() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.close(kept);
        final @NotNull Page page = Web.on(kept, "items");
        assertThat(element("categories.add")).isDisabled();
        assertThat(element("items.add")).isDisabled();
        assertThat(element("items.hint")).hasCount(0);
        assertThat(page.locator("[id='items.table.expenses'] [draggable=true]")).hasCount(0);
        for (final @NotNull Locator choice : page.locator("[id$='.actionsMenu'] button, [id$='.actionsMenu'] input").all()) {
            assertThat(choice).isDisabled();
        }
        assertThat(chips(page, "Excavation")).isDisabled();
    }

    @Test(description = "A table's Edit moves it with its entries to the item chosen in «البند», which offers the enabled items of its side alone",
            testName = "88e5c4fb-5259-4f04-91b6-96bf5d34c41d", priority = 48, groups = "UC-012")
    public void aTablesEditMovesItWithItsEntriesToTheItemChosenWhichOffersTheEnabledItemsOfItsSideAlone() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "items");
        newItem(page, "Plumbing");
        newItem(page, "Painting");
        itemAct(page, "Painting", "disable");
        assertThat(itemRow(page, "Painting").locator("[id^='items.details.']")).containsText(Words.of("ar", "categories.disabled"));
        newRevenueItem("Rent");
        openTable(page, "Excavation", "Excavation");
        assertThat(element("table.item").locator("option:checked")).hasText("Excavation");
        assertThat(element("table.item")).not().containsText("Rent");
        assertThat(element("table.item")).not().containsText("Painting");
        element("table.item").selectOption(new SelectOption().setLabel("Plumbing"));
        element("table.save").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasCount(0);
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Excavation"});
        chips(page, "Plumbing").click();
        assertThat(element("table.line")).containsText(Words.of("ar", "reports.entriesCount").replace("{0}", "1"));
    }

    @Test(description = "A table's chip dropped on another item's tables moves the table there", testName = "38cc7e46-1d76-403a-9ece-4ff90e10103a", priority = 49, groups = "UC-012")
    public void aTablesChipDroppedOnAnotherItemsTablesMovesTheTableThere() {
        final @NotNull Page page = onItems();
        newItem(page, "Plumbing");
        Web.idle();
        page.waitForResponse(answer -> answer.url().endsWith("/edit"),
                () -> chips(page, "Excavation").first().dragTo(itemRow(page, "Plumbing").locator("[id^='items.chips.']")));
        popupClosed();
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Excavation"});
        assertThat(chips(page, "Excavation")).hasCount(0);
        page.reload();
        assertThat(element("items.title")).isVisible();
        assertThat(chips(page, "Plumbing")).hasText(new String[]{"Excavation"});
    }

    @Test(description = "A refused drop opens the table's popup saying why, and the chip stays with its item", testName = "9121f8db-d534-40ac-807a-7c47bb916680", priority = 50, groups = "UC-012")
    public void aRefusedDropOpensTheTablesPopupSayingWhyAndTheChipStaysWithItsItem() {
        final @NotNull Page page = onItems();
        newItem(page, "Plumbing");
        newTable(page, "Plumbing", "Excavation");
        Web.idle();
        chips(page, "Excavation").first().dragTo(itemRow(page, "Plumbing").locator("[id^='items.chips.']"));
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.tableNameTaken"));
        assertThat(element("table.item").locator("option:checked")).hasText("Plumbing");
        assertThat(chips(page, "Excavation")).hasText(new String[]{"Excavation"});
        assertThat(chips(page, "Plumbing")).hasCount(1);
        element("table.cancel").click();
        popupClosed();
        assertThat(chips(page, "Excavation")).hasCount(1);
    }

    @Test(description = "Swapping a toggle for the movement type says what moves first and Save again hands its entries over",
            testName = "930476b9-dcf4-4476-a0cb-e3f6f032f270", priority = 51, groups = "UC-012")
    public void swappingAToggleForTheMovementTypeSaysWhatMovesFirstAndSaveAgainHandsItsEntriesOver() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String entry = Ledger.draftWith(kept, Map.of(Ledger.withColumn(kept, "مرتجع", "toggle", false), "true"));
        final @NotNull Page page = Web.on(kept, "items");
        openTable(page, "Excavation", "Excavation");
        inTable(page, "مرتجع").uncheck();
        inTable(page, "نوع الحركة").check();
        element("table.save").click();
        assertThat(element("table.warning.0")).hasText(Words.of("ar", "tables.handOverWarning").replace("{0}", "مرتجع").replace("{1}", "1").replace("{2}", "نوع الحركة"));
        element("table.save").click();
        popupClosed();
        final @NotNull JsonPath read = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/" + entry).then().statusCode(200)
                .extract().jsonPath();
        assertEquals(List.of(read.getString("entry.movement"), read.getDouble("entry.amount")), List.of("minus", -100.0));
    }

    @Test(description = "A table ticking a second column that turns the amount below zero is refused in its popup and keeps the one it had",
            testName = "2db78d1a-1b2c-4f7f-b177-592e691e2d71", priority = 52, groups = "UC-012")
    public void aTableTickingASecondColumnThatTurnsTheAmountBelowZeroIsRefusedInItsPopupAndKeepsTheOneItHad() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.withColumn(kept, "مرتجع", "toggle", false);
        final @NotNull Page page = Web.on(kept, "items");
        openTable(page, "Excavation", "Excavation");
        inTable(page, "نوع الحركة").check();
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.oneMinus"));
        element("table.popupClose").click();
        popupClosed();
        openTable(page, "Excavation", "Excavation");
        assertThat(inTable(page, "مرتجع")).isChecked();
        assertThat(inTable(page, "نوع الحركة")).not().isChecked();
    }

    @Test(description = "A column that turns entries below zero is not unticked in its popup while they count it", testName = "0cf90d2c-66c0-49e4-80ad-a7dc43bf19f8",
            priority = 53, groups = "UC-012")
    public void aColumnThatTurnsEntriesBelowZeroIsNotUntickedInItsPopupWhileTheyCountIt() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.draftWith(kept, Map.of(Ledger.withColumn(kept, "مرتجع", "toggle", false), "true"));
        final @NotNull Page page = Web.on(kept, "items");
        openTable(page, "Excavation", "Excavation");
        inTable(page, "مرتجع").uncheck();
        element("table.save").click();
        assertThat(element("table.form.refusal")).hasText(Words.of("ar", "categories.minusCounted").replace("{0}", "1"));
        element("table.popupClose").click();
        popupClosed();
        openTable(page, "Excavation", "Excavation");
        assertThat(inTable(page, "مرتجع")).isChecked();
    }

    @Test(description = "A main category is renamed from its menu, and a blank name sent by its address is refused in the popup that asked it",
            testName = "6840ccf2-95da-4981-82f0-94c67d6bfb20", priority = 54, groups = "UC-012")
    public void aMainCategoryIsRenamedFromItsMenuAndABlankNameSentByItsAddressIsRefusedInThePopupThatAskedIt() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String finishing = Ledger.addCategory(kept, "Finishing", false);
        final @NotNull Page page = Web.on(kept, "items");
        categoryAct(page, "Finishing", "rename");
        assertThat(element("category.name")).hasValue("Finishing");
        element("category.name").fill("Fit-out");
        element("category.save").click();
        popupClosed();
        assertThat(category(page, "Fit-out")).isVisible();
        final @NotNull String invalid = Words.of("ar", "categories.invalidName");
        for (final @NotNull String path : List.of("/structure/category/" + finishing + "/rename", "/structure/category/new/add", "/structure/item/new/add")) {
            final @NotNull String answer = page.request().post(Web.URL + path, RequestOptions.create().setForm(FormData.create().set("name", " ").set("side", "revenue"))).text();
            assertTrue(answer.contains(invalid), path + ": " + answer);
        }
        assertThat(category(page, "Fit-out")).isVisible();
    }

    @Test(description = "Items is refused by its address for a line the project does not hold, a popup there is none of, and whoever may not change the structure",
            testName = "19abbe42-ea44-47bd-b45e-dfc14b86fc08", priority = 55, groups = "UC-012")
    public void itemsIsRefusedByItsAddressForALineTheProjectDoesNotHoldAPopupThereIsNoneOfAndWhoeverMayNotChangeTheStructure() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String finishing = Ledger.addCategory(kept, "Finishing", false);
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull Page managers = Web.on(kept, "items");
        assertEquals(managers.request().get(Web.URL + "/popup/structure/category/" + elsewhere + "?asking=rename").status(), 404);
        assertEquals(managers.request().get(Web.URL + "/popup/structure/category/" + finishing + "?asking=side").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/structure/category/" + elsewhere + "/rename").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/structure/category/abc/reorder").status(), 404);
        final @NotNull Page reader = Web.on(kept, People.in(kept, "seeStructure"), "items");
        assertEquals(reader.request().post(Web.URL + "/structure/category/new/add").status(), 403);
        assertEquals(reader.request().post(Web.URL + "/structure/reorder").status(), 403);
        assertEquals(reader.request().post(Web.URL + "/structure/category/" + finishing + "/reorder").status(), 403);
    }

    @Test(description = "A table there is none of, or an action its address does not fit, is not found, and a change without its permission is refused", testName = "208ac485-f290-4885-a672-b492dabb9255", priority = 56, groups = "UC-012")
    public void aTableThereIsNoneOfOrAnActionItsAddressDoesNotFitIsNotFoundAndAChangeWithoutItsPermissionIsRefused() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String item = Ledger.excavation(kept);
        final @NotNull String table = Ledger.excavationTable(kept);
        final @NotNull String unknown = UUID.randomUUID().toString();
        final @NotNull Page page = Web.atHome(kept);
        assertEquals(page.request().get(Web.URL + "/popup/table/" + item + "/" + unknown).status(), 404);
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("typed", "on").set("name", "Second"));
        for (final @NotNull String path : List.of("/table/" + item + "/" + unknown + "/edit", "/table/" + item + "/new/edit", "/table/" + item + "/" + table + "/add")) {
            assertEquals(page.request().post(Web.URL + path, typed).status(), 404, path);
        }
        final @NotNull Page member = Web.atHome(kept, People.in(kept, "seeStructure"));
        assertEquals(member.request().post(Web.URL + "/table/" + item + "/new/add", typed).status(), 403);
    }

    @Test(description = "A contract's value typed that is no number is refused", testName = "d29cf85a-4569-4abd-b3c8-bcf4050f73cd", priority = 57, groups = "UC-012")
    public void aContractsValueTypedThatIsNoNumberIsRefused() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("typed", "on").set("name", "Earthworks").set("contract", "on")
                .set("value", "abc"));
        assertTrue(page.request().post(Web.URL + "/table/" + Ledger.excavation(kept) + "/new/add", typed).text().contains(Words.of("ar", "categories.invalidValue")));
    }

    @Test(description = "The search keeps a main category whose name holds it, an empty one too, whichever way its Arabic is spelled", testName = "22d93cf3-476b-4540-ac5f-7f6ea54a15fb",
            priority = 58, groups = "UC-012")
    public void theSearchKeepsAMainCategoryWhoseNameHoldsItAnEmptyOneTooWhicheverWayItsArabicIsSpelled() {
        final @NotNull Page page = onItems();
        newCategory(page, "أعمال الموقع");
        newItem(page, "إنارة");
        Web.openSearch("items");
        element("items.search").fill("اعمال");
        assertThat(category(page, "أعمال الموقع")).isVisible();
        assertThat(itemRow(page, "إنارة")).hasCount(0);
        element("items.search").fill("انارة");
        assertThat(itemRow(page, "إنارة")).isVisible();
        assertThat(category(page, "أعمال الموقع")).hasCount(0);
    }
}
