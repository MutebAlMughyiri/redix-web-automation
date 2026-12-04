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
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Column sets and Lists (redix-api #193, UC-041), on a new manager's project whose items point at the sets Purchases and Payments. */
public class ColumnSetsAndListsTest {
    /** The movement type of every set of projectfiles/tables.json. */
    private static final @NotNull String MOVEMENT = "نوع الحركة";

    /** The page the side menu's item opens, whose title is title, for kept's manager. */
    private static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull String title) {
        return on(kept, item, title, "ar");
    }

    /** The page the side menu's item opens, whose title is title, for kept's manager, in language. */
    private static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull String title, final @NotNull String language) {
        final @NotNull Page page = Web.page(language);
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem(item);
        assertThat(element(title)).isVisible();
        return page;
    }

    /** Column sets of a new manager's project. */
    private static @NotNull Page onSets() {
        return on(Ledger.withEntries(List.of(), List.of()), "columnSets", "columnSets.title");
    }

    /** Lists of a new manager's project, whose one list is Kind. */
    private static @NotNull Page onLists() {
        return on(Ledger.withEntries(List.of(), List.of()), "lists", "lists.title");
    }

    /** The row named name of the list whose ids start with kind. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String kind, final @NotNull String name) {
        return page.locator("tr[id^='" + kind + ".row.']").filter(new Locator.FilterOptions().setHas(page.locator("[id^='" + kind + ".name.']",
                new Page.LocatorOptions().setHasText(name))));
    }

    /** The columns of the set named set, opened from its panel. */
    private static void onColumns(final @NotNull Page page, final @NotNull String set) {
        row(page, "columnSets", set).click();
        assertThat(element("columnSets.panel.title")).hasText(set);
        element("columnSets.open").click();
        assertThat(element("columns.title")).containsText(set);
    }

    /** The columns of a new set named name, with its fixed columns alone. */
    private static void onNewSet(final @NotNull Page page, final @NotNull String name) {
        element("columnSets.add").click();
        element("columnSets.form.name").fill(name);
        element("columnSets.save").click();
        assertThat(element("columnSets.panel.title")).hasText(name);
        onColumns(page, name);
    }

    /** The names of the list whose ids start with kind, in order. */
    private static @NotNull Locator names(final @NotNull Page page, final @NotNull String kind) {
        return page.locator("[id^='" + kind + ".name.']");
    }

    /** Add entry, asking for the table named table. */
    private static void addingTo(final @NotNull String table) {
        element("web.item.entries").click();
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel(table));
        Web.idle();
    }

    /** The report of Excavation, opened from the expenses. */
    private static void openReport(final @NotNull Page page) {
        page.locator("tr[id^='itemReports.category.'][id$='.body']").click();
        page.locator("tr[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
        page.locator("tr[id^='itemReport.table.']").first().click();
    }

    /** The choices of the list named list, opened from its panel. */
    private static void onChoices(final @NotNull Page page, final @NotNull String list) {
        row(page, "lists", list).click();
        assertThat(element("lists.panel.title")).hasText(list);
        element("lists.open").click();
        assertThat(element("choices.title")).containsText(list);
    }

    /** Adds a column named name of the value holds, its name alone asked; its row shows it. */
    private static void newColumn(final @NotNull Page page, final @NotNull String name, final @NotNull String holds) {
        element("columns.add." + holds).click();
        element("columns.newName").fill(name);
        element("columns.addSave").click();
        assertThat(row(page, "columns", name)).isVisible();
    }

    /** The button that adds a column of the project's list named list. */
    private static @NotNull Locator listButton(final @NotNull Page page, final @NotNull String list) {
        return page.locator("button[id^='columns.add.']").filter(new Locator.FilterOptions().setHasText(list));
    }

    /** The part of the column named name whose id starts with columns and part: its ✕, or one of its switches. */
    private static @NotNull Locator partOf(final @NotNull Page page, final @NotNull String name, final @NotNull String part) {
        return row(page, "columns", name).locator("[id^='columns." + part + ".']");
    }

    /** Deletes the column named name, asked first. */
    private static void deleted(final @NotNull Page page, final @NotNull String name) {
        partOf(page, name, "delete").click();
        assertThat(element("column.deleteQuestion.0")).containsText(name);
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", name)).hasCount(0);
    }

    /** Adds the list named name with choices, typed in New list; its panel shows it. */
    private static void newList(final @NotNull String name, final @NotNull List<String> choices) {
        element("lists.add").click();
        newListTyped(name, choices);
    }

    /** Types name and choices in the New list that is open, and saves it; its panel shows it. */
    private static void newListTyped(final @NotNull String name, final @NotNull List<String> choices) {
        element("lists.form.name").fill(name);
        for (int at = 0; at < choices.size(); at++) {
            element("lists.form.choice." + at).fill(choices.get(at));
        }
        element("lists.save").click();
        assertThat(element("lists.panel.title")).hasText(name);
    }

    @Test(description = "A column is added to a set, renamed, and deleted, asked first", testName = "b510a86c-7785-4fb5-8dc2-142493b7383c", priority = 1)
    public void aColumnIsAddedToASetRenamedAndDeletedAskedFirst() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        assertThat(element("columns.usedBy")).hasText(Words.of("ar", "columns.usedBy").replace("{0}", "1"));
        newColumn(page, "Notes", "text");
        assertThat(partOf(page, "Notes", "details")).hasText(Words.of("ar", "columns.typeText"));
        partOf(page, "Notes", "name").click();
        element("columns.name").fill("Remarks");
        element("columns.nameSave").click();
        assertThat(row(page, "columns", "Notes")).hasCount(0);
        partOf(page, "Remarks", "delete").click();
        assertThat(element("column.deleteQuestion.0")).hasText(Words.of("ar", "columns.removeValues").replace("{0}", "Remarks").replace("{1}", "1").replace("{2}", "0"));
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Remarks")).hasCount(0);
    }

    @Test(description = "Every column but the four fixed ones may be deleted", testName = "d190df12-0ada-4923-a19a-22da569f1efc", priority = 2)
    public void everyColumnButTheFourFixedOnesMayBeDeleted() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        for (final @NotNull String fixed : List.of("Date", MOVEMENT, "Account", "Amount")) {
            assertThat(partOf(page, fixed, "chip")).hasText(Words.of("ar", "columns.fixed"));
            for (final @NotNull String part : List.of("delete", "required", "reports")) {
                assertThat(partOf(page, fixed, part)).hasCount(0);
            }
        }
        for (final @NotNull String removed : List.of("Description", "Supplier", "Method", "Invoice")) {
            deleted(page, removed);
        }
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(4);
    }

    @Test(description = "What a set holds already is gray, and offered again once its column is deleted", testName = "eb4ac2c1-8f84-4a2e-bcba-0901d4849fd9", priority = 3)
    public void whatASetHoldsAlreadyIsGrayAndOfferedAgainOnceItsColumnIsDeleted() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        assertThat(element("columns.add.supplier")).isDisabled();
        assertThat(element("columns.add.supplier")).hasAttribute("title", Words.of("ar", "columns.holdsTaken"));
        assertThat(element("columns.add.text")).isEnabled();
        deleted(page, "Supplier");
        element("columns.add.supplier").click();
        assertThat(row(page, "columns", Words.of("ar", "columns.nameSupplier"))).isVisible();
        assertThat(element("columns.add.supplier")).isDisabled();
    }

    @Test(description = "A column that is not asked is not on Add entry", testName = "ae1e5b85-5a23-47e2-95ea-cf69fc1e5ed4", priority = 4)
    public void aColumnThatIsNotAskedIsNotOnAddEntry() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        deleted(page, "Supplier");
        newColumn(page, "Truck", "text");
        element("web.item.entries").click();
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("addEntry.form")).containsText("Truck");
        assertThat(element("addEntry.supplier")).hasCount(0);
        assertThat(element("addEntry.description")).isVisible();
    }

    @Test(description = "The columns move with Alt and the arrows and keep their places", testName = "b0744790-43d5-40ac-8b13-d1cb6a9fd396", priority = 5)
    public void theColumnsMoveWithAltAndTheArrowsAndKeepTheirPlaces() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        row(page, "columns", "Description").focus();
        page.keyboard().press("Alt+ArrowDown");
        assertThat(page.locator("tr[id^='columns.row.']").first()).containsText("Supplier");
        Web.idle();
        page.reload();
        assertThat(page.locator("tr[id^='columns.row.']").first()).containsText("Supplier");
    }

    @Test(description = "A column name is required, its longest the APIs, and taken once in a set", testName = "33435ae1-ba67-4070-aaa7-4908c7b8a76e", priority = 6)
    public void aColumnNameIsRequiredItsLongestTheApisAndTakenOnceInASet() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.text").click();
        assertThat(element("columns.newName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("columns.newName"), "an empty name");
        element("columns.newName").fill("Invoice");
        assertFalse(Web.refuses("columns.newName"), "a name");
        element("columns.addSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
        assertThat(element("columns.newName")).hasValue("Invoice");
    }

    @Test(description = "A set is added, renamed, opened and deleted while no item uses it", testName = "a869a929-105e-4f89-8fcd-12fda65cbc31", priority = 7)
    public void aSetIsAddedRenamedOpenedAndDeletedWhileNoItemUsesIt() {
        final @NotNull Page page = onSets();
        element("columnSets.add").click();
        assertTrue(Web.refuses("columnSets.form.name"), "an empty name");
        assertThat(element("columnSets.form.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        element("columnSets.form.name").fill("Visits");
        element("columnSets.save").click();
        assertThat(element("columnSets.panel.title")).hasText("Visits");
        panelAction("columnSets.panel", "columnSets.rename").click();
        element("columnSets.form.name").fill("Site visits");
        element("columnSets.save").click();
        assertThat(element("columnSets.panel.title")).hasText("Site visits");
        assertThat(row(page, "columnSets", "Site visits")).isVisible();
        onColumns(page, "Site visits");
        assertThat(page.locator("tr[id^='columns.row.'] [id^='columns.chip.']")).hasCount(4);
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(4);
        Web.openItem("columnSets");
        row(page, "columnSets", "Site visits").click();
        assertThat(element("columnSets.panel.title")).hasText("Site visits");
        panelAction("columnSets.panel", "columnSets.delete").click();
        element("columnSets.deleteConfirm").click();
        assertThat(row(page, "columnSets", "Site visits")).hasCount(0);
        row(page, "columnSets", "Purchases").click();
        assertThat(element("columnSets.panel.title")).hasText("Purchases");
        panelAction("columnSets.panel", "columnSets.delete").click();
        element("columnSets.deleteConfirm").click();
        assertThat(element("columnSets.panel.refusal")).hasText(Words.of("ar", "columnSets.setInUse"));
        assertThat(row(page, "columnSets", "Purchases")).isVisible();
    }

    @Test(description = "A set name is taken once in a project", testName = "79edc691-0f44-4240-85e3-337fb98fa994", priority = 8)
    public void aSetNameIsTakenOnceInAProject() {
        onSets();
        element("columnSets.add").click();
        element("columnSets.form.name").fill("Payments");
        element("columnSets.save").click();
        assertThat(element("columnSets.form.refusal")).hasText(Words.of("ar", "columnSets.setNameTaken"));
    }

    @Test(description = "A list is added with its choices, as many as it needs, and a choice is renamed", testName = "03c4b934-bbc4-4759-9d72-d81a2663c74a", priority = 9)
    public void aListIsAddedWithItsChoicesAsManyAsItNeedsAndAChoiceIsRenamed() {
        final @NotNull Page page = onLists();
        element("lists.add").click();
        assertTrue(Web.refuses("lists.form.name"), "an empty name");
        element("lists.form.another").click();
        assertThat(element("lists.form.choice.2")).isVisible();
        newListTyped("Floor", List.of("Ground", "First", "Roof"));
        onChoices(page, "Floor");
        assertThat(page.locator("tr[id^='choices.row.']")).hasCount(3);
        row(page, "choices", "Roof").click();
        assertThat(element("choice.line")).hasText("");
        panelAction("choice", "choices.edit").click();
        element("choice.name").fill("Top");
        element("choice.save").click();
        assertThat(element("choice.title")).hasText("Top");
        assertThat(row(page, "choices", "Top")).isVisible();
    }

    @Test(description = "A column takes its choices from a list, and a stopped choice is not offered", testName = "f3a30f19-9208-4b55-b458-7dee5ef8134c", priority = 10)
    public void aColumnTakesItsChoicesFromAListAndAStoppedChoiceIsNotOffered() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        listButton(page, "Kind").click();
        assertThat(row(page, "columns", "Kind")).isVisible();
        assertThat(listButton(page, "Kind")).isDisabled();
        Web.openItem("lists");
        onChoices(page, "Kind");
        row(page, "choices", "Return").click();
        assertThat(element("choice.title")).hasText("Return");
        panelAction("choice", "choices.stop").click();
        assertThat(element("choice.line")).containsText(Words.of("ar", "lists.stopped"));
        element("web.item.entries").click();
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(page.locator("option[id^='addEntry.columnOption.']")).hasText(new String[]{"Buy"});
        Web.openItem("lists");
        onChoices(page, "Kind");
        row(page, "choices", "Return").click();
        panelAction("choice", "choices.offer").click();
        assertThat(element("choice.line")).not().containsText(Words.of("ar", "lists.stopped"));
    }

    @Test(description = "A list a column uses is not deleted, and one nothing uses is", testName = "47aa977a-e8d7-4c74-a39d-8e9bb4c0b7ba", priority = 11)
    public void aListAColumnUsesIsNotDeletedAndOneNothingUsesIs() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        listButton(page, "Kind").click();
        assertThat(row(page, "columns", "Kind")).isVisible();
        Web.openItem("lists");
        newList("Unused", List.of());
        panelAction("lists.panel", "lists.delete").click();
        element("lists.deleteConfirm").click();
        assertThat(row(page, "lists", "Unused")).hasCount(0);
        row(page, "lists", "Kind").click();
        assertThat(element("lists.panel.title")).hasText("Kind");
        panelAction("lists.panel", "lists.delete").click();
        element("lists.deleteConfirm").click();
        assertThat(element("lists.panel.refusal")).hasText(Words.of("ar", "lists.listInUse"));
    }

    @Test(description = "A list is made with its choices where its column is added, or nothing is", testName = "86eb71b1-fa9e-4aa0-a851-668b56b9f818", priority = 12)
    public void aListIsMadeWithItsChoicesWhereItsColumnIsAddedOrNothingIs() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.list").click();
        assertThat(element("columns.list.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("columns.list.name"), "an empty name");
        element("columns.list.name").fill("Floor");
        element("columns.list.choice.0").fill("Ground");
        element("columns.list.choice.1").fill("Ground");
        element("columns.listSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "lists.choiceNameTaken"));
        assertThat(element("columns.list.choice.1")).hasValue("Ground");
        assertThat(listButton(page, "Floor")).hasCount(0);
        element("columns.list.choice.1").fill("First");
        element("columns.listSave").click();
        assertThat(row(page, "columns", "Floor")).isVisible();
        assertThat(listButton(page, "Floor")).isDisabled();
        Web.openItem("lists");
        onChoices(page, "Floor");
        assertThat(page.locator("tr[id^='choices.row.']")).hasCount(2);
    }

    @Test(description = "A choice name is required, its longest the APIs, and taken once in a list", testName = "300af65b-3dae-481d-9e15-0282e78f1521", priority = 13)
    public void aChoiceNameIsRequiredItsLongestTheApisAndTakenOnceInAList() {
        final @NotNull Page page = onLists();
        onChoices(page, "Kind");
        element("choices.add").click();
        assertThat(element("choice.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("choice.name"), "an empty name");
        element("choice.name").fill("Buy");
        assertFalse(Web.refuses("choice.name"), "a name");
        element("choice.save").click();
        assertThat(element("choice.refusal")).hasText(Words.of("ar", "lists.choiceNameTaken"));
    }

    @Test(description = "Whoever may not shape the structure does not see it", testName = "a68a2475-45f7-4ec4-9167-8d342a653715", priority = 14)
    public void whoeverMayNotShapeTheStructureDoesNotSeeIt() {
        Web.page();
        Web.signIn(People.inAProject());
        Web.current().locator("[id^='projects.card.']").first().click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("web.item.columnSets")).hasCount(0);
        assertThat(element("web.item.lists")).hasCount(0);
    }

    @Test(description = "Required and In reports change with one tap, and the printed table follows", testName = "deffc09e-abf4-5b2f-b715-3c004e2ab96f", priority = 15)
    public void requiredAndInReportsChangeWithOneTapAndThePrintedTableFollows() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        assertThat(element("columns.printedHead")).containsText("Supplier");
        assertThat(element("columns.printedRow.plus")).containsText("100.00");
        assertThat(element("columns.printedRow.minus")).containsText("(100.00)");
        partOf(page, "Supplier", "reports").locator("input").uncheck();
        assertThat(element("columns.printedHead")).not().containsText("Supplier");
        partOf(page, "Description", "required").locator("input").check();
        Web.idle();
        page.reload();
        assertThat(partOf(page, "Supplier", "reports").locator("input")).not().isChecked();
        assertThat(partOf(page, "Description", "required").locator("input")).isChecked();
        assertThat(row(page, "columns", "Description")).isVisible();
    }

    @Test(description = "A new column goes before the amount", testName = "33cbac07-631a-54b6-88ab-2f7b5ca86c83", priority = 16)
    public void aNewColumnGoesBeforeTheAmount() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        newColumn(page, "Weight", "number");
        final @NotNull Locator rows = page.locator("tr[id^='columns.row.']");
        assertThat(rows.last()).containsText("Amount");
        assertThat(rows.nth(7)).containsText("Weight");
    }

    @Test(description = "Each part of the entry is added with one tap, its name ready", testName = "43b513d0-d8ad-4683-99a5-c7660be8206d", priority = 17)
    public void eachPartOfTheEntryIsAddedWithOneTapItsNameReady() {
        final @NotNull Page page = onSets();
        onNewSet(page, "Visits");
        final @NotNull List<String> parts = List.of("description", "supplier", "paymentMethod", "file", "agreement");
        final @NotNull List<String> names = Stream.of("columns.typeDescription", "columns.nameSupplier", "columns.namePaymentMethod", "columns.nameFile", "columns.typeAgreement")
                .map(key -> Words.of("ar", key)).toList();
        for (int k = 0; k < parts.size(); k++) {
            element("columns.add." + parts.get(k)).click();
            assertThat(row(page, "columns", names.get(k))).isVisible();
            assertThat(element("columns.add." + parts.get(k))).isDisabled();
        }
        assertThat(names(page, "columns")).hasText(new String[]{"التاريخ", MOVEMENT, "الحساب", names.get(0), names.get(1), names.get(2), names.get(3), names.get(4), "المبلغ"});
    }

    @Test(description = "Each value is added by its name alone, and its row says what it holds", testName = "92f9325e-d3b6-484f-b0c9-6cb7f6296ccc", priority = 18)
    public void eachValueIsAddedByItsNameAloneAndItsRowSaysWhatItHolds() {
        final @NotNull Page page = onSets();
        onNewSet(page, "Visits");
        for (final @NotNull String holds : List.of("text", "number", "money", "date")) {
            newColumn(page, "Value " + holds, holds);
            assertThat(partOf(page, "Value " + holds, "details")).hasText(Words.of("ar", "columns.type" + holds.substring(0, 1).toUpperCase() + holds.substring(1)));
        }
        assertThat(names(page, "columns")).hasCount(8);
    }

    @Test(description = "A name of spaces is refused with its words, for a column, a set, a list and a choice", testName = "3e5d7242-825a-488a-b326-786b9ae5c81a", priority = 19)
    public void aNameOfSpacesIsRefusedWithItsWordsForAColumnASetAListAndAChoice() {
        final @NotNull Page page = onSets();
        element("columnSets.add").click();
        element("columnSets.form.name").fill("   ");
        element("columnSets.save").click();
        assertThat(element("columnSets.form.refusal")).hasText(Words.of("ar", "columnSets.invalidName"));
        onColumns(page, "Purchases");
        element("columns.add.text").click();
        element("columns.newName").fill("   ");
        element("columns.addSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "columns.invalidName"));
        assertThat(names(page, "columns")).hasCount(8);
        Web.openItem("lists");
        element("lists.add").click();
        element("lists.form.name").fill("   ");
        element("lists.save").click();
        assertThat(element("lists.form.refusal")).hasText(Words.of("ar", "lists.invalidName"));
        onChoices(page, "Kind");
        element("choices.add").click();
        element("choice.name").fill("   ");
        element("choice.save").click();
        assertThat(element("choice.refusal")).hasText(Words.of("ar", "lists.invalidName"));
        assertThat(names(page, "choices")).hasCount(2);
    }

    @Test(description = "Cancel adds no column and no list", testName = "2836306c-74b4-4db6-8739-f8b847c1ab28", priority = 20)
    public void cancelAddsNoColumnAndNoList() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.money").click();
        element("columns.newName").fill("Tax");
        element("columns.addCancel").click();
        assertThat(element("columns.newName")).hasCount(0);
        element("columns.add.list").click();
        element("columns.list.name").fill("Floor");
        element("columns.listCancel").click();
        assertThat(element("columns.list.name")).hasCount(0);
        assertThat(names(page, "columns")).hasCount(8);
        assertThat(listButton(page, "Floor")).hasCount(0);
    }

    @Test(description = "A column renamed to a taken or an empty name keeps its own, and Cancel changes nothing", testName = "42066d66-c24f-4da5-a360-4afc4d6d5418", priority = 21)
    public void aColumnRenamedToATakenOrAnEmptyNameKeepsItsOwnAndCancelChangesNothing() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        partOf(page, "Supplier", "name").click();
        element("columns.name").fill("Invoice");
        element("columns.nameSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
        assertThat(row(page, "columns", "Supplier")).isVisible();
        partOf(page, "Supplier", "name").click();
        assertThat(element("columns.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        element("columns.name").fill("");
        assertTrue(Web.refuses("columns.name"), "an empty name");
        element("columns.nameCancel").click();
        assertThat(element("columns.name")).hasCount(0);
        assertThat(row(page, "columns", "Supplier")).isVisible();
    }

    @Test(description = "A fixed column is renamed and moved, and stays fixed", testName = "f869fd74-0bbb-472f-b26d-f0689611a4ce", priority = 22)
    public void aFixedColumnIsRenamedAndMovedAndStaysFixed() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        partOf(page, "Amount", "name").click();
        element("columns.name").fill("Total paid");
        element("columns.nameSave").click();
        assertThat(partOf(page, "Total paid", "chip")).hasText(Words.of("ar", "columns.fixed"));
        row(page, "columns", "Date").focus();
        page.keyboard().press("Alt+ArrowUp");
        final @NotNull String[] moved = {"Description", "Date", "Supplier", MOVEMENT, "Account", "Method", "Invoice", "Total paid"};
        assertThat(names(page, "columns")).hasText(moved);
        Web.idle();
        page.reload();
        assertThat(names(page, "columns")).hasText(moved);
        assertThat(partOf(page, "Date", "delete")).hasCount(0);
        assertThat(partOf(page, "Total paid", "reports")).hasCount(0);
    }

    @Test(description = "A new column goes last when the amount is not last", testName = "a1a2fa77-9780-49d9-a324-c6ef3cdca6e7", priority = 23)
    public void aNewColumnGoesLastWhenTheAmountIsNotLast() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        row(page, "columns", "Amount").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page, "columns").last()).hasText("Invoice");
        Web.idle();
        newColumn(page, "Notes", "text");
        assertThat(names(page, "columns").last()).hasText("Notes");
    }

    @Test(description = "A column dragged keeps its new place", testName = "f1477c33-5e80-4f8f-a3fe-9c0e35f1b062", priority = 24)
    public void aColumnDraggedKeepsItsNewPlace() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        row(page, "columns", "Supplier").dragTo(row(page, "columns", "Description"), new Locator.DragToOptions().setTargetPosition(10, 2));
        assertThat(names(page, "columns").first()).hasText("Supplier");
        Web.idle();
        page.reload();
        assertThat(names(page, "columns").first()).hasText("Supplier");
    }

    @Test(description = "Cancel keeps a column whose deletion was asked", testName = "b5b8bcd8-20b9-4d87-a002-e9efbaa9880a", priority = 25)
    public void cancelKeepsAColumnWhoseDeletionWasAsked() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        partOf(page, "Supplier", "delete").click();
        assertThat(element("column.deleteQuestion.0")).containsText("Supplier");
        element("column.deleteCancel").click();
        assertThat(element("column.deleteQuestion.0")).hasCount(0);
        assertThat(row(page, "columns", "Supplier")).isVisible();
    }

    @Test(description = "Deleting a part of the entry leaves it on the entries recorded", testName = "a1e43f1f-acca-463e-b50c-2ed7f881eea1", priority = 26)
    public void deletingAPartOfTheEntryLeavesItOnTheEntriesRecorded() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = on(kept, "columnSets", "columnSets.title");
        onColumns(page, "Purchases");
        partOf(page, "Description", "delete").click();
        assertThat(element("column.deleteQuestion.0")).hasText(Words.of("ar", "columns.removeFact").replace("{0}", "Description").replace("{1}", "1"));
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Description")).hasCount(0);
        element("web.item.entries").click();
        element("entries.row." + kept.entryIds().getFirst()).click();
        assertThat(element("entry.description")).hasText("Payment 1");
    }

    @Test(description = "Deleting a value says how many tables and entries lose it", testName = "f843a4b8-77ea-4c51-a48f-396f427928c1", priority = 27)
    public void deletingAValueSaysHowManyTablesAndEntriesLoseIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addTable(kept, "Plumbing", "Purchases");
        final @NotNull Page page = on(kept, "columnSets", "columnSets.title");
        onColumns(page, "Purchases");
        newColumn(page, "Truck", "text");
        addingTo("Excavation");
        page.locator("input[id^='addEntry.column.']").fill("Plate 12");
        element("addEntry.movement.plus.input").check();
        Web.idle();
        element("addEntry.amount").fill("75");
        element("addEntry.draft").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.saved"));
        Web.openItem("columnSets");
        onColumns(page, "Purchases");
        partOf(page, "Truck", "delete").click();
        assertThat(element("column.deleteQuestion.0")).hasText(Words.of("ar", "columns.removeValues").replace("{0}", "Truck").replace("{1}", "2").replace("{2}", "1"));
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Truck")).hasCount(0);
        element("web.item.entries").click();
        assertThat(page.locator("tr[id^='entries.row.']").first()).containsText("75.00");
    }

    @Test(description = "The page says how many tables use the set, and a change reaches each of them", testName = "5865107e-ea18-426a-9988-a37648de7511", priority = 28)
    public void thePageSaysHowManyTablesUseTheSetAndAChangeReachesEachOfThem() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Ledger.addTable(kept, "Plumbing", "Purchases");
        final @NotNull Page page = on(kept, "columnSets", "columnSets.title");
        onColumns(page, "Purchases");
        assertThat(element("columns.usedBy")).hasText(Words.of("ar", "columns.usedBy").replace("{0}", "2"));
        newColumn(page, "Truck", "text");
        for (final @NotNull String asked : List.of("Excavation", "Plumbing")) {
            addingTo(asked);
            assertThat(element("addEntry.form")).containsText("Truck");
        }
        Web.openItem("columnSets");
        onNewSet(page, "Visits");
        assertThat(element("columns.usedBy")).hasCount(0);
    }

    @Test(description = "The printed table follows the columns, its amount always last", testName = "1ce71f26-5c95-4787-8a38-1046bbbccd98", priority = 29)
    public void thePrintedTableFollowsTheColumnsItsAmountAlwaysLast() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        final @NotNull Locator printed = page.locator("th[id^='columns.printedHead.']");
        assertThat(printed).hasText(new String[]{"Description", "Supplier", "Date", MOVEMENT, "Account", "Method", "Invoice", "Amount"});
        assertThat(element("columns.printedRow.plus")).containsText(Words.of("ar", "movement.plus"));
        assertThat(element("columns.printedRow.minus")).containsText(Words.of("ar", "movement.minus"));
        row(page, "columns", "Amount").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page, "columns").last()).hasText("Invoice");
        Web.idle();
        assertThat(printed.last()).hasText("Amount");
        partOf(page, "Method", "reports").locator("input").uncheck();
        assertThat(printed).hasText(new String[]{"Description", "Supplier", "Date", MOVEMENT, "Account", "Invoice", "Amount"});
    }

    @Test(description = "A new set starts with the four fixed columns alone", testName = "8e4cf8a5-663b-4248-a852-1170ef4e7446", priority = 30)
    public void aNewSetStartsWithTheFourFixedColumnsAlone() {
        final @NotNull Page page = onSets();
        onNewSet(page, "Visits");
        assertThat(names(page, "columns")).hasText(new String[]{"التاريخ", MOVEMENT, "الحساب", "المبلغ"});
    }

    @Test(description = "A set renamed to a taken name keeps its own, and Cancel keeps one whose deletion was asked", testName = "83b83f3d-62d8-4334-ba92-14a689bf64db", priority = 31)
    public void aSetRenamedToATakenNameKeepsItsOwnAndCancelKeepsOneWhoseDeletionWasAsked() {
        final @NotNull Page page = onSets();
        row(page, "columnSets", "Purchases").click();
        assertThat(element("columnSets.panel.title")).hasText("Purchases");
        panelAction("columnSets.panel", "columnSets.rename").click();
        element("columnSets.form.name").fill("Payments");
        element("columnSets.save").click();
        assertThat(element("columnSets.form.refusal")).hasText(Words.of("ar", "columnSets.setNameTaken"));
        assertThat(row(page, "columnSets", "Purchases")).isVisible();
        row(page, "columnSets", "Purchases").click();
        panelAction("columnSets.panel", "columnSets.delete").click();
        element("columnSets.deleteCancel").click();
        assertThat(element("columnSets.deleteConfirm")).hasCount(0);
        assertThat(row(page, "columnSets", "Purchases")).isVisible();
    }

    @Test(description = "A set is deleted once no table uses it", testName = "a09ac194-1851-40c3-a8f7-cd38b4cc1c14", priority = 32)
    public void aSetIsDeletedOnceNoTableUsesIt() {
        final @NotNull Page page = onSets();
        row(page, "columnSets", "Payments").click();
        assertThat(element("columnSets.line")).hasText(Words.of("ar", "columnSets.counts").replace("{0}", "8").replace("{1}", "0"));
        panelAction("columnSets.panel", "columnSets.delete").click();
        element("columnSets.deleteConfirm").click();
        assertThat(row(page, "columnSets", "Payments")).hasCount(0);
        row(page, "columnSets", "Purchases").click();
        assertThat(element("columnSets.line")).hasText(Words.of("ar", "columnSets.counts").replace("{0}", "8").replace("{1}", "1"));
        Web.openItem("categories");
        page.locator("tr[id^='categories.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).click();
        panelAction("item", "categories.tables").click();
        page.locator("tr[id^='tables.row.']").first().click();
        panelAction("table", "tables.delete").click();
        element("table.deleteConfirm").click();
        assertThat(page.locator("tr[id^='tables.row.']")).hasCount(0);
        Web.openItem("columnSets");
        row(page, "columnSets", "Purchases").click();
        panelAction("columnSets.panel", "columnSets.delete").click();
        element("columnSets.deleteConfirm").click();
        assertThat(row(page, "columnSets", "Purchases")).hasCount(0);
    }

    @Test(description = "A list name is taken once in a project, and what was typed stays", testName = "997940f4-313f-49d2-abc6-1d1ba68bdca8", priority = 33)
    public void aListNameIsTakenOnceInAProjectAndWhatWasTypedStays() {
        final @NotNull Page page = onLists();
        element("lists.add").click();
        element("lists.form.name").fill("Kind");
        element("lists.form.choice.0").fill("Ground");
        element("lists.save").click();
        assertThat(element("lists.form.refusal")).hasText(Words.of("ar", "lists.listNameTaken"));
        assertThat(element("lists.form.choice.0")).hasValue("Ground");
        newListTyped("Floor", List.of("Ground"));
        panelAction("lists.panel", "lists.rename").click();
        element("lists.form.name").fill("Kind");
        element("lists.save").click();
        assertThat(element("lists.form.refusal")).hasText(Words.of("ar", "lists.listNameTaken"));
        assertThat(names(page, "lists")).hasText(new String[]{"Kind", "Floor"});
    }

    @Test(description = "A list made where its column is added is refused for a name a list or a column has, and nothing is kept", testName = "424c9cef-a2f8-481c-badb-3fef443967a5", priority = 34)
    public void aListMadeWhereItsColumnIsAddedIsRefusedForANameAListOrAColumnHasAndNothingIsKept() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.list").click();
        element("columns.list.name").fill("Kind");
        element("columns.listSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "lists.listNameTaken"));
        element("columns.list.name").fill("Invoice");
        element("columns.list.choice.0").fill("Yes");
        element("columns.listSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "lists.columnNameTaken"));
        assertThat(element("columns.list.choice.0")).hasValue("Yes");
        assertThat(names(page, "columns")).hasCount(8);
        Web.openItem("lists");
        assertThat(element("lists.title")).isVisible();
        assertThat(names(page, "lists")).hasText(new String[]{"Kind"});
    }

    @Test(description = "A blank choice of a new list is left out", testName = "31020a2d-c66d-44d0-bdc5-c73b440a5fbc", priority = 35)
    public void aBlankChoiceOfANewListIsLeftOut() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.list").click();
        element("columns.list.name").fill("Floor");
        element("columns.list.choice.0").fill("Ground");
        element("columns.list.another").click();
        element("columns.list.choice.2").fill("Roof");
        element("columns.listSave").click();
        assertThat(row(page, "columns", "Floor")).isVisible();
        Web.openItem("lists");
        onChoices(page, "Floor");
        assertThat(names(page, "choices")).hasText(new String[]{"Ground", "Roof"});
    }

    @Test(description = "Add entry offers the choices in the order they are moved to, a renamed one by its new name", testName = "b7a50da8-127f-48bd-aa94-62ac5c5f632d", priority = 36)
    public void addEntryOffersTheChoicesInTheOrderTheyAreMovedToARenamedOneByItsNewName() {
        final @NotNull Page page = onLists();
        onChoices(page, "Kind");
        row(page, "choices", "Return").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page, "choices")).hasText(new String[]{"Return", "Buy"});
        Web.idle();
        row(page, "choices", "Buy").click();
        panelAction("choice", "choices.edit").click();
        element("choice.name").fill("Purchase");
        element("choice.save").click();
        assertThat(element("choice.title")).hasText("Purchase");
        Web.openItem("columnSets");
        onColumns(page, "Purchases");
        listButton(page, "Kind").click();
        assertThat(row(page, "columns", "Kind")).isVisible();
        addingTo("Excavation");
        assertThat(page.locator("option[id^='addEntry.columnOption.']")).hasText(new String[]{"Return", "Purchase"});
    }

    @Test(description = "A choice renamed to a taken name keeps its own", testName = "70cb50ff-ef42-4c39-9ad8-734363f4c8e3", priority = 37)
    public void aChoiceRenamedToATakenNameKeepsItsOwn() {
        final @NotNull Page page = onLists();
        onChoices(page, "Kind");
        row(page, "choices", "Return").click();
        panelAction("choice", "choices.edit").click();
        element("choice.name").fill("Buy");
        element("choice.save").click();
        assertThat(element("choice.refusal")).hasText(Words.of("ar", "lists.choiceNameTaken"));
        assertThat(names(page, "choices")).hasText(new String[]{"Buy", "Return"});
    }

    @Test(description = "The longest column name is kept whole, one letter more is not typed, and the page stays as wide", testName = "5dbf65e9-5028-499a-b0a5-89f1c262636e", priority = 38)
    public void theLongestColumnNameIsKeptWholeOneLetterMoreIsNotTypedAndThePageStaysAsWide() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        final int longest = Integer.parseInt(Limits.of("nameMaxLength"));
        element("columns.add.text").click();
        element("columns.newName").pressSequentially("W".repeat(longest + 1));
        assertThat(element("columns.newName")).hasValue("W".repeat(longest));
        element("columns.addSave").click();
        assertThat(row(page, "columns", "W".repeat(longest))).isVisible();
        assertTrue((Boolean) page.evaluate("() => document.documentElement.scrollWidth <= window.innerWidth"), "the page scrolls sideways");
    }

    @Test(description = "A column name with signs is shown as it was typed", testName = "9a17375a-b6c3-409b-bb23-b7c21b02af6d", priority = 39)
    public void aColumnNameWithSignsIsShownAsItWasTyped() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        final @NotNull String signs = "<b>Bold</b> & \"quoted\"";
        newColumn(page, signs, "text");
        assertThat(element("columns.table").locator("b")).hasCount(0);
        addingTo("Excavation");
        assertThat(element("addEntry.form")).containsText(signs);
    }

    @Test(description = "A name is kept without the spaces around it", testName = "1eaf624c-445d-4aeb-b3c2-4c9e59a6b45a", priority = 40)
    public void aNameIsKeptWithoutTheSpacesAroundIt() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add.text").click();
        element("columns.newName").fill("  Notes  ");
        element("columns.addSave").click();
        partOf(page, "Notes", "name").click();
        assertThat(element("columns.name")).hasValue("Notes");
        element("columns.nameCancel").click();
        element("columns.add.text").click();
        element("columns.newName").fill("  Invoice  ");
        element("columns.addSave").click();
        assertThat(element("columns.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
    }

    @Test(description = "Whoever may not shape the structure gets none of its pages by their addresses, and changes nothing", testName = "0262490e-59a9-4299-bfbd-eb6b50ee7d01", priority = 41)
    public void whoeverMayNotShapeTheStructureGetsNoneOfItsPagesByTheirAddressesAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String set = Ledger.setId(kept, "Purchases");
        final @NotNull Page page = Web.page();
        Web.signIn(People.in(kept, "seeReports"));
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        for (final @NotNull String address : List.of("/tab/columnSets", "/tab/setColumns?set=" + set, "/tab/lists", "/tab/categories")) {
            final @NotNull String shown = page.request().get(Web.URL + address).text();
            assertFalse(shown.contains("Purchases") || shown.contains("columns.row.") || shown.contains("Kind") || shown.contains("Excavation"), address);
        }
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("holds", "text").set("name", "Notes"));
        assertEquals(page.request().post(Web.URL + "/column-set/" + set + "/new/add", typed).status(), 403);
    }

    @Test(description = "The columns page speaks English in English", testName = "6d249cd3-1ea0-4a56-ae92-628dd75e6814", priority = 42)
    public void theColumnsPageSpeaksEnglishInEnglish() {
        final @NotNull Page page = on(Ledger.withEntries(List.of(), List.of()), "columnSets", "columnSets.title", "en");
        onNewSet(page, "Visits");
        assertThat(element("columns.addersTitle")).hasText("Add column");
        assertThat(element("columns.add.supplier")).hasText("Supplier");
        element("columns.add.supplier").click();
        assertThat(row(page, "columns", "Supplier")).isVisible();
        assertThat(element("columns.printedTitle")).hasText("As the report prints it");
    }

    @Test(description = "A finished project keeps its columns as they are", testName = "b4dbb44b-1bb9-4a31-94e6-79323c4d9370", priority = 43)
    public void aFinishedProjectKeepsItsColumnsAsTheyAre() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Ledger.close(kept);
        final @NotNull Page page = on(kept, "columnSets", "columnSets.title");
        assertThat(element("columnSets.add")).isDisabled();
        onColumns(page, "Purchases");
        for (final @NotNull String added : List.of("text", "agreement", "list")) {
            assertThat(element("columns.add." + added)).isDisabled();
        }
        assertThat(partOf(page, "Supplier", "name")).isDisabled();
        assertThat(partOf(page, "Supplier", "delete")).isDisabled();
        assertThat(partOf(page, "Supplier", "required").locator("input")).isDisabled();
        assertThat(element("columns.table").locator("[draggable=true]")).hasCount(0);
        Web.openItem("lists");
        assertThat(element("lists.add")).isDisabled();
    }

    @Test(description = "A part of the entry ticked Required is asked on Add entry", testName = "ffad070e-c4c4-476d-ba81-16f83d530b38", priority = 44)
    public void aPartOfTheEntryTickedRequiredIsAskedOnAddEntry() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        partOf(page, "Description", "required").locator("input").check();
        Web.idle();
        addingTo("Excavation");
        assertThat(element("addEntry.description.label")).hasClass("required");
        element("addEntry.movement.plus.input").check();
        Web.idle();
        element("addEntry.amount").fill("75");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.requiredColumnMissing"));
        assertThat(element("addEntry.description")).hasAttribute("aria-invalid", "true");
        assertThat(element("addEntry.amount")).hasValue("75");
    }

    @Test(description = "A column taken out of the reports leaves the report of the item", testName = "6dcf30a8-42c6-4fbd-bd64-410b9c39e720", priority = 45)
    public void aColumnTakenOutOfTheReportsLeavesTheReportOfTheItem() {
        final @NotNull Page page = on(Ledger.withEntries(List.of(100), List.of()), "expenses", "itemReports.title");
        final @NotNull Locator printed = page.locator("th[id^='itemReport.rows.']");
        openReport(page);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("Supplier"))).hasCount(1);
        Web.openItem("columnSets");
        onColumns(page, "Purchases");
        partOf(page, "Supplier", "reports").locator("input").uncheck();
        assertThat(element("columns.printedHead")).not().containsText("Supplier");
        Web.openItem("expenses");
        openReport(page);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("Description"))).hasCount(1);
        assertThat(printed.filter(new Locator.FilterOptions().setHasText("Supplier"))).hasCount(0);
    }

    @Test(description = "Add entry asks the columns in their order", testName = "9766b8b9-59e6-4712-ad65-56fc3f38be97", priority = 46)
    public void addEntryAsksTheColumnsInTheirOrder() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        newColumn(page, "Truck", "text");
        newColumn(page, "Driver", "text");
        addingTo("Excavation");
        final @NotNull Locator asked = page.locator("label[id^='addEntry.column.']");
        assertThat(asked).hasText(new String[]{"Truck", "Driver"});
        Web.openItem("columnSets");
        onColumns(page, "Purchases");
        row(page, "columns", "Driver").focus();
        page.keyboard().press("Alt+ArrowUp");
        assertThat(names(page, "columns").nth(7)).hasText("Driver");
        Web.idle();
        addingTo("Excavation");
        assertThat(asked).hasText(new String[]{"Driver", "Truck"});
    }

    @Test(description = "A column added where another was deleted takes its name", testName = "7ff07181-94e9-4068-a081-cb25464f98a4", priority = 47)
    public void aColumnAddedWhereAnotherWasDeletedTakesItsName() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        newColumn(page, "Truck", "text");
        deleted(page, "Truck");
        newColumn(page, "Truck", "number");
        assertThat(partOf(page, "Truck", "details")).hasText(Words.of("ar", "columns.typeNumber"));
    }
}
