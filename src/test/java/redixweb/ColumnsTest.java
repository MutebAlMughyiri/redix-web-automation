// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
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
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static redix.support.TablePopup.inTable;
import static redix.support.TablePopup.required;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/**
 * The web's Columns (UC-013, redix-api #196 R2, D3, D4, G2, G3, G4): the project's columns in one order, every form in the one popup, on a new manager's
 * project made through the API, whose Excavation ticks the movement type, the supplier, the payment method and the attachment besides the four fixed columns.
 */
public class ColumnsTest {
    /** The page the side menu's item opens, whose title is title, for kept's manager, in language. */
    private static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull String title, final @NotNull String language) {
        final @NotNull Page page = Web.atHome(kept, language);
        Web.openItem(item);
        assertThat(element(title)).isVisible();
        return page;
    }

    /** Columns of a new manager's project. */
    private static @NotNull Page onColumns() {
        return Web.on(Ledger.withNoEntries(), "columns");
    }

    /** The popup is closed: a form was kept, or left. */
    private static void popupClosed() {
        assertThat(element("web.popup")).isHidden();
    }

    /** The row of the column named name, exactly. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='columns.row.']").filter(new Locator.FilterOptions().setHas(page.locator("[id^='columns.name.']",
                new Page.LocatorOptions().setHasText(Pattern.compile("^" + Web.literal(name) + "$")))));
    }

    /** The names of the columns, in order. */
    private static @NotNull Locator names(final @NotNull Page page) {
        return page.locator("[id^='columns.name.']");
    }

    /** Opens the column named name in the details panel. */
    private static void open(final @NotNull Page page, final @NotNull String name) {
        row(page, name).locator("[id^='columns.name.']").click();
        assertThat(element("column.title")).hasText(name);
    }

    /** Asks New column of the kind holds, holds its name in the popup, its name typed. */
    private static void askNew(final @NotNull String name, final @NotNull String holds) {
        element("columns.add").click();
        assertThat(element("column.popupTitle")).hasText(Words.of("ar", "columns.new"));
        element("column.holds").selectOption(holds);
        Web.idle();
        element("column.name").fill(name);
    }

    /** Adds the column named name of the kind holds; its panel shows it. */
    private static void newColumn(final @NotNull Page page, final @NotNull String name, final @NotNull String holds) {
        askNew(name, holds);
        element("column.save").click();
        popupClosed();
        assertThat(element("column.title")).hasText(name.strip());
        assertThat(row(page, name.strip())).isVisible();
    }

    /** Adds the list column named name with choices; its panel shows it. */
    private static void newList(final @NotNull Page page, final @NotNull String name, final @NotNull List<String> choices) {
        askNew(name, "list");
        for (int at = 0; at < choices.size(); at++) {
            if (at > 0) {
                element("column.choices.add").click();
            }
            element("column.choice." + at + ".name").fill(choices.get(at));
        }
        element("column.save").click();
        popupClosed();
        assertThat(row(page, name)).isVisible();
    }

    /** Opens the Edit of the column in the details panel. */
    private static void edit() {
        panelAction("column", "column.edit").click();
        assertThat(element("column.popupTitle")).hasText(Words.of("ar", "columns.edit"));
    }

    /** Removes the column named name, asked first. */
    private static void removed(final @NotNull Page page, final @NotNull String name) {
        open(page, name);
        panelAction("column", "column.remove").click();
        element("column.removeConfirm").click();
        popupClosed();
        assertThat(row(page, name)).hasCount(0);
    }

    /** The chip of Excavation's table on Items, which opens its popup. */
    private static @NotNull Locator excavationTable(final @NotNull Page page) {
        return page.locator("tr[id^='items.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).locator("[id^='items.chip.']").first();
    }

    /** Ticks, in Excavation's table popup on Items, the column named name, required or not, and comes back to Columns. */
    private static void tickInExcavation(final @NotNull Page page, final @NotNull String name, final boolean isRequired) {
        Web.openItem("items");
        excavationTable(page).click();
        inTable(page, name).check();
        if (isRequired) {
            required(page, name).check();
        }
        element("table.save").click();
        popupClosed();
        Web.openItem("columns");
    }

    /** Add entry, asking for Excavation's table. */
    private static void addingToExcavation() {
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
    }

    /** The report of Excavation, opened from the expenses. */
    private static void openReport(final @NotNull Page page) {
        page.locator("tr[id^='itemReports.category.'][id$='.body']").click();
        page.locator("tr[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "A column is added, edited and removed, asked first, from its panel, each in the popup", testName = "b510a86c-7785-4fb5-8dc2-142493b7383c", priority = 1, groups = "UC-013")
    public void aColumnIsAddedEditedAndRemovedAskedFirstFromItsPanelEachInThePopup() {
        final @NotNull Page page = onColumns();
        newColumn(page, "Truck", "text");
        assertThat(element("column.kind")).hasText(Words.of("ar", "columns.typeText"));
        edit();
        assertThat(element("column.name")).hasValue("Truck");
        element("column.name").fill("Lorry");
        element("column.save").click();
        popupClosed();
        assertThat(element("column.title")).hasText("Lorry");
        assertThat(row(page, "Lorry")).isVisible();
        panelAction("column", "column.remove").click();
        assertThat(element("column.removeQuestion.0")).containsText("Lorry");
        element("column.removeConfirm").click();
        popupClosed();
        assertThat(row(page, "Lorry")).hasCount(0);
    }

    @Test(description = "The four fixed columns are marked fixed, and none of them is removed", testName = "d190df12-0ada-4923-a19a-22da569f1efc", priority = 2, groups = "UC-013")
    public void theFourFixedColumnsAreMarkedFixedAndNoneOfThemIsRemoved() {
        final @NotNull Page page = onColumns();
        assertThat(page.locator("[id^='columns.fixed.']")).hasCount(4);
        for (final @NotNull String fixed : List.of("التاريخ", "الوصف", "الحساب", "المبلغ")) {
            assertThat(row(page, fixed).locator("[id^='columns.fixed.']")).hasText(Words.of("ar", "columns.fixed"));
            open(page, fixed);
            element("column.actions").click();
            assertThat(element("column.edit")).isVisible();
            assertThat(element("column.remove")).isDisabled();
            assertThat(element("column.remove")).hasAttribute("title", Words.of("ar", "columns.fixedColumn"));
            element("column.actions").click();
        }
        for (final @NotNull String removable : List.of("المورد", "نوع الحركة")) {
            open(page, removable);
            assertThat(panelAction("column", "column.remove")).isVisible();
        }
    }

    @Test(description = "A fact of the entry the project holds is not offered again, and is once its column is removed", testName = "eb4ac2c1-8f84-4a2e-bcba-0901d4849fd9",
            priority = 3, groups = "UC-013")
    public void aFactOfTheEntryTheProjectHoldsIsNotOfferedAgainAndIsOnceItsColumnIsRemoved() {
        final @NotNull Page page = onColumns();
        element("columns.add").click();
        assertThat(element("column.holds.supplier")).hasCount(0);
        assertThat(element("column.holds.entryDate")).hasCount(0);
        assertThat(element("column.holds.text")).hasCount(1);
        element("column.cancel").click();
        popupClosed();
        removed(page, "المورد");
        element("columns.add").click();
        assertThat(element("column.holds.supplier")).hasCount(1);
    }

    @Test(description = "A column no table ticks is not on Add entry, and is once its table ticks it", testName = "ae1e5b85-5a23-47e2-95ea-cf69fc1e5ed4", priority = 4, groups = "UC-013")
    public void aColumnNoTableTicksIsNotOnAddEntryAndIsOnceItsTableTicksIt() {
        final @NotNull Page page = onColumns();
        newColumn(page, "Truck", "text");
        assertThat(element("columns.tables." + row(page, "Truck").getAttribute("data-id"))).hasText("0");
        addingToExcavation();
        assertThat(element("addEntry.form")).not().containsText("Truck");
        Web.openItem("columns");
        tickInExcavation(page, "Truck", false);
        assertThat(element("columns.tables." + row(page, "Truck").getAttribute("data-id"))).hasText("1");
        addingToExcavation();
        assertThat(element("addEntry.form")).containsText("Truck");
    }

    @Test(description = "The columns move with Alt and the arrows and keep their places", testName = "b0744790-43d5-40ac-8b13-d1cb6a9fd396", priority = 5, groups = "UC-013")
    public void theColumnsMoveWithAltAndTheArrowsAndKeepTheirPlaces() {
        final @NotNull Page page = onColumns();
        final @NotNull String last = names(page).last().textContent();
        final int count = names(page).count();
        row(page, last).focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page).nth(count - 2)).hasText(last);
        Web.idle();
        page.reload();
        assertThat(names(page).nth(count - 2)).hasText(last);
    }

    @Test(description = "A column name is required, its longest the API's, and taken once in the project", testName = "33435ae1-ba67-4070-aaa7-4908c7b8a76e", priority = 6, groups = "UC-013")
    public void aColumnNameIsRequiredItsLongestTheApisAndTakenOnceInTheProject() {
        final @NotNull Page page = onColumns();
        element("columns.add").click();
        assertThat(element("column.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("column.name"), "an empty column");
        element("column.name").fill("المورد");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
        assertThat(element("column.name")).hasValue("المورد");
        element("column.cancel").click();
        assertThat(row(page, "المورد")).hasCount(1);
    }

    @Test(description = "A list column is added with its choices, as many as it needs, and a choice is renamed", testName = "03c4b934-bbc4-4759-9d72-d81a2663c74a", priority = 7, groups = "UC-013")
    public void aListColumnIsAddedWithItsChoicesAsManyAsItNeedsAndAChoiceIsRenamed() {
        final @NotNull Page page = onColumns();
        newList(page, "Kind", List.of("Buy", "Return", "Swap"));
        final @NotNull Locator chips = page.locator("[id='column.choiceChips'] > span");
        assertThat(chips).hasText(new String[]{"Buy", "Return", "Swap"});
        assertThat(row(page, "Kind")).containsText("Return");
        edit();
        assertThat(element("column.choice.0.name")).hasValue("Buy");
        element("column.choice.0.name").fill("Purchase");
        element("column.save").click();
        popupClosed();
        assertThat(chips).hasText(new String[]{"Purchase", "Return", "Swap"});
    }

    @Test(description = "A choice no longer offered is not on Add entry", testName = "f3a30f19-9208-4b55-b458-7dee5ef8134c", priority = 8, groups = "UC-013")
    public void aChoiceNoLongerOfferedIsNotOnAddEntry() {
        final @NotNull Page page = onColumns();
        newList(page, "Kind", List.of("Buy", "Return"));
        tickInExcavation(page, "Kind", false);
        open(page, "Kind");
        edit();
        element("column.choice.1.offered.input").uncheck();
        element("column.save").click();
        popupClosed();
        assertThat(page.locator("[id='column.choiceChips'] > span.disabled")).hasText(new String[]{"Return"});
        addingToExcavation();
        assertThat(page.locator("option[id^='addEntry.columnOption.']")).hasText(new String[]{"Buy"});
    }

    @Test(description = "Add entry offers the choices in the order they are moved to, a renamed one by its new name", testName = "b7a50da8-127f-48bd-aa94-62ac5c5f632d", priority = 9, groups = "UC-013")
    public void addEntryOffersTheChoicesInTheOrderTheyAreMovedToARenamedOneByItsNewName() {
        final @NotNull Page page = onColumns();
        newList(page, "Kind", List.of("Buy", "Return"));
        tickInExcavation(page, "Kind", false);
        open(page, "Kind");
        edit();
        element("column.choice.1.name").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(page.locator("input[id^='column.choice.'][id$='.name']").first()).hasValue("Return");
        Web.idle();
        element("column.choice.0.name").fill("Purchase");
        element("column.save").click();
        popupClosed();
        addingToExcavation();
        assertThat(page.locator("option[id^='addEntry.columnOption.']")).hasText(new String[]{"Return", "Purchase"});
    }

    @Test(description = "A choice renamed to a taken name keeps its own", testName = "70cb50ff-ef42-4c39-9ad8-734363f4c8e3", priority = 10, groups = "UC-013")
    public void aChoiceRenamedToATakenNameKeepsItsOwn() {
        final @NotNull Page page = onColumns();
        newList(page, "Kind", List.of("Buy", "Return"));
        edit();
        element("column.choice.1.name").fill("Buy");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.choiceNameTaken"));
        element("column.cancel").click();
        assertThat(page.locator("[id='column.choiceChips'] > span")).hasText(new String[]{"Buy", "Return"});
    }

    @Test(description = "A blank choice of a new list column is left out, and one taken away is not added", testName = "31020a2d-c66d-44d0-bdc5-c73b440a5fbc", priority = 11, groups = "UC-013")
    public void aBlankChoiceOfANewListColumnIsLeftOutAndOneTakenAwayIsNotAdded() {
        final @NotNull Page page = onColumns();
        askNew("Kind", "list");
        final @NotNull List<String> choices = List.of("Buy", "", "Return", "Swap");
        for (int at = 0; at < choices.size(); at++) {
            if (at > 0) {
                element("column.choices.add").click();
            }
            element("column.choice." + at + ".name").fill(choices.get(at));
        }
        element("column.choice.3.remove").click();
        assertThat(element("column.choice.3.name")).hasCount(0);
        assertThat(element("column.choice.2.name")).hasValue("Return");
        element("column.save").click();
        popupClosed();
        assertThat(page.locator("[id='column.choiceChips'] > span")).hasText(new String[]{"Buy", "Return"});
    }

    @Test(description = "Whoever does not see the structure finds Items and Columns gray", testName = "a68a2475-45f7-4ec4-9167-8d342a653715", priority = 12, groups = "UC-013")
    public void whoeverDoesNotSeeTheStructureFindsItemsAndColumnsGray() {
        Web.page();
        Web.signIn(People.inAProject());
        Web.current().locator("[id^='projects.card.']").first().click();
        assertThat(element("home.title")).isVisible();
        for (final @NotNull String item : List.of("items", "columns")) {
            assertThat(element("web.item." + item)).hasAttribute("aria-disabled", "true");
        }
    }

    @Test(description = "Whoever does not see the structure gets none of its pages by their addresses, and changes nothing", testName = "0262490e-59a9-4299-bfbd-eb6b50ee7d01",
            priority = 13, groups = "UC-013")
    public void whoeverDoesNotSeeTheStructureGetsNoneOfItsPagesByTheirAddressesAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.atHome(kept, People.in(kept, "seeReports"));
        for (final @NotNull String address : List.of("/tab/columns", "/tab/items", "/popup/column/new", "/popup/structure/item/new",
                "/popup/structure/category/new")) {
            final @NotNull String shown = page.request().get(Web.URL + address).text();
            assertFalse(shown.contains("columns.row.") || shown.contains("Excavation") || shown.contains("column.form")
                    || shown.contains("item.form") || shown.contains("category.form"), address);
        }
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("typed", "on").set("holds", "text").set("name", "Notes"));
        assertEquals(page.request().post(Web.URL + "/column/new/add", typed).status(), 403);
    }

    @Test(description = "The columns page speaks English in English", testName = "6d249cd3-1ea0-4a56-ae92-628dd75e6814", priority = 14, groups = "UC-013")
    public void theColumnsPageSpeaksEnglishInEnglish() {
        final @NotNull Page page = on(Ledger.withNoEntries(), "columns", "columns.title", "en");
        assertThat(element("columns.title")).hasText("Columns");
        assertThat(element("columns.add")).hasText("New column");
        assertThat(element("columns.head.reports")).hasText("In reports");
        assertThat(page.locator("[id^='columns.fixed.']").first()).hasText("Fixed");
        element("columns.add").click();
        assertThat(element("column.holds.supplier")).hasCount(0);
        assertThat(element("column.holds.text")).hasText("Text");
    }

    @Test(description = "A finished project keeps its columns as they are", testName = "b4dbb44b-1bb9-4a31-94e6-79323c4d9370", priority = 15, groups = "UC-013")
    public void aFinishedProjectKeepsItsColumnsAsTheyAre() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.close(kept);
        final @NotNull Page page = Web.on(kept, "columns");
        assertThat(element("columns.add")).isDisabled();
        assertThat(element("columns.table").locator("[draggable=true]")).hasCount(0);
        open(page, "المورد");
        assertThat(element("column.edit")).isDisabled();
        assertThat(element("column.remove")).isDisabled();
    }

    @Test(description = "A column ticked required in its table is asked on Add entry", testName = "ffad070e-c4c4-476d-ba81-16f83d530b38", priority = 16, groups = "UC-013")
    public void aColumnTickedRequiredInItsTableIsAskedOnAddEntry() {
        final @NotNull Page page = onColumns();
        tickInExcavation(page, "الوصف", true);
        addingToExcavation();
        assertThat(element("addEntry.description.label")).hasClass(Pattern.compile("required"));
        element("addEntry.movement.plus.input").check();
        Web.idle();
        element("addEntry.amount").fill("75");
        element("addEntry.send").click();
        assertTrue(Web.refuses("addEntry.description"), "the browser asks for the required description before sending");
        assertThat(element("addEntry.amount")).hasValue("75");
    }

    @Test(description = "A column taken out of the reports leaves the report of the item", testName = "6dcf30a8-42c6-4fbd-bd64-410b9c39e720", priority = 17, groups = "UC-013")
    public void aColumnTakenOutOfTheReportsLeavesTheReportOfTheItem() {
        final @NotNull Page page = on(Ledger.withEntries(List.of(100), List.of()), "expenses", "itemReports.title", "ar");
        final @NotNull Locator printed = page.locator("th[id^='itemReport.rows.']");
        openReport(page);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("المورد"))).hasCount(1);
        Web.openItem("columns");
        open(page, "المورد");
        edit();
        element("column.reports.input").uncheck();
        element("column.save").click();
        popupClosed();
        assertThat(element("column.inReports")).hasText("—");
        Web.openItem("expenses");
        openReport(page);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("الوصف"))).hasCount(1);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("المورد"))).hasCount(0);
    }

    @Test(description = "Add entry asks the columns in their order", testName = "9766b8b9-59e6-4712-ad65-56fc3f38be97", priority = 18, groups = "UC-013")
    public void addEntryAsksTheColumnsInTheirOrder() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.withColumn(kept, "Truck", "text", false);
        Ledger.withColumn(kept, "Driver", "text", false);
        final @NotNull Page page = Web.on(kept, "columns");
        addingToExcavation();
        final @NotNull Locator asked = page.locator("label[id^='addEntry.column.']");
        assertThat(asked).hasText(new String[]{"Truck", "Driver"});
        Web.openItem("columns");
        row(page, "Driver").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page).last()).hasText("Truck");
        Web.idle();
        addingToExcavation();
        assertThat(asked).hasText(new String[]{"Driver", "Truck"});
    }

    @Test(description = "A column added where another was removed takes its name", testName = "7ff07181-94e9-4068-a081-cb25464f98a4", priority = 19, groups = "UC-013")
    public void aColumnAddedWhereAnotherWasRemovedTakesItsName() {
        final @NotNull Page page = onColumns();
        newColumn(page, "Truck", "text");
        removed(page, "Truck");
        newColumn(page, "Truck", "number");
        assertThat(element("columns.kind." + row(page, "Truck").getAttribute("data-id"))).hasText(Words.of("ar", "columns.typeNumber"));
    }

    @Test(description = "A column name with signs is shown as it was typed", testName = "9a17375a-b6c3-409b-bb23-b7c21b02af6d", priority = 20, groups = "UC-013")
    public void aColumnNameWithSignsIsShownAsItWasTyped() {
        final @NotNull Page page = onColumns();
        final @NotNull String signs = "<b>Bold</b> & \"quoted\"";
        newColumn(page, signs, "text");
        assertThat(element("columns.table").locator("b")).hasCount(0);
        tickInExcavation(page, signs, false);
        addingToExcavation();
        assertThat(element("addEntry.form")).containsText(signs);
    }

    @Test(description = "A name is kept without the spaces around it, and taken once so", testName = "1eaf624c-445d-4aeb-b3c2-4c9e59a6b45a", priority = 21, groups = "UC-013")
    public void aNameIsKeptWithoutTheSpacesAroundItAndTakenOnceSo() {
        final @NotNull Page page = onColumns();
        newColumn(page, "  Notes  ", "text");
        edit();
        assertThat(element("column.name")).hasValue("Notes");
        element("column.cancel").click();
        askNew("  المورد  ", "text");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
        assertThat(row(page, "Notes")).isVisible();
    }

    @Test(description = "A column says which tables tick it, and its rename says so first and reaches each of them", testName = "5865107e-ea18-426a-9988-a37648de7511",
            priority = 22, groups = "UC-013")
    public void aColumnSaysWhichTablesTickItAndItsRenameSaysSoFirstAndReachesEachOfThem() {
        final @NotNull Page page = onColumns();
        open(page, "المورد");
        assertThat(element("column.tables")).hasText("Excavation");
        edit();
        assertThat(element("column.usedBy")).hasText(Words.of("ar", "columns.usedBy").replace("{0}", "Excavation"));
        element("column.name").fill("Vendor");
        element("column.save").click();
        popupClosed();
        Web.openItem("items");
        excavationTable(page).click();
        assertThat(inTable(page, "Vendor")).isChecked();
        assertThat(inTable(page, "المورد")).hasCount(0);
    }

    @Test(description = "Removing a value column says how many tables and entries lose it, and removing a fact says the entries keep it",
            testName = "f843a4b8-77ea-4c51-a48f-396f427928c1", priority = 23, groups = "UC-013")
    public void removingAValueColumnSaysHowManyTablesAndEntriesLoseItAndRemovingAFactSaysTheEntriesKeepIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String truck = Ledger.withColumn(kept, "Truck", "text", false);
        Ledger.draftWith(kept, Map.of(truck, "T-1"));
        final @NotNull Page page = Web.on(kept, "columns");
        open(page, "Truck");
        panelAction("column", "column.remove").click();
        assertThat(element("column.removeQuestion.0")).hasText(Words.of("ar", "columns.removeValues").replace("{0}", "Truck").replace("{1}", "1").replace("{2}", "1"));
        element("column.removeConfirm").click();
        popupClosed();
        assertThat(row(page, "Truck")).hasCount(0);
        open(page, "طريقة الدفع");
        panelAction("column", "column.remove").click();
        assertThat(element("column.removeQuestion.0")).hasText(Words.of("ar", "columns.removeFact").replace("{0}", "طريقة الدفع").replace("{1}", "1"));
        element("column.removeCancel").click();
        popupClosed();
    }

    @Test(description = "A fixed column is renamed and moved, and stays fixed and in the reports", testName = "f869fd74-0bbb-472f-b26d-f0689611a4ce", priority = 24, groups = "UC-013")
    public void aFixedColumnIsRenamedAndMovedAndStaysFixedAndInTheReports() {
        final @NotNull Page page = onColumns();
        open(page, "الوصف");
        edit();
        assertThat(element("column.reports.input")).isChecked();
        assertThat(element("column.reports.input")).isDisabled();
        element("column.name").fill("Notes");
        element("column.save").click();
        popupClosed();
        assertThat(row(page, "Notes").locator("[id^='columns.fixed.']")).isVisible();
        final int at = Integer.parseInt(String.valueOf(page.evaluate("() => [...document.querySelectorAll(\"[id^='columns.name.']\")].findIndex(name => name.textContent === 'Notes')")));
        row(page, "Notes").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(names(page).nth(at + 1)).hasText("Notes");
        Web.idle();
        page.reload();
        assertThat(names(page).nth(at + 1)).hasText("Notes");
        assertThat(row(page, "Notes").locator("[id^='columns.reports.']")).hasText("✓");
    }

    @Test(description = "Cancel adds no column", testName = "2836306c-74b4-4db6-8739-f8b847c1ab28", priority = 25, groups = "UC-013")
    public void cancelAddsNoColumn() {
        final @NotNull Page page = onColumns();
        final int count = names(page).count();
        askNew("Truck", "text");
        element("column.cancel").click();
        popupClosed();
        assertThat(names(page)).hasCount(count);
        element("columns.add").click();
        element("column.popupClose").click();
        popupClosed();
        assertThat(names(page)).hasCount(count);
    }

    @Test(description = "Cancel keeps a column whose removal was asked", testName = "b5b8bcd8-20b9-4d87-a002-e9efbaa9880a", priority = 26, groups = "UC-013")
    public void cancelKeepsAColumnWhoseRemovalWasAsked() {
        final @NotNull Page page = onColumns();
        open(page, "المرفق");
        panelAction("column", "column.remove").click();
        element("column.removeCancel").click();
        popupClosed();
        assertThat(row(page, "المرفق")).isVisible();
    }

    @Test(description = "A column dragged keeps its new place", testName = "f1477c33-5e80-4f8f-a3fe-9c0e35f1b062", priority = 27, groups = "UC-013")
    public void aColumnDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onColumns();
        final @NotNull String last = names(page).last().textContent();
        page.locator("tr[id^='columns.row.']").last().dragTo(page.locator("tr[id^='columns.row.']").first(), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(names(page).first()).hasText(last);
        Web.idle();
        page.reload();
        assertThat(names(page).first()).hasText(last);
    }

    @Test(description = "The longest column name is kept whole, one letter more is not typed, and the page stays as wide", testName = "5dbf65e9-5028-499a-b0a5-89f1c262636e",
            priority = 28, groups = "UC-013")
    public void theLongestColumnNameIsKeptWholeOneLetterMoreIsNotTypedAndThePageStaysAsWide() {
        final @NotNull Page page = onColumns();
        final int longest = Integer.parseInt(Limits.of("nameMaxLength"));
        element("columns.add").click();
        element("column.name").pressSequentially("W".repeat(longest + 1));
        assertThat(element("column.name")).hasValue("W".repeat(longest));
        element("column.save").click();
        popupClosed();
        assertThat(row(page, "W".repeat(longest))).isVisible();
        assertTrue((Boolean) page.evaluate("() => document.documentElement.scrollWidth <= window.innerWidth"), "the page scrolls sideways");
    }

    @Test(description = "A name of spaces is refused with its words, for a column and a choice", testName = "3e5d7242-825a-488a-b326-786b9ae5c81a", priority = 29, groups = "UC-013")
    public void aNameOfSpacesIsRefusedWithItsWordsForAColumnAndAChoice() {
        final @NotNull Page page = onColumns();
        askNew("   ", "text");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.invalidName"));
        element("column.cancel").click();
        newList(page, "Kind", List.of("Buy"));
        edit();
        element("column.choice.0.name").fill("   ");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.invalidName"));
    }

    @Test(description = "A column renamed to a taken or an empty name keeps its own, and Cancel changes nothing", testName = "42066d66-c24f-4da5-a360-4afc4d6d5418", priority = 30, groups = "UC-013")
    public void aColumnRenamedToATakenOrAnEmptyNameKeepsItsOwnAndCancelChangesNothing() {
        final @NotNull Page page = onColumns();
        newColumn(page, "Truck", "text");
        edit();
        element("column.name").fill("المورد");
        element("column.save").click();
        assertThat(element("column.form.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
        element("column.name").fill("");
        assertTrue(Web.refuses("column.name"), "an empty name");
        element("column.name").fill("Lorry");
        element("column.cancel").click();
        popupClosed();
        assertThat(row(page, "Truck")).isVisible();
        assertThat(row(page, "Lorry")).hasCount(0);
    }

    @Test(description = "A new list column opens with one empty choice, and a text column with none", testName = "c7d41e0a-5b62-4f3e-9a81-2e6f0b9d4c53", priority = 31, groups = "UC-013")
    public void aNewListColumnOpensWithOneEmptyChoiceAndATextColumnWithNone() {
        final @NotNull Page page = onColumns();
        askNew("Note", "text");
        assertThat(element("column.choice.0.name")).hasCount(0);
        element("column.holds").selectOption("list");
        Web.idle();
        assertThat(element("column.choice.0.name")).hasValue("");
        assertThat(element("column.choice.1.name")).hasCount(0);
        element("column.choice.0.name").fill("Buy");
        element("column.save").click();
        popupClosed();
        assertThat(row(page, "Note")).isVisible();
        assertThat(page.locator("[id='column.choiceChips'] > span")).hasText(new String[]{"Buy"});
    }

    @Test(description = "Escape closes the popup and leaves the details panel, then closes the panel", testName = "8ade6a5e-c709-4a82-8bd7-ea7f6ac14ad4", priority = 32, groups = "UC-012")
    public void escapeClosesThePopupAndLeavesTheDetailsPanelThenClosesThePanel() {
        final @NotNull Page page = onColumns();
        open(page, "المورد");
        edit();
        page.keyboard().press("Escape");
        popupClosed();
        assertThat(element("column.title")).isVisible();
        page.keyboard().press("Escape");
        assertThat(element("column.title")).isHidden();
    }

    @Test(description = "A new toggle is its name and its kind with no action to choose", testName = "b0087fbc-60c0-49f1-b27b-f4a990b4b46c", priority = 33, groups = "UC-013")
    public void aNewToggleIsItsNameAndItsKindWithNoActionToChoose() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "columns");
        askNew("مرتجع", "toggle");
        assertThat(element("column.holds.toggle")).hasText(Words.of("ar", "columns.typeToggle"));
        assertThat(element("column.action")).hasCount(0);
        element("column.save").click();
        popupClosed();
        assertThat(row(page, "مرتجع")).hasCount(1);
        assertEquals(Ledger.columns(kept).getString("find { it.name == 'مرتجع' }.holds"), "toggle");
    }

    @Test(description = "A toggle column is ticked on Add entry", testName = "7e9c8f07-c707-41a1-8633-77fdd291e001", priority = 34, groups = "UC-013")
    public void aToggleColumnIsTickedOnAddEntry() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String key = Ledger.withColumn(kept, "مرتجع", "toggle", true);
        Web.on(kept, "columns");
        addingToExcavation();
        assertThat(element("addEntry.column." + key)).not().isChecked();
        assertThat(element("addEntry.column." + key + ".label")).not().hasClass(Pattern.compile("required"));
        element("addEntry.description").fill("Web return");
        element("addEntry.amount").fill("100");
        element("addEntry.column." + key).check();
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("(100.00)");
    }

    @Test(description = "Removing a column entries count below zero says how many and keeps it", testName = "f1aac57a-0b09-4b05-9f0f-f3c95cae06ed", priority = 35, groups = "UC-013")
    public void removingAColumnEntriesCountBelowZeroSaysHowManyAndKeepsIt() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.draftWith(kept, Map.of(Ledger.withColumn(kept, "مرتجع", "toggle", false), "true"));
        final @NotNull Page page = Web.on(kept, "columns");
        open(page, "مرتجع");
        panelAction("column", "column.remove").click();
        element("column.removeConfirm").click();
        assertThat(element("column.removeForm.refusal")).hasText(Words.of("ar", "columns.minusCounted").replace("{0}", "1"));
        assertThat(row(page, "مرتجع")).hasCount(1);
        assertEquals(Ledger.columns(kept).getString("find { it.name == 'مرتجع' }.holds"), "toggle");
    }

    @Test(description = "Add entry is one column of fields of one width each name above its field and the file where its column stands",
            testName = "8ace3106-baf4-4923-86f9-b018b1fad622", priority = 36, groups = "UC-022")
    public void addEntryIsOneColumnEachNameAboveItsFieldAndTheFileWhereItsColumnStands() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "columns");
        addingToExcavation();
        final @NotNull Locator fields = page.locator("[id='addEntry.form'] > :is(.field, fieldset)");
        final double width = fields.first().boundingBox().width;
        for (final @NotNull Locator field : fields.all()) {
            assertEquals(field.boundingBox().width, width, 1, "every field is the form's one width");
        }
        assertTrue(element("addEntry.amount.label").boundingBox().y + element("addEntry.amount.label").boundingBox().height <= element("addEntry.amount").boundingBox().y,
                "the amount's name stands above it");
        assertThat(fields.nth(1).locator("[id='addEntry.file']")).hasCount(0);
        final @NotNull List<String> ids = Ledger.columns(kept).getList("id");
        final @NotNull String file = Ledger.columns(kept).getString("find { it.holds == 'file' }.id");
        final @NotNull String fileFirst = String.join(",", Stream.concat(Stream.of(file), ids.stream().filter(id -> !id.equals(file))).toList());
        assertEquals(page.request().post(Web.URL + "/column/reorder", RequestOptions.create().setForm(FormData.create().set("ids", fileFirst))).status(), 200);
        addingToExcavation();
        assertThat(fields.nth(1).locator("[id='addEntry.file']")).hasCount(1);
    }

    @Test(description = "The account alone of the fixed columns leaves the reports", testName = "52ff54d6-6f1d-427b-9ed8-ecc3229fce40", priority = 37, groups = "UC-013")
    public void theAccountAloneOfTheFixedColumnsLeavesTheReports() {
        final @NotNull Page page = onColumns();
        for (final @NotNull String fixed : List.of("التاريخ", "الوصف", "المبلغ")) {
            open(page, fixed);
            edit();
            assertThat(element("column.reports.input")).isDisabled();
            page.keyboard().press("Escape");
            popupClosed();
        }
        open(page, "الحساب");
        edit();
        assertThat(element("column.reports.input")).isEnabled();
        element("column.reports.input").uncheck();
        element("column.save").click();
        popupClosed();
        assertThat(element("column.inReports")).hasText("—");
    }

    @Test(description = "Add entry names the file as its column is and asks no file where the table holds none", testName = "9652153b-42e6-46e4-a902-96332e9f1424", priority = 38, groups = "UC-013")
    public void addEntryNamesTheFileAsItsColumnIsAndAsksNoFileWhereTheTableHoldsNone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addContractToExcavation(kept, "Contractor Z", 1000);
        final @NotNull Page page = Web.on(kept, "columns");
        open(page, Ledger.columns(kept).getString("find { it.holds == 'file' }.name"));
        edit();
        element("column.name").fill("Invoice scan");
        element("column.save").click();
        popupClosed();
        addingToExcavation();
        assertThat(element("addEntry.file.label")).hasText("Invoice scan");
        element("addEntry.table").selectOption(new SelectOption().setLabel("Contractor Z (Excavation)"));
        Web.idle();
        assertThat(element("addEntry.file")).hasCount(0);
    }

    @Test(description = "A column there is none of, or an action its address does not fit, is not found", testName = "bffb0cb0-ef82-4db7-8d62-de5370052f63", priority = 39, groups = "UC-013")
    public void aColumnThereIsNoneOfOrAnActionItsAddressDoesNotFitIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String notes = Ledger.withColumn(kept, "Notes", "text", false);
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull String unknown = UUID.randomUUID().toString();
        for (final @NotNull String path : List.of("/details/column/new", "/details/column/" + unknown, "/popup/column/" + unknown)) {
            assertEquals(page.request().get(Web.URL + path).status(), 404, path);
        }
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("typed", "on").set("holds", "text").set("name", "Remarks"));
        for (final @NotNull String path : List.of("/column/" + unknown + "/edit", "/column/new/edit", "/column/" + notes + "/add", "/column/abc/choices/reorder")) {
            assertEquals(page.request().post(Web.URL + path, typed).status(), 404, path);
        }
        assertFalse(Ledger.columns(kept).getList("name").contains("Remarks"));
    }
}
