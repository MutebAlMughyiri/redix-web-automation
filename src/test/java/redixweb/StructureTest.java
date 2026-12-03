// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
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
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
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

    /** Adds, from the category's panel in front, the item named name of type, through Add item in its ⋮ menu; its panel shows it. */
    private static void addItem(final @NotNull Page page, final @NotNull String name, final @NotNull String type) {
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        element("item.name").fill(name);
        element("categories.itemType." + type + ".input").check();
        element("item.save").click();
        assertThat(element("item.title")).hasText(name);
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
        addItem(page, "Paint", "contractorPayments");
        assertThat(element("item.type")).hasText(Words.of("ar", "categories.typeContractorPayments"));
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
        addItem(page, "Paint", "purchases");
        page.locator("tr[id^='categories.tile.']").filter(new Locator.FilterOptions().setHasText("Finishing")).click();
        addItem(page, "Tiles", "purchases");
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

    @Test(description = "New subgroup, Rename, a table moved with Alt+Up, and Delete asked first, on an item's Tables", testName = "3c7a9e15-8b2d-4f6c-a1e9-5d0b7f2c4e83",
            priority = 3)
    public void newSubgroupRenameATableMovedWithAltUpAndDeleteAskedFirstOnAnItemsTables() {
        final @NotNull Page page = onCategories();
        itemRow(page, "Excavation").click();
        panelAction("item", "categories.tables").click();
        assertThat(element("tables.title")).containsText("Excavation");
        element("tables.add").click();
        element("table.name").fill("Ground floor");
        element("table.save").click();
        assertThat(element("table.title")).hasText("Ground floor");
        panelAction("table", "tables.rename").click();
        element("table.name").fill("Basement");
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
        assertThat(element("table.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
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
        element("categories.itemType.purchases.input").check();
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

    @Test(description = "A revenue item stands among the revenue and a revenue category takes revenue types alone", testName = "32c0b452-d948-4ec3-96bb-46ed82ac05d6", priority = 6)
    public void aRevenueItemStandsAmongTheRevenueAndARevenueCategoryTakesRevenueTypesAlone() {
        final @NotNull Page page = onCategories();
        newRevenueCategory("Sales");
        assertThat(element("category.side")).hasText(Words.of("ar", "categories.sideRevenue"));
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("categories.itemType.sale")).isVisible();
        assertThat(element("categories.itemType.purchases")).isHidden();
        element("item.name").fill("Villa sales");
        element("categories.itemType.sale.input").check();
        element("item.save").click();
        assertThat(element("item.title")).hasText("Villa sales");
        assertThat(page.locator("[id='categories.table.revenue']")).containsText("Villa sales");
        assertThat(page.locator("[id='categories.table.expenses']")).not().containsText("Villa sales");
        newCategory("Finishing");
        element("category.actions").click();
        page.locator("[id^='categories.addItem.']").click();
        assertThat(element("categories.itemType.purchases")).isVisible();
        assertThat(element("categories.itemType.sale")).isHidden();
    }

    @Test(description = "A main category is deleted, asked first, only while it is empty", testName = "b012d0cc-a010-44c0-a3a8-3c9eae37bedc", priority = 7)
    public void aMainCategoryIsDeletedAskedFirstOnlyWhileItIsEmpty() {
        final @NotNull Page page = onCategories();
        newCategory("Finishing");
        final @NotNull Locator row = page.locator("tr[id^='categories.tile.']").filter(new Locator.FilterOptions().setHasText("Finishing"));
        addItem(page, "Paint", "purchases");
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

    @Test(description = "An item is given columns of its own, a copy of its set", testName = "56d98c72-98f1-4f1f-946b-4f9e3dc31be1", priority = 8)
    public void anItemIsGivenColumnsOfItsOwnACopyOfItsSet() {
        final @NotNull Page page = onCategories();
        itemRow(page, "Excavation").click();
        assertThat(element("item.set.tables.open")).hasText("Purchases");
        element("item.set.tables.own").click();
        assertThat(element("item.set.tables.open")).hasText("Excavation");
        element("item.set.tables.open").click();
        assertThat(element("columns.title")).containsText("Excavation");
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(7);
    }

    @Test(description = "An item points at another set of the project's", testName = "ef5be514-b84f-4969-9394-453ce5d104ee", priority = 9)
    public void anItemPointsAtAnotherSetOfTheProjects() {
        final @NotNull Page page = onCategories();
        itemRow(page, "Excavation").click();
        panelAction("item", "categories.item.sets").click();
        element("item.set").selectOption(optionOf("item.set", "Payments"));
        element("item.save").click();
        assertThat(element("item.set.tables.open")).hasText("Payments");
    }
}
