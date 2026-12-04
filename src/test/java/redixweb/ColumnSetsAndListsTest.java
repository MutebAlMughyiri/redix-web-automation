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
        final @NotNull Page page = Web.page();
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
}
