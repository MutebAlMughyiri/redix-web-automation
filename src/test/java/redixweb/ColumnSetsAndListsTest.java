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

    /** Adds the column named name holding holds; its panel shows it. */
    private static void newColumn(final @NotNull String name, final @NotNull String holds) {
        element("columns.add").click();
        element("column.name").fill(name);
        element("columns.holds").selectOption(holds);
        element("column.save").click();
        assertThat(element("column.title")).hasText(name);
    }

    /** Adds the choice named name giving its entry's amount sign; its panel shows it. */
    private static void newChoice(final @NotNull String name, final @NotNull String sign) {
        element("choices.add").click();
        element("choice.name").fill(name);
        element("choices.sign." + sign + ".input").check();
        element("choice.save").click();
        assertThat(element("choice.title")).hasText(name);
    }

    @Test(description = "A column is added to a set, edited, and deleted, asked first", testName = "b510a86c-7785-4fb5-8dc2-142493b7383c", priority = 1)
    public void aColumnIsAddedToASetEditedAndDeletedAskedFirst() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        newColumn("Notes", "text");
        assertThat(element("column.holds")).containsText(Words.of("ar", "columns.typeText"));
        panelAction("column", "columns.edit").click();
        element("column.name").fill("Remarks");
        element("column.save").click();
        assertThat(element("column.title")).hasText("Remarks");
        assertThat(row(page, "columns", "Remarks")).isVisible();
        panelAction("column", "columns.delete").click();
        assertThat(element("column.deleteQuestion.0")).hasText(Words.of("ar", "columns.removeValues").replace("{0}", "Remarks").replace("{1}", "1").replace("{2}", "0"));
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Remarks")).hasCount(0);
    }

    @Test(description = "Every column but the entry's date and amount may be deleted", testName = "d190df12-0ada-4923-a19a-22da569f1efc", priority = 2)
    public void everyColumnButTheEntrysDateAndAmountMayBeDeleted() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        for (final @NotNull String fixed : List.of("Date", "Amount")) {
            row(page, "columns", fixed).click();
            assertThat(element("column.title")).hasText(fixed);
            assertThat(element("column.fixed")).hasText(Words.of("ar", "columns.fixedColumn"));
            assertThat(element("columns.delete")).hasCount(0);
        }
        for (final @NotNull String removed : List.of("Description", "Supplier", "Method", "Invoice")) {
            row(page, "columns", removed).click();
            assertThat(element("column.title")).hasText(removed);
            panelAction("column", "columns.delete").click();
            assertThat(element("column.deleteQuestion.0")).containsText(removed);
            element("column.deleteConfirm").click();
            assertThat(row(page, "columns", removed)).hasCount(0);
        }
        row(page, "columns", "Account").click();
        assertThat(element("column.title")).hasText("Account");
        panelAction("column", "columns.delete").click();
        assertThat(element("column.deleteQuestion.1")).hasText(Words.of("ar", "columns.removeAccount"));
        element("column.deleteConfirm").click();
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(2);
    }

    @Test(description = "What a set holds already is gray, and offered again once its column is deleted", testName = "eb4ac2c1-8f84-4a2e-bcba-0901d4849fd9", priority = 3)
    public void whatASetHoldsAlreadyIsGrayAndOfferedAgainOnceItsColumnIsDeleted() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add").click();
        assertThat(element("columns.holdsTaken")).hasText(Words.of("ar", "columns.holdsTaken"));
        assertThat(element("columns.holdsOption.supplier")).isDisabled();
        assertThat(element("columns.holdsOption.text")).isEnabled();
        row(page, "columns", "Supplier").click();
        panelAction("column", "columns.delete").click();
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Supplier")).hasCount(0);
        newColumn("Seller", "supplier");
        assertThat(element("column.holds")).containsText(Words.of("ar", "columns.typeSupplier"));
    }

    @Test(description = "A column that is not asked is not on Add entry", testName = "ae1e5b85-5a23-47e2-95ea-cf69fc1e5ed4", priority = 4)
    public void aColumnThatIsNotAskedIsNotOnAddEntry() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        row(page, "columns", "Supplier").click();
        panelAction("column", "columns.delete").click();
        element("column.deleteConfirm").click();
        assertThat(row(page, "columns", "Supplier")).hasCount(0);
        newColumn("Truck", "text");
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
        element("columns.add").click();
        assertThat(element("column.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("column.name"), "an empty name");
        element("column.name").fill("Invoice");
        assertFalse(Web.refuses("column.name"), "a name");
        element("columns.holds").selectOption("text");
        element("column.save").click();
        assertThat(element("column.refusal")).hasText(Words.of("ar", "columns.columnNameTaken"));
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
        assertThat(page.locator("tr[id^='columns.row.']")).hasCount(2);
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

    @Test(description = "A list is added with its choices, each giving the amount its sign", testName = "03c4b934-bbc4-4759-9d72-d81a2663c74a", priority = 9)
    public void aListIsAddedWithItsChoicesEachGivingTheAmountItsSign() {
        final @NotNull Page page = onLists();
        element("lists.add").click();
        assertTrue(Web.refuses("lists.form.name"), "an empty name");
        element("lists.form.name").fill("Movement");
        element("lists.save").click();
        assertThat(element("lists.panel.title")).hasText("Movement");
        onChoices(page, "Movement");
        newChoice("Put in", "plus");
        assertThat(element("choice.line")).hasText(Words.of("ar", "lists.plus"));
        newChoice("Taken out", "minus");
        assertThat(element("choice.line")).hasText(Words.of("ar", "lists.minus"));
        panelAction("choice", "choices.edit").click();
        element("choice.name").fill("Drawn");
        element("choice.save").click();
        assertThat(element("choice.title")).hasText("Drawn");
        assertThat(row(page, "choices", "Drawn")).isVisible();
    }

    @Test(description = "A column takes its choices from a list, and a stopped choice is not offered", testName = "f3a30f19-9208-4b55-b458-7dee5ef8134c", priority = 10)
    public void aColumnTakesItsChoicesFromAListAndAStoppedChoiceIsNotOffered() {
        final @NotNull Page page = onSets();
        onColumns(page, "Purchases");
        element("columns.add").click();
        element("column.name").fill("Kind");
        element("columns.holds").selectOption(new SelectOption().setLabel("Kind"));
        element("column.save").click();
        assertThat(element("column.choices")).containsText("Return");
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
        element("columns.add").click();
        element("column.name").fill("Kind");
        element("columns.holds").selectOption(new SelectOption().setLabel("Kind"));
        element("column.save").click();
        assertThat(element("column.title")).hasText("Kind");
        Web.openItem("lists");
        element("lists.add").click();
        element("lists.form.name").fill("Unused");
        element("lists.save").click();
        assertThat(element("lists.panel.title")).hasText("Unused");
        panelAction("lists.panel", "lists.delete").click();
        element("lists.deleteConfirm").click();
        assertThat(row(page, "lists", "Unused")).hasCount(0);
        row(page, "lists", "Kind").click();
        assertThat(element("lists.panel.title")).hasText("Kind");
        panelAction("lists.panel", "lists.delete").click();
        element("lists.deleteConfirm").click();
        assertThat(element("lists.panel.refusal")).hasText(Words.of("ar", "lists.listInUse"));
    }

    @Test(description = "A set takes one list whose choices give the amount a sign", testName = "86eb71b1-fa9e-4aa0-a851-668b56b9f818", priority = 12)
    public void aSetTakesOneListWhoseChoicesGiveTheAmountASign() {
        final @NotNull Page page = onLists();
        element("lists.add").click();
        element("lists.form.name").fill("Movement");
        element("lists.save").click();
        assertThat(element("lists.panel.title")).hasText("Movement");
        onChoices(page, "Movement");
        newChoice("Put in", "plus");
        newChoice("Taken out", "minus");
        Web.openItem("columnSets");
        onColumns(page, "Purchases");
        element("columns.add").click();
        element("column.name").fill("Kind");
        element("columns.holds").selectOption(new SelectOption().setLabel("Kind"));
        element("column.save").click();
        assertThat(element("column.title")).hasText("Kind");
        element("columns.add").click();
        element("column.name").fill("Movement");
        element("columns.holds").selectOption(new SelectOption().setLabel("Movement"));
        element("column.save").click();
        assertThat(element("column.refusal")).hasText(Words.of("ar", "columns.signedListExists"));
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
}
