// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static io.restassured.RestAssured.given;
import java.util.Map;
import redix.support.Api;
import redix.support.Limits;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SelectOption;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertFalse;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Entries tab and its details panel (redix-api #166, UC-028), on a new manager's project of entries made through the API. */
public class EntriesTest {
    private static @NotNull Locator rows(final @NotNull Page page) {
        return page.locator("[id^='entries.row.']");
    }

    @Test(description = "The Entries tab lists the project's entries, newest first, with their status", testName = "5adf966c-7eca-4597-84aa-a4790d73ad7b", priority = 1, groups = "UC-028")
    public void theEntriesTabListsTheProjectsEntriesNewestFirstWithTheirStatus() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        assertThat(rows(page)).hasCount(3);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(2));
        assertThat(element("entries.row." + kept.entryIds().get(2))).containsText(Words.of("ar", "entries.pendingApproval"));
        assertThat(element("entries.row." + kept.entryIds().get(0))).containsText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.row." + kept.entryIds().get(0))).containsText("100.00");
    }

    @Test(description = "A status filter narrows the list, and Clear brings it all back", testName = "802b5170-7c44-44c9-974f-a8f1c8150770", priority = 2, groups = "UC-028")
    public void aStatusFilterNarrowsTheListAndClearBringsItAllBack() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100, 200), List.of(300)), "entries");
        Web.openSearch("entries");
        element("entries.filter").click();
        element("entries.statusChoice.label").click();
        element("entries.status.approved").click();
        assertThat(rows(page)).hasCount(3);
        page.keyboard().press("Escape");
        assertThat(rows(page)).hasCount(2);
        assertThat(element("entries.count")).hasText("عدد القيود: 2 من 3");
        assertThat(element("entries.statusChoice.chosen")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.status.approved").locator("input")).isChecked();
        element("entries.clear").click();
        assertThat(rows(page)).hasCount(3);
        assertThat(element("entries.clear")).hasCount(0);
    }

    @Test(description = "A row opens its entry in the details panel, the arrows move it, and Esc hides it", testName = "0e022588-fe31-45e4-be14-43e0055801e2", priority = 3, groups = "UC-028")
    public void aRowOpensItsEntryInTheDetailsPanelTheArrowsMoveItAndEscHidesIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(2)).click();
        assertThat(element("entry.amount")).hasText("300.00");
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.pendingApproval"));
        page.keyboard().press("ArrowDown");
        assertThat(element("entry.amount")).hasText("200.00");
        assertThat(element("entries.row." + kept.entryIds().get(1))).hasAttribute("aria-selected", "true");
        page.keyboard().press("Escape");
        assertThat(element("entry.amount")).hasCount(0);
        assertThat(element("entries.row." + kept.entryIds().get(1))).isFocused();
    }

    @Test(description = "The search finds an entry by its amount", testName = "4c2089c2-4059-4063-9def-12ccc4938883", priority = 4, groups = "UC-028")
    public void theSearchFindsAnEntryByItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        Web.openSearch("entries");
        element("entries.search").fill("4,875");
        assertThat(rows(page)).hasCount(1);
        assertThat(element("entries.row." + kept.entryIds().get(1))).isVisible();
    }

    @Test(description = "The manager approves a waiting entry from the panel, and its row follows", testName = "018988e4-a613-491b-bb5a-5edae4905477", priority = 5, groups = "UC-028")
    public void theManagerApprovesAWaitingEntryFromThePanelAndItsRowFollows() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(1)).click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.pendingApproval"));
        panelAction("entry", "entry.approve").click();
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entries.row." + kept.entryIds().get(1))).containsText(Words.of("ar", "entries.approved"));
        assertThat(element("entry.approve")).hasCount(0);
    }

    /** Add entry opened from the Entries tab of kept's project, its Excavation table chosen and the form drawn again for it. */
    private static void addingToExcavation(final @NotNull Ledger.Kept kept) {
        Web.on(kept, "entries");
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
    }

    /** Types amount on Add entry, as money added (plus) or taken out (minus). */
    private static void typeAmount(final @NotNull String movement, final @NotNull String amount) {
        element("addEntry.movement." + movement + ".input").check();
        Web.idle();
        element("addEntry.amount").fill(amount);
    }

    /** The id of the one named name in the list kept's manager reads at list, a path under the project: its accounts or its payment methods. */
    private static @NotNull String idOf(final @NotNull Ledger.Kept kept, final @NotNull String list, final @NotNull String name) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + list).then().statusCode(200).extract()
                .path("find { it.name == '" + name + "' }.id");
    }

    /** Adds to kept's project a payment method named name paying from the accounts, and answers its id. */
    private static @NotNull String withMethod(final @NotNull Ledger.Kept kept, final @NotNull String name, final @NotNull List<String> accounts) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "accountIds", accounts)).post("/projects/" + kept.projectId() + "/payment-methods")
                .then().statusCode(200);
        return idOf(kept, "/payment-methods", name);
    }

    /** Adds to kept's project a bank account named name, and answers its id. */
    private static @NotNull String withAccount(final @NotNull Ledger.Kept kept, final @NotNull String name) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "type", "bank")).post("/projects/" + kept.projectId() + "/accounts").then().statusCode(200);
        return idOf(kept, "/accounts", name);
    }

    /** Picks the payment method on Add entry, and waits for the form to come back with it chosen. */
    private static void paidBy(final @NotNull String method) {
        element("payment.method." + method).click();
        assertThat(element("payment.method." + method).locator("input[checked]")).hasCount(1);
    }

    @Test(description = "Add entry sends a purchase for approval, and the new entry shows in the panel", testName = "883bacdf-d1ee-4e83-a84b-99e3475d97ae", priority = 6, groups = "UC-022")
    public void addEntrySendsAPurchaseForApprovalAndTheNewEntryShowsInThePanel() {
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "1,500");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.status")).hasText(Words.of("ar", "entries.pendingApproval"));
        assertThat(element("entry.amount")).hasText("1,500.00");
        assertThat(element("addEntry.description")).hasValue("");
    }

    @Test(description = "Add entry stops an amount that is no number in the browser, says why an amount of zero cannot be saved, and keeps what was typed",
            testName = "584cf050-39d9-464a-932a-373858b7bc75", priority = 7, groups = "UC-022")
    public void addEntryStopsAnAmountThatIsNoNumberAndSaysWhyZeroCannotBeSaved() {
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "abc");
        element("addEntry.send").click();
        assertFalse((Boolean) element("addEntry.amount").evaluate("field => field.validity.valid"), "the browser holds the amount to a number");
        assertThat(element("addEntry.message")).hasCount(0);
        element("addEntry.amount").fill("0");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.invalidAmount"));
        assertThat(element("addEntry.description")).hasValue("Web payment");
        assertThat(element("entry.amount")).hasCount(0);
    }

    @Test(description = "Change fills the form with a waiting entry, and saving changes its amount", testName = "642a5dde-a0f4-4855-8ca9-a75a979363c3", priority = 8, groups = "UC-033")
    public void changeFillsTheFormWithAWaitingEntryAndSavingChangesItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.title")).hasText(Words.of("ar", "entries.edit"));
        assertThat(element("addEntry.amount")).hasValue("300");
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("350.00");
    }

    @Test(description = "Change saved twice from one form saves both times, the form carrying the entry's new last change after each save (the owner, 28 Dec 2026)",
            testName = "01ae3ddc-334b-4ddd-b457-28bff4421e89", priority = 8, groups = "UC-033")
    public void changeSavedTwiceFromOneFormSavesBothTimes() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.change").click();
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        element("addEntry.amount").fill("375");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("375.00");
    }

    @Test(description = "Change saved from a form opened before the entry changed since says so and changes nothing (the owner, 28 Dec 2026)",
            testName = "124087d9-44f5-4b6b-bd89-8733c1a26e2b", priority = 8, groups = "UC-033")
    public void changeSavedFromAFormOpenedBeforeTheEntryChangedSinceSaysSoAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        final @NotNull String entryId = kept.entryIds().get(0);
        Web.on(kept, "entries");
        element("entries.row." + entryId).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.amount")).hasValue("300");
        Ledger.changeAmount(kept, entryId, 320);
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.entryChangedSince"));
        Assert.assertEquals(Ledger.entryOf(kept, entryId).getDouble("entry.amount"), 320.0);
    }

    @Test(description = "A contract payment shows the contract's value and what remains after it, and warns past the value", testName = "e5b8ddf3-8c2b-460b-974a-630253b626a7", priority = 9, groups = "UC-022")
    public void aContractPaymentShowsTheContractsValueAndWhatRemainsAfterItAndWarnsPastTheValue() {
        Web.on(Ledger.withContract(1000), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Earthworks (Excavation)"));
        assertThat(element("addEntry.value")).hasText("1,000.00");
        assertThat(element("addEntry.remaining")).hasText("1,000.00");
        element("addEntry.amount").fill("1200");
        element("addEntry.amount").press("Tab");
        assertThat(element("addEntry.remaining")).hasText("(200.00)");
        assertThat(element("addEntry.overrun")).hasText(Words.of("ar", "contractorPayments.overrun"));
    }

    @Test(description = "The details panel follows the tab in front: each tab brings back what it selected", testName = "f3d82fe5-d344-4323-9c8e-71c07a7f2e1d", priority = 10, groups = "UC-028")
    public void theDetailsPanelFollowsTheTabInFrontEachTabBringsBackWhatItSelected() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of());
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.amount")).hasText("100.00");
        element("web.item.accounts").click();
        assertThat(element("accounts.title")).isVisible();
        assertThat(page.locator("[id='entry.amount']")).hasCount(0);
        page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Bank")).click();
        assertThat(element("account.title")).hasText("Bank");
        element("web.tab.entries.title").click();
        assertThat(element("entry.amount")).hasText("100.00");
        assertThat(element("entries.row." + kept.entryIds().get(0))).hasAttribute("aria-selected", "true");
        element("web.tab.accounts.title").click();
        assertThat(element("account.title")).hasText("Bank");
    }

    @Test(description = "Add entry keeps the invoice chosen, through a change of table, and the entry's panel hands it over",
            testName = "7b3e9a1c-6d4f-4e2b-a8c5-0f1d7e9b3a62", priority = 11, groups = "UC-022")
    public void addEntryKeepsTheInvoiceChosenThroughAChangeOfTableAndTheEntrysPanelHandsItOver() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "entries");
        element("entries.new").click();
        assertThat(element("addEntry.title")).isVisible();
        element("addEntry.file").setInputFiles(new FilePayload("invoice.pdf", "application/pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8)));
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        element("addEntry.description").fill("Web invoice");
        typeAmount("plus", "900");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.file.0")).hasText("invoice.pdf");
        final @NotNull Download invoice = page.waitForDownload(() -> element("entry.file.0").click());
        Assert.assertEquals(invoice.suggestedFilename(), "invoice.pdf");
    }

    @Test(description = "The search is folded until «بحث» or / opens it, typing keeps it open, and closing it clears its filter",
            testName = "fa664b3d-b281-4687-9310-fd58bcea39b5", priority = 12, groups = "UC-028")
    public void theSearchIsFoldedUntilAskedForTypingKeepsItOpenAndClosingClearsItsFilter() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        assertThat(element("entries.search")).hasCount(0);
        assertThat(element("entries.searchToggle")).hasAttribute("aria-expanded", "false");
        page.keyboard().press("/");
        assertThat(element("entries.search")).isFocused();
        page.keyboard().type("4,875");
        assertThat(rows(page)).hasCount(1);
        assertThat(element("entries.search")).hasValue("4,875");
        element("entries.searchToggle").click();
        assertThat(element("entries.search")).hasCount(0);
        assertThat(rows(page)).hasCount(3);
    }

    @Test(description = "The details panel follows the selected row until it is closed, then stays closed until a row is chosen again",
            testName = "d9594a88-ff02-4cbb-8f46-56ba250187dc", priority = 13, groups = "UC-028")
    public void theDetailsPanelFollowsTheSelectedRowUntilItIsClosed() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 4875), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(1)).click();
        assertThat(element("entry.title")).isVisible();
        Web.openSearch("entries");
        assertThat(element("entry.title")).isVisible();
        element("entry.close").click();
        assertThat(element("web.details")).isEmpty();
        element("entries.searchToggle").click();
        assertThat(rows(page)).hasCount(3);
        assertThat(element("web.details")).isEmpty();
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.title")).isVisible();
    }

    @Test(description = "Quick add adds a missing supplier from Add entry and picks it, a VAT number another supplier holds as well",
            testName = "17794bd1-4561-4b21-b906-2d5766bb1790", priority = 14, groups = "UC-019")
    public void quickAddAddsAMissingSupplierFromAddEntryAndPicksItAVatNumberAnotherHoldsAsWell() {
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.supplierSearch").fill("Web supplier");
        element("addEntry.quickAddOpen").click();
        assertThat(element("addEntry.quickAddName")).hasValue("Web supplier");
        element("addEntry.quickAddVatNumber").fill("300000000000003");
        element("addEntry.quickAddSave").click();
        assertThat(element("addEntry.supplier").locator("option[selected]")).hasText("Web supplier");
        assertThat(element("addEntry.quickAdd")).hasCount(0);
        element("addEntry.quickAddOpen").click();
        element("addEntry.quickAddName").fill("Another supplier");
        element("addEntry.quickAddVatNumber").fill("300000000000003");
        element("addEntry.quickAddName").press("Enter");
        assertThat(element("addEntry.supplier").locator("option[selected]")).hasText("Another supplier");
        assertThat(element("addEntry.quickAdd")).hasCount(0);
    }

    @Test(description = "Entries shows when each entry was entered, and Columns hides a column, kept when the page opens again, and shows it back",
            testName = "7df0d524-a2b2-40b0-b638-f2eca9808b3e", priority = 15, groups = "UC-019")
    public void entriesShowWhenEachEntryWasEnteredAndColumnsHidesAColumnKeptWhenThePageOpensAgain() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "entries");
        final @NotNull String entry = kept.entryIds().get(0);
        assertThat(element("entries.enteredAt." + entry)).hasText(Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2}$"));
        element("entries.row." + entry).click();
        assertThat(element("entry.enteredAt")).hasText(Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2}$"));
        element("entries.columns").click();
        element("entries.column.enteredAt.input").uncheck();
        page.keyboard().press("Escape");
        assertThat(element("entries.head.enteredAt")).hasCount(0);
        assertThat(element("entries.enteredAt." + entry)).hasCount(0);
        page.reload();
        assertThat(element("entries.head.date")).isVisible();
        assertThat(element("entries.head.enteredAt")).hasCount(0);
        element("entries.columns").click();
        element("entries.column.enteredAt.input").check();
        page.keyboard().press("Escape");
        assertThat(element("entries.head.enteredAt")).isVisible();
    }

    @Test(description = "Show more adds the page after the last row under the rows, and goes once no older entry is left", testName = "0cd1a799-b173-4cf7-ac98-0653117eb155", priority = 16, groups = "UC-028")
    public void showMoreAddsThePageAfterTheLastRowAndGoesOnceNoOlderEntryIsLeft() {
        final int size = Integer.parseInt(Limits.of("pageSize"));
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), java.util.stream.IntStream.rangeClosed(1, size + 1).boxed().toList());
        final @NotNull Page page = Web.on(kept, "entries");
        assertThat(rows(page)).hasCount(size);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(size));
        element("entries.more").click();
        assertThat(rows(page)).hasCount(size + 1);
        assertThat(rows(page).first()).hasId("entries.row." + kept.entryIds().get(size));
        assertThat(rows(page).last()).hasId("entries.row." + kept.entryIds().get(0));
        assertThat(element("entries.more")).hasCount(0);
    }

    @Test(description = "Add entry's tables are the ones offered to the person", testName = "7134a403-007c-40a7-b795-7779fdab8bfb", priority = 17, groups = "UC-022")
    public void addEntrysTablesAreTheOnesOfferedToThePerson() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> tables = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entry-tables").then().statusCode(200)
                .extract().jsonPath().getList("collectMany { it.items }.collectMany { it.tables }.id");
        Web.on(kept, "entries");
        element("entries.new").click();
        assertThat(element("addEntry.table").locator("option")).hasCount(tables.size());
    }

    @Test(description = "Add entry offers the active payment methods only", testName = "8d95cd74-bb90-47a9-a895-38e11f7fe416", priority = 18, groups = "UC-022")
    public void addEntryOffersTheActivePaymentMethodsOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String cheque = withMethod(kept, "Cheque", List.of(idOf(kept, "/accounts", "Bank")));
        final @NotNull String token = People.token(kept.manager());
        given(Api.as(token)).post("/projects/" + kept.projectId() + "/payment-methods/" + cheque + "/disable").then().statusCode(200);
        final @NotNull List<String> offered = given(Api.as(token)).get("/projects/" + kept.projectId() + "/payment-methods/offered").then().statusCode(200).extract()
                .jsonPath().getList("id");
        addingToExcavation(kept);
        assertThat(element("payment.methodChoice").locator("input[name='method']")).hasCount(offered.size() + 1);
        assertThat(element("payment.method.none")).hasCount(1);
        for (final @NotNull String method : offered) {
            assertThat(element("payment.method." + method)).hasCount(1);
        }
        assertThat(element("payment.method." + cheque)).hasCount(0);
    }

    @Test(description = "Add entry never offers a disabled account", testName = "4eb4eb74-d9ae-4474-8ea1-56fc4096576d", priority = 19, groups = "UC-022")
    public void addEntryNeverOffersADisabledAccount() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String bank = idOf(kept, "/accounts", "Bank");
        final @NotNull String oldSafe = withAccount(kept, "Old safe");
        final @NotNull String cheque = withMethod(kept, "Cheque", List.of(bank, oldSafe));
        given(Api.as(People.token(kept.manager()))).post("/projects/" + kept.projectId() + "/accounts/" + oldSafe + "/disable").then().statusCode(200);
        addingToExcavation(kept);
        paidBy(cheque);
        assertThat(element("payment.account." + bank)).hasCount(1);
        assertThat(element("payment.account." + oldSafe)).hasCount(0);
    }

    @Test(description = "Add entry's accounts follow the payment method chosen", testName = "4687ed58-6562-4071-97d9-1ad41be89ae5", priority = 20, groups = "UC-022")
    public void addEntrysAccountsFollowThePaymentMethodChosen() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String bank = idOf(kept, "/accounts", "Bank");
        final @NotNull String siteSafe = withAccount(kept, "Site safe");
        final @NotNull String cheque = withMethod(kept, "Cheque", List.of(siteSafe));
        addingToExcavation(kept);
        paidBy(cheque);
        assertThat(element("payment.account." + siteSafe)).hasCount(1);
        assertThat(element("payment.account." + bank)).hasCount(0);
    }

    @Test(description = "An entry's description holds the API's longest description", testName = "f2ec7486-bd90-4270-b614-0bca699e81a1", priority = 21, groups = "UC-022")
    public void anEntrysDescriptionHoldsTheApisLongestDescription() {
        addingToExcavation(Ledger.withNoEntries());
        assertThat(element("addEntry.description")).hasAttribute("maxlength", Limits.of("entryDescriptionMaxLength"));
    }

    @Test(description = "A deduction is typed above zero and sent with no description", testName = "b0217b2a-a140-4a47-a757-f899da4d17f1", priority = 22, groups = "UC-022")
    public void aDeductionIsTypedAboveZeroAndSentWithNoDescription() {
        addingToExcavation(Ledger.withNoEntries());
        typeAmount("minus", "-100");
        assertTrue(Web.refuses("addEntry.amount"), "an amount below zero");
        element("addEntry.amount").fill("100");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("(100.00)");
    }

    @Test(description = "An entry's date lies between the project's start and today", testName = "3933b479-7d4a-4dbf-a6d6-23004eee9f4a", priority = 23, groups = "UC-022")
    public void anEntrysDateLiesBetweenTheProjectsStartAndToday() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Ledger.Days days = Ledger.daysOf(kept);
        addingToExcavation(kept);
        element("addEntry.date").fill(days.today().plusDays(1).toString());
        assertTrue(Web.refuses("addEntry.date"), "tomorrow");
        element("addEntry.date").fill(days.start().minusDays(1).toString());
        assertTrue(Web.refuses("addEntry.date"), "before the project's start");
        element("addEntry.date").fill(days.today().toString());
        assertFalse(Web.refuses("addEntry.date"), "today");
    }

    @Test(description = "Add entry offers the active suppliers only", testName = "a3f87d6b-455e-43a0-b398-fe5f65a7d324", priority = 24, groups = "UC-022")
    public void addEntryOffersTheActiveSuppliersOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String suppliers = "/projects/" + kept.projectId() + "/suppliers";
        final @NotNull String disabled = given(Api.as(token)).body(Map.of("name", "Disabled Co")).post(suppliers).then().statusCode(201).extract().path("id");
        given(Api.as(token)).post(suppliers + "/" + disabled + "/disable").then().statusCode(200);
        final @NotNull String active = given(Api.as(token)).body(Map.of("name", "Active Co")).post(suppliers).then().statusCode(201).extract().path("id");
        addingToExcavation(kept);
        assertThat(element("addEntry.supplier.option." + active)).hasCount(1);
        assertThat(element("addEntry.supplier.option." + disabled)).hasCount(0);
    }

    @Test(description = "A column's value is held to its type", testName = "db9135af-15ce-4705-bc22-bb258b52dd08", priority = 25, groups = "UC-022")
    public void aColumnsValueIsHeldToItsType() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String load = Ledger.withColumn(kept, "Truck load", "number", false);
        final @NotNull String plate = Ledger.withColumn(kept, "Truck number", "text", false);
        addingToExcavation(kept);
        element("addEntry.column." + load).fill("abc");
        assertTrue(Web.refuses("addEntry.column." + load), "no number");
        element("addEntry.column." + load).fill("12.5");
        assertFalse(Web.refuses("addEntry.column." + load), "a number");
        assertThat(element("addEntry.column." + plate)).hasAttribute("maxlength", Limits.of("columnValueMaxLength"));
    }

    @Test(description = "A required column is asked before sending but not before a draft", testName = "34232061-445b-493b-8ed1-f3d1daa768e1", priority = 26, groups = "UC-022")
    public void aRequiredColumnIsAskedBeforeSendingButNotBeforeADraft() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String driver = Ledger.withColumn(kept, "Driver", "text", true);
        addingToExcavation(kept);
        assertTrue(Web.refuses("addEntry.column." + driver), "an empty required column");
        element("addEntry.column." + driver).fill("Driver A");
        assertFalse(Web.refuses("addEntry.column." + driver), "a value");
        assertThat(element("addEntry.draft")).hasAttribute("formnovalidate", "");
    }

    @Test(description = "A draft missing a required column is refused when sent, with its words", testName = "a824b6dc-0988-4f8c-b16c-5ff6ff2e379a", priority = 27, groups = "UC-022")
    public void aDraftMissingARequiredColumnIsRefusedWhenSentWithItsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.withColumn(kept, "Driver", "text", true);
        addingToExcavation(kept);
        element("addEntry.description").fill("Web draft");
        typeAmount("plus", "100");
        element("addEntry.draft").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.saved"));
        panelAction("entry", "entry.send").click();
        assertThat(element("entry.refusal")).hasText(Words.of("ar", "entries.entryIncomplete"));
    }

    @Test(description = "Change fills a custom column with the value the entry keeps", testName = "9c2e7a41-3b6d-4f08-8e15-a7d4c0b2f963", priority = 34, groups = "UC-022")
    public void changeFillsACustomColumnWithTheValueTheEntryKeeps() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String driver = Ledger.withColumn(kept, "Driver", "text", false);
        addingToExcavation(kept);
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "100");
        element("addEntry.column." + driver).fill("Driver A");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.title")).hasText(Words.of("ar", "entries.edit"));
        assertThat(element("addEntry.column." + driver)).hasValue("Driver A");
    }

    @Test(description = "Rejecting an entry with no reason is refused with its words", testName = "2aeb0135-0f86-4942-b11a-592960d872b3", priority = 28, groups = "UC-022")
    public void rejectingAnEntryWithNoReasonIsRefusedWithItsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.reject").click();
        assertThat(element("reasonSheet.reason")).isVisible();
        element("reasonSheet.send").click();
        assertThat(element("entry.refusal")).hasText(Words.of("ar", "approvals.reasonRequired"));
        assertThat(element("reasonSheet.reason")).isVisible();
    }

    @Test(description = "A rejection's reason holds the API's longest reason", testName = "df5b46dc-f9f3-48ce-a2dc-e385529f9544", priority = 29, groups = "UC-022")
    public void anEntryRejectionsReasonHoldsTheApisLongestReason() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.reject").click();
        assertThat(element("reasonSheet.reason")).isVisible();
        assertThat(element("reasonSheet.reason")).hasAttribute("maxlength", Limits.of("approvalReasonMaxLength"));
    }

    @Test(description = "A file neither a picture nor a PDF is refused with its words", testName = "35dee33e-9742-41f7-bc7b-f9828be7b142", priority = 30, groups = "UC-022")
    public void aFileNeitherAPictureNorAPdfIsRefusedWithItsWords() {
        addingToExcavation(Ledger.withNoEntries());
        assertThat(element("addEntry.file")).hasAttribute("accept", "image/jpeg,image/png,application/pdf");
        element("addEntry.file").setInputFiles(new FilePayload("notes.txt", "text/plain", "site notes".getBytes(StandardCharsets.UTF_8)));
        element("addEntry.description").fill("Web invoice");
        typeAmount("plus", "900");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "attachments.invalidFileType"));
    }

    @Test(description = "A picture of the API's picture limit or more is refused with its words", testName = "d08c3fab-37fb-4871-afb4-bdefd746447e", priority = 31, groups = "UC-022")
    public void aPictureOfTheApisPictureLimitOrMoreIsRefusedWithItsWords() {
        final byte @NotNull [] picture = new byte[Integer.parseInt(Limits.of("pictureLimitBytes"))];
        System.arraycopy(new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47}, 0, picture, 0, 4);
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.file").setInputFiles(new FilePayload("site.png", "image/png", picture));
        element("addEntry.description").fill("Web invoice");
        typeAmount("plus", "900");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "attachments.imageTooLarge"));
    }

    @Test(description = "Change keeps the entry's supplier, though it is not among the twenty suppliers Add entry offers", testName = "723605a9-a7aa-4464-8fdf-9c47e73313d0", priority = 32, groups = "UC-033")
    public void changeKeepsTheEntrysSupplierThoughItIsNotAmongTheTwentySuppliersAddEntryOffers() {
        final @NotNull List<String> names = new ArrayList<>();
        for (int k = 1; k <= 20; k++) {
            names.add(String.format("Alpha %02d", k));
        }
        names.add("Zulu Co");
        final @NotNull Ledger.Kept kept = Ledger.withEntriesNaming(names);
        final @NotNull String zulu = kept.entryIds().get(20);
        Web.on(kept, "entries");
        element("entries.row." + zulu).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.supplier").locator("option[selected]")).hasText("Zulu Co");
        element("addEntry.amount").fill("150");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("150.00");
        assertThat(element("entry.supplier")).hasText("Zulu Co");
    }

    @Test(description = "Quick add reads a VAT number typed in Arabic digits", testName = "8c27e487-5542-4ee5-af66-0c7949911747", priority = 33, groups = "UC-019")
    public void quickAddReadsAVatNumberTypedInArabicDigits() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        addingToExcavation(kept);
        element("addEntry.supplierSearch").fill("Arabic digits Co");
        element("addEntry.quickAddOpen").click();
        element("addEntry.quickAddVatNumber").fill("٣٠٠٠٠٠٠٠٠٠٠٠٠٠٣");
        element("addEntry.quickAddSave").click();
        assertThat(element("addEntry.supplier").locator("option[selected]")).hasText("Arabic digits Co");
        Assert.assertEquals(given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/suppliers").then().statusCode(200).extract()
                .path("find { it.name == 'Arabic digits Co' }.vatNumber"), "300000000000003");
    }

    @Test(description = "An entry says whether its amount is added or taken out, and none is chosen to begin with", testName = "364166ec-f911-5f02-b257-3c1d5baae260", priority = 99, groups = "UC-022")
    public void anEntrySaysWhetherItsAmountIsAddedOrTakenOutAndNoneIsChosenToBeginWith() {
        addingToExcavation(Ledger.withNoEntries());
        assertThat(element("addEntry.movement.plus.input")).not().isChecked();
        assertThat(element("addEntry.movement.minus.input")).not().isChecked();
        element("addEntry.description").fill("Web payment");
        element("addEntry.amount").fill("100");
        element("addEntry.send").click();
        assertTrue(Web.refuses("addEntry.movement.plus.input"), "the browser asks for the required movement type before sending");
        assertThat(element("addEntry.amount")).hasValue("100");
        element("addEntry.movement.minus.input").check();
        Web.idle();
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("(100.00)");
    }

    @Test(description = "An invoice of a table a person no longer sees is not found at its web address", testName = "f50cefb9-ec6c-4d2d-a89c-e0f2d70d0ba1", priority = 100, groups = "UC-022")
    public void anInvoiceOfATableAPersonNoLongerSeesIsNotFoundAtItsWebAddress() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String invoice = given(Api.as(token)).contentType("multipart/form-data").multiPart("file", "invoice.pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8), "application/pdf")
                .post(path + "/attachments").then().statusCode(201).extract().path("id");
        given(Api.as(token)).body(Map.of("attachmentId", invoice)).post(path + "/entries/" + kept.entryIds().get(0) + "/invoice").then().statusCode(200);
        final @NotNull People.Person person = People.in(kept);
        final @NotNull Page page = Web.atHome(kept, person);
        Assert.assertEquals(page.request().get(Web.URL + "/attachment/" + invoice).status(), 200);
        People.untick(kept, person, Ledger.excavationTable(kept));
        Assert.assertEquals(page.request().get(Web.URL + "/attachment/" + invoice).status(), 404);
    }

    @Test(description = "Edit description changes an approved entrys description alone and the entry stays approved", testName = "febaf7f6-0927-4360-b156-7e4f226f6f48", priority = 101, groups = "UC-033")
    public void editDescriptionChangesAnApprovedEntrysDescriptionAloneAndTheEntryStaysApproved() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.describe").click();
        element("entry.describeText").fill("Second batch");
        element("entry.describeSave").click();
        assertThat(element("entry.description")).hasText("Second batch");
        assertThat(element("entry.status.chip")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entry.describeForm")).hasCount(0);
    }

    @Test(description = "Without describe entries Edit description stands gray saying it needs that permission", testName = "1e461505-159d-418f-b9a3-3fd253c0cfe5", priority = 102, groups = "UC-033")
    public void withoutDescribeEntriesEditDescriptionStandsGraySayingItNeedsThatPermission() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "manageAnyEntry"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.describe")).isDisabled();
        assertThat(panelAction("entry", "entry.describe")).hasAttribute("title", Words.needs("describeEntries"));
    }

    @Test(description = "Another persons entry asks manage any entry beside describe entries before Edit description works", testName = "b178277f-8d8e-430e-acab-5ea91ed373e1", priority = 103, groups = "UC-033")
    public void anotherPersonsEntryAsksManageAnyEntryBesideDescribeEntriesBeforeEditDescriptionWorks() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "describeEntries"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.describe")).isDisabled();
        assertThat(panelAction("entry", "entry.describe")).hasAttribute("title", Words.of("ar", "expenses.notYourEntry"));
    }

    @Test(description = "A rejected entry says why in its panel and its Change reads Fix and opens the form with its amount", testName = "abf3f41b-83d1-4c15-812b-f14c234e0742", priority = 104, groups = "UC-033")
    public void aRejectedEntrySaysWhyInItsPanelAndItsChangeReadsFixAndOpensTheFormWithItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        final @NotNull String entry = kept.entryIds().get(0);
        given(Api.as(People.token(kept.manager()))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + entry + "/reject").then().statusCode(200);
        Web.on(kept, "entries");
        element("entries.row." + entry).click();
        assertThat(element("entry.reason")).hasText("Wrong amount");
        assertThat(panelAction("entry", "entry.change")).hasText(Words.of("ar", "entries.fix"));
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.amount")).hasValue("250");
    }

    @Test(description = "An approved entrys Change stays gray saying the entry is approved", testName = "a1d72453-4d74-4c41-bdbb-b90f33f9187b", priority = 105, groups = "UC-033")
    public void anApprovedEntrysChangeStaysGraySayingTheEntryIsApproved() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.change")).isDisabled();
        assertThat(panelAction("entry", "entry.change")).hasAttribute("title", Words.of("ar", "expenses.entryApproved"));
    }

    @Test(description = "A draft is sent from its panel and then waits for approval", testName = "dfd1e0dd-b64a-41a5-ab2e-a742ab727a23", priority = 106, groups = "UC-033")
    public void aDraftIsSentFromItsPanelAndThenWaitsForApproval() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.sendableDraftWith(kept, Map.of());
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        panelAction("entry", "entry.send").click();
        assertThat(element("entry.notice")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.status.chip")).hasText(Words.of("ar", "entries.pendingApproval"));
    }

    @Test(description = "Remove asks first and Cancel keeps the draft while Remove takes it out of the list", testName = "11d87653-5590-4bf6-92a9-00ac7240d9e4", priority = 107, groups = "UC-033")
    public void removeAsksFirstAndCancelKeepsTheDraftWhileRemoveTakesItOutOfTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.draftWith(kept, Map.of());
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        panelAction("entry", "entry.remove").click();
        assertThat(element("entry.askQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("entry.removeCancel").click();
        assertThat(element("entry.askQuestion")).hasCount(0);
        assertThat(element("entries.row." + draft)).isVisible();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.title")).hasText(Words.of("ar", "swipe.removed"));
        assertThat(element("entries.row." + draft)).hasCount(0);
    }

    @Test(description = "In a finished project a drafts actions stay gray saying the project is finished", testName = "650fdfed-868c-4c9d-91ff-cd88c5e37e57", priority = 108, groups = "UC-033")
    public void inAFinishedProjectADraftsActionsStayGraySayingTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.sendableDraftWith(kept, Map.of());
        Ledger.close(kept);
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        for (final @NotNull String action : List.of("entry.send", "entry.describe", "entry.remove", "entry.change")) {
            assertThat(panelAction("entry", action)).isDisabled();
            assertThat(panelAction("entry", action)).hasAttribute("title", Words.of("ar", "projects.projectFinished"));
        }
    }

    @Test(description = "Quick add stands gray for whoever may not add suppliers saying so", testName = "23e049aa-4d11-4135-99c2-72bbb7c71c09", priority = 109, groups = "UC-033")
    public void quickAddStandsGrayForWhoeverMayNotAddSuppliersSayingSo() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept, "recordEntries"), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("addEntry.quickAddOpen")).isDisabled();
        assertThat(element("addEntry.quickAddOpen")).hasAttribute("title", Words.needs("addSupplier"));
    }

    /** How many entries of kept's project its manager sees, as the API counts them. */
    private static int entriesOf(final @NotNull Ledger.Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/count").then().statusCode(200).extract().path("seen");
    }

    @Test(description = "A form whose body cannot be read is not found on Add entry, Change and Quick add, and nothing changes", testName = "a3b92cf4-ac3f-41a3-afcc-b201c5f1321c",
            priority = 110, groups = "UC-022")
    public void aFormWhoseBodyCannotBeReadIsNotFoundOnAddEntryChangeAndQuickAddAndNothingChanges() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        final @NotNull Page page = Web.on(kept, "entries");
        final @NotNull RequestOptions cut = RequestOptions.create().setHeader("Content-Type", "multipart/form-data; boundary=cut")
                .setData("--cut\r\nContent-Disposition: form-data; name=\"amount\"\r\n\r\n100");
        for (final @NotNull String address : List.of("/entry", "/entry/" + kept.entryIds().get(0), "/entry/supplier")) {
            Assert.assertEquals(page.request().post(Web.URL + address, cut).status(), 404, address);
        }
        Assert.assertEquals(entriesOf(kept), 1);
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.amount")).hasText("300.00");
    }

    /** Sends Add entry's form from page, as its browser would with the file field working, an entry of 100 described as description into kept's
     *  Excavation holding an invoice. */
    private static void sendWithAnInvoice(final @NotNull Page page, final @NotNull Ledger.Kept kept, final @NotNull String description) {
        final @NotNull FormData typed = FormData.create().set("table", Ledger.excavation(kept) + ":" + Ledger.excavationTable(kept)).set("date", Ledger.daysOf(kept).today().toString())
                .set("movement", "plus").set("amount", "100").set("description", description).set("submit", "send")
                .set("file", new FilePayload("invoice.pdf", "application/pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8)));
        Assert.assertEquals(page.request().post(Web.URL + "/entry", RequestOptions.create().setMultipart(typed)).status(), 200);
    }

    /** How many files the entry of kept's project described as description holds, as the API answers them. */
    private static int filesOf(final @NotNull Ledger.Kept kept, final @NotNull String description) {
        final @NotNull String path = "/projects/" + kept.projectId() + "/entries";
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String entry = given(Api.as(token)).get(path).then().statusCode(200).extract().path("find { it.description == '" + description + "' }.id");
        return given(Api.as(token)).get(path + "/" + entry).then().statusCode(200).extract().jsonPath().getList("attachments").size();
    }

    @Test(description = "A file sent by whoever may not attach invoices is not kept, and the entry is", testName = "bbf07211-2c9e-47fd-ba0f-51fe0aabb904", priority = 111, groups = "UC-022")
    public void aFileSentByWhoeverMayNotAttachInvoicesIsNotKeptAndTheEntryIs() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        sendWithAnInvoice(Web.on(kept, "entries"), kept, "Manager invoice");
        final @NotNull Page page = Web.on(kept, People.in(kept, "recordEntries", "chargeAnyAccount"), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("addEntry.file")).isDisabled();
        assertThat(element("addEntry.file")).hasAttribute("title", Words.needs("attachInvoices"));
        sendWithAnInvoice(page, kept, "Member invoice");
        Assert.assertEquals(filesOf(kept, "Manager invoice"), 1);
        Assert.assertEquals(filesOf(kept, "Member invoice"), 0);
    }

    @Test(description = "Quick add is refused for whoever may not add suppliers, and no supplier is added", testName = "6a9b5924-56ad-448a-aa6f-77b70db246e0", priority = 112, groups = "UC-019")
    public void quickAddIsRefusedForWhoeverMayNotAddSuppliersAndNoSupplierIsAdded() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, People.in(kept, "recordEntries"), "entries");
        final @NotNull RequestOptions quickAdd = RequestOptions.create().setForm(FormData.create().set("quickAddName", "Web supplier"));
        Assert.assertEquals(page.request().post(Web.URL + "/entry/supplier", quickAdd).status(), 403);
        Assert.assertNull(given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/suppliers").then().statusCode(200).extract()
                .path("find { it.name == 'Web supplier' }"));
    }

    @Test(description = "An entry saved after the project was finished says the project is finished, and nothing is kept", testName = "de6e511d-1f0b-4e7f-a204-c02121d92f4c",
            priority = 113, groups = "UC-022")
    public void anEntrySavedAfterTheProjectWasFinishedSaysTheProjectIsFinishedAndNothingIsKept() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        addingToExcavation(kept);
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "100");
        Ledger.close(kept);
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "projects.projectFinished"));
        assertThat(element("addEntry.description")).hasValue("Web payment");
        Assert.assertEquals(entriesOf(kept), 0);
    }

    @Test(description = "Add entry offers every active account on a partners' equity table, and on an expenses table only those the person may pay from",
            testName = "cc4debdb-ee00-496e-903d-3bea7073caec", priority = 114, groups = "UC-022")
    public void addEntryOffersEveryActiveAccountOnAPartnersEquityTableAndOnAnExpensesTableOnlyThoseThePersonMayPayFrom() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull String bank = idOf(kept, "/accounts", "Bank");
        Web.on(kept, People.in(kept, "recordEntries", "recordPartnersEquity"), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("payment.account." + bank)).hasCount(0);
        element("addEntry.table").selectOption(new SelectOption().setLabel("Partner A (رأس المال)"));
        Web.idle();
        assertThat(element("payment.account." + bank)).hasCount(1);
    }

    @Test(description = "Add entry reads an amount typed in Arabic digits", testName = "408ce274-fe1b-4842-9a39-4903d79cccdc", priority = 115, groups = "UC-022")
    public void addEntryReadsAnAmountTypedInArabicDigits() {
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "١٬٥٠٠");
        assertFalse(Web.refuses("addEntry.amount"), "an amount in Arabic digits");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("1,500.00");
    }

    @Test(description = "A contract payment past the contract's value is kept saying it goes past the value", testName = "807724ea-7abe-4034-9987-e3031c3dadf0", priority = 116, groups = "UC-022")
    public void aContractPaymentPastTheContractsValueIsKeptSayingItGoesPastTheValue() {
        Web.on(Ledger.withContract(1000), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Earthworks (Excavation)"));
        Web.idle();
        element("addEntry.amount").fill("1200");
        element("addEntry.amount").press("Tab");
        assertThat(element("addEntry.overrun")).hasText(Words.of("ar", "contractorPayments.overrun"));
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "contractorPayments.savedOverrun"));
        assertThat(element("entry.amount")).hasText("1,200.00");
    }

    @Test(description = "A contract payment sent while its figures are still loading is kept", testName = "007b58a2-613e-4f77-8420-d94c116e4a1c", priority = 117, groups = "UC-022")
    public void aContractPaymentSentWhileItsFiguresAreStillLoadingIsKept() {
        final @NotNull Page page = Web.on(Ledger.withContract(1000), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Earthworks (Excavation)"));
        Web.idle();
        final @NotNull List<Route> unanswered = new ArrayList<>();
        page.route("**/entry-figures**", unanswered::add);
        element("addEntry.amount").fill("300");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("300.00");
        Assert.assertEquals(unanswered.size(), 1, "the figures were not asked for while Send was pressed");
    }

    @Test(description = "Send for approval and Save draft stay in view at the bottom of a long Add entry, and the last field scrolls clear of them",
            testName = "bdb896c7-c0c1-4b4d-9ef2-6af436b5aa22", priority = 118, groups = "UC-022")
    public void sendAndSaveDraftStayInViewOnALongAddEntryAndTheLastFieldScrollsClearOfThem() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "entries");
        page.setViewportSize(Web.WIDTH, 500);
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertTrue((Boolean) page.evaluate("() => { const content = document.getElementById('web.content'); return content.scrollHeight > content.clientHeight; }"),
                "Add entry is longer than its tab");
        assertThat(element("addEntry.send")).isInViewport();
        assertThat(element("addEntry.draft")).isInViewport();
        element("addEntry.file").scrollIntoViewIfNeeded();
        final double fileBottom = element("addEntry.file").boundingBox().y + element("addEntry.file").boundingBox().height;
        Assert.assertTrue(fileBottom <= element("addEntry.send").boundingBox().y, "the file zone sits above the held buttons");
        assertThat(element("addEntry.send")).isInViewport();
    }

    @Test(description = "A file set on Add entry's drop zone is chosen, and the zone spans its field", testName = "68cf6d18-561b-43f7-a784-c72418cc46c3", priority = 119, groups = "UC-022")
    public void aFileSetOnAddEntrysDropZoneIsChosenAndTheZoneSpansItsField() {
        Web.on(Ledger.withNoEntries(), "entries");
        element("entries.new").click();
        final @NotNull Locator zone = element("addEntry.file");
        zone.setInputFiles(new FilePayload("invoice.pdf", "application/pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8)));
        Assert.assertEquals(zone.evaluate("zone => zone.files[0].name"), "invoice.pdf");
        Assert.assertEquals(zone.boundingBox().width, element("addEntry.file.label").locator("xpath=..").boundingBox().width, 1.0);
    }

    @Test(description = "The file zone's hint names the picture and PDF sizes the configuration allows", testName = "6eb102ae-3369-4225-b82c-d5a1bef88992", priority = 120, groups = "UC-022")
    public void theFileZonesHintNamesThePictureAndPdfSizesTheConfigurationAllows() {
        Web.on(Ledger.withNoEntries(), "entries");
        element("entries.new").click();
        final @NotNull String hint = Words.of("ar", "attachments.fileLimits");
        assertThat(element("addEntry.fileLimits")).hasText(hint);
        assertTrue(hint.contains(" " + megabytes("pictureLimitBytes") + " ") && hint.contains(" " + megabytes("fileLimitBytes") + " "), hint);
    }

    /** The configuration's size under key in megabytes of a million bytes, as the web's hint writes it: 1000000 is 1, 2500000 is 2.5. */
    private static @NotNull String megabytes(final @NotNull String key) {
        return new BigDecimal(Limits.of(key)).movePointLeft(6).stripTrailingZeros().toPlainString();
    }

    @Test(description = "An invoice kept by a refused entry is sent with it once the entry is put right", testName = "61d4f79e-ae20-4dc5-8261-cb95ffc509ab", priority = 121, groups = "UC-022")
    public void anInvoiceKeptByARefusedEntryIsSentWithItOnceTheEntryIsPutRight() {
        addingToExcavation(Ledger.withNoEntries());
        element("addEntry.file").setInputFiles(new FilePayload("invoice.pdf", "application/pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8)));
        element("addEntry.description").fill("Web invoice");
        typeAmount("plus", "0");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.invalidAmount"));
        assertThat(element("addEntry.fileKept")).hasText("invoice.pdf");
        element("addEntry.amount").fill("900");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.file.0")).hasText("invoice.pdf");
    }

    @Test(description = "Add entry says no account is offered when the payment method chosen pays from none the person may use", testName = "91711553-1ee8-4d97-826b-c0c7f3513d5a", priority = 122,
            groups = "UC-022")
    public void addEntrySaysNoAccountIsOfferedWhenThePaymentMethodChosenPaysFromNoneThePersonMayUse() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String oldSafe = withAccount(kept, "Old safe");
        final @NotNull String cheque = withMethod(kept, "Cheque", List.of(oldSafe));
        given(Api.as(People.token(kept.manager()))).post("/projects/" + kept.projectId() + "/accounts/" + oldSafe + "/disable").then().statusCode(200);
        addingToExcavation(kept);
        paidBy(cheque);
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "100");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.accountNotOffered"));
    }

    @Test(description = "A number column's value is sent with the entry and Change brings it back at two decimals (the owner, 28 Dec 2026)", testName = "0dbc9c66-df6d-4be2-80ac-e8a64c50156c",
            priority = 123, groups = "UC-022")
    public void aNumberColumnsValueIsSentWithTheEntryAndChangeBringsItBackAtTwoDecimals() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String load = Ledger.withColumn(kept, "Truck load", "number", false);
        addingToExcavation(kept);
        element("addEntry.description").fill("Web load");
        typeAmount("plus", "100");
        element("addEntry.column." + load).fill("12.5");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.column." + load)).hasValue("12.50");
    }

    @Test(description = "A payment on a contract of no value says its value is not set and draws no bar, and an amount that is no number is refused by its address", testName = "7c8574b1-a4a7-496b-8fa6-fe3f7cfdbb01",
            priority = 124, groups = "UC-022")
    public void aPaymentOnAContractOfNoValueSaysItsValueIsNotSetAndDrawsNoBarAndAnAmountThatIsNoNumberIsRefusedByItsAddress() {
        final @NotNull Page page = Web.on(Ledger.withContract(0), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Earthworks (Excavation)"));
        assertThat(element("addEntry.value")).hasText(Words.of("ar", "contracts.valueNotSet"));
        assertThat(element("addEntry.remaining")).hasCount(0);
        assertThat(element("addEntry.progress")).hasCount(0);
        final @NotNull String refused = page.request().post(Web.URL + "/entry", RequestOptions.create().setForm(FormData.create().set("amount", "abc"))).text();
        assertTrue(refused.contains(Words.of("ar", "expenses.invalidAmount")), refused);
    }

    @Test(description = "Quick add takes a search of digits as the VAT number, and a supplier with no name is refused by its address", testName = "88dc3a1f-ce01-4a80-8fd3-f78f627a0668",
            priority = 125, groups = "UC-019")
    public void quickAddTakesASearchOfDigitsAsTheVatNumberAndASupplierWithNoNameIsRefusedByItsAddress() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        element("addEntry.supplierSearch").fill("300000000000003");
        element("addEntry.quickAddOpen").click();
        assertThat(element("addEntry.quickAddVatNumber")).hasValue("300000000000003");
        assertThat(element("addEntry.quickAddName")).hasValue("");
        final @NotNull String refused = page.request().post(Web.URL + "/entry/supplier",
                RequestOptions.create().setForm(FormData.create().set("quickAddName", "").set("quickAddVatNumber", "300000000000003"))).text();
        assertTrue(refused.contains(Words.of("ar", "suppliers.invalidName")), refused);
    }

    @Test(description = "Show more after an entry the project does not hold, and Show more and the count outside a project, are refused by their addresses",
            testName = "8606ce71-45a8-43f6-bc38-9729d38838bc", priority = 126, groups = "UC-028")
    public void showMoreAfterAnEntryTheProjectDoesNotHoldAndShowMoreAndTheCountOutsideAProjectAreRefusedByTheirAddresses() {
        final @NotNull Page managers = Web.on(Ledger.withEntries(List.of(), List.of(100)), "entries");
        Assert.assertEquals(managers.request().get(Web.URL + "/entries-more?before=" + UUID.randomUUID()).status(), 404);
        final @NotNull Page outside = Web.page();
        Web.signIn(People.newcomer());
        Assert.assertEquals(outside.request().get(Web.URL + "/entries-more").status(), 404);
        Assert.assertEquals(outside.request().get(Web.URL + "/entries-count").status(), 404);
    }

    @Test(description = "An entry's action is refused by its address: one there is none of, one without its permission, an entry the project does not hold, a description too long, and any action once the project is finished",
            testName = "a4eb1b87-c3be-4b31-aae4-a1ca77f31ec3", priority = 127, groups = "UC-022")
    public void anEntrysActionIsRefusedByItsAddressNoneOfItWithoutItsPermissionAnEntryTheProjectDoesNotHoldADescriptionTooLongAndOnceTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String approved = kept.entryIds().getFirst();
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull Page member = Web.on(kept, People.in(kept), "entries");
        Assert.assertEquals(member.request().post(Web.URL + "/entry/" + approved + "/approve").status(), 403);
        final @NotNull Page managers = Web.on(kept, "entries");
        Assert.assertEquals(managers.request().post(Web.URL + "/entry/" + approved + "/archive").status(), 404);
        assertTrue(managers.request().post(Web.URL + "/entry/" + elsewhere + "/send").text().contains(Words.of("ar", "approvals.unknownEntry")), "send");
        assertTrue(managers.request().post(Web.URL + "/entry/" + elsewhere + "/approve").text().contains(Words.of("ar", "approvals.unknownEntry")), "approve");
        final @NotNull String tooLong = "d".repeat(Integer.parseInt(Limits.of("entryDescriptionMaxLength")) + 1);
        assertTrue(managers.request().post(Web.URL + "/entry/" + approved + "/describe", RequestOptions.create().setForm(FormData.create().set("description", tooLong)))
                .text().contains(Words.of("ar", "expenses.invalidDescription")), "describe");
        Ledger.close(kept);
        assertTrue(managers.request().post(Web.URL + "/entry/" + approved + "/approve").text().contains(Words.of("ar", "projects.projectFinished")), "finished");
    }

    @Test(description = "The kind filter counts more than two chosen, and the period says from or until a date alone", testName = "cde5004c-963c-46eb-88e8-57a881db2fbd", priority = 128, groups = "UC-028")
    public void theKindFilterCountsMoreThanTwoChosenAndThePeriodSaysFromOrUntilADateAlone() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "entries");
        Web.openSearch("entries");
        element("entries.filter").click();
        element("entries.kindChoice.label").click();
        for (final @NotNull String kind : List.of("purchase", "contractorPayment", "revenue")) {
            element("entries.kind." + kind).click();
        }
        page.keyboard().press("Escape");
        assertThat(element("entries.kindChoice.chosen")).hasText(Words.of("ar", "filters.chosenCount").replace("{0}", "3"));
        final @NotNull LocalDate day = LocalDate.now().minusDays(40);
        final @NotNull String said = day.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        for (final @NotNull List<String> typed : List.of(List.of("entries.from", "filters.since"), List.of("entries.to", "filters.until"))) {
            element("entries.filter").click();
            element("entries.period.label").click();
            element("entries.from").fill("");
            element("entries.to").fill("");
            element(typed.get(0)).fill(day.toString());
            page.keyboard().press("Escape");
            assertThat(element("entries.period.chosen")).hasText(Words.of("ar", typed.get(1)).replace("{0}", said));
        }
    }

    @Test(description = "Another one's entry has Remove gray saying it is not theirs", testName = "c95b1d4c-3d36-4984-a54f-d1e9cd4e653d", priority = 129, groups = "UC-033")
    public void anotherOnesEntryHasRemoveGraySayingItIsNotTheirs() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        Web.on(kept, People.in(kept, "deleteEntries"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.remove")).isDisabled();
        assertThat(panelAction("entry", "entry.remove")).hasAttribute("title", Words.of("ar", "expenses.notYourEntry"));
    }

    @Test(description = "A member taking away another one's entry by its address is told it is not theirs", testName = "3a1d6436-7a95-4497-958c-9aa6f7db817f", priority = 130, groups = "UC-033")
    public void aMemberTakingAwayAnotherOnesEntryByItsAddressIsToldItIsNotTheirs() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        final @NotNull String entry = kept.entryIds().get(0);
        assertTrue(member.request().post(Web.URL + "/entry/" + entry + "/remove").text().contains(Words.of("ar", "entries.notYours")));
        Assert.assertEquals(entriesOf(kept), 1);
    }

    @Test(description = "Add entry in a project with no table says no table matches", testName = "b67d77ce-0c01-4a7f-9dbc-e0eba03a4c78", priority = 131, groups = "UC-022")
    public void addEntryInAProjectWithNoTableSaysNoTableMatches() {
        Web.on(Ledger.empty(), "entries");
        element("entries.new").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "entries.noTableMatch"));
        assertThat(element("addEntry.amount")).hasCount(0);
    }

    @Test(description = "A member with no account to pay from is told so and cannot send", testName = "547fc547-ee49-4a02-bcf7-3152859d1d12", priority = 132, groups = "UC-022")
    public void aMemberWithNoAccountToPayFromIsToldSoAndCannotSend() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept, "recordEntries"), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("payment.noAccount")).hasText(Words.of("ar", "expenses.noAccount"));
        element("addEntry.description").fill("Web payment");
        typeAmount("plus", "100");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.requiredColumnMissing"));
        assertThat(element("entry.amount")).hasCount(0);
    }

    @Test(description = "An approved entry's form sent again is refused as approved and changes nothing", testName = "6d72a9ca-740b-49a4-b06c-f6230cad8a4e", priority = 133, groups = "UC-033")
    public void anApprovedEntrysFormSentAgainIsRefusedAsApprovedAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(300), List.of());
        final @NotNull Page page = Web.on(kept, "entries");
        final @NotNull FormData typed = FormData.create().set("table", Ledger.excavation(kept) + ":" + Ledger.excavationTable(kept)).set("date", Ledger.daysOf(kept).today().toString())
                .set("movement", "plus").set("amount", "100").set("description", "Changed").set("submit", "send")
                .set("lastChange", String.valueOf(Ledger.entryOf(kept, kept.entryIds().get(0)).getLong("lastChange") - 1));
        final @NotNull String refused = page.request().post(Web.URL + "/entry/" + kept.entryIds().get(0), RequestOptions.create().setMultipart(typed)).text();
        assertTrue(refused.contains(Words.of("ar", "expenses.entryApproved")), refused);
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.amount")).hasText("300.00");
    }

    @Test(description = "Add entry ticks no account of two a method pays from, and the only one when it pays from one", testName = "62ba322f-46ac-4e5a-bb22-6f6691f5f968", priority = 134,
            groups = "UC-022")
    public void addEntryTicksNoAccountOfTwoAMethodPaysFromAndTheOnlyOneWhenItPaysFromOne() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String bank = idOf(kept, "/accounts", "Bank");
        final @NotNull String siteSafe = withAccount(kept, "Site safe");
        final @NotNull String transfer = withMethod(kept, "Transfer", List.of(bank, siteSafe));
        final @NotNull String cheque = withMethod(kept, "Cheque", List.of(siteSafe));
        addingToExcavation(kept);
        paidBy(transfer);
        assertThat(element("payment.account." + bank + ".input")).not().isChecked();
        assertThat(element("payment.account." + siteSafe + ".input")).not().isChecked();
        paidBy(cheque);
        assertThat(element("payment.account." + siteSafe + ".input")).isChecked();
    }

    @Test(description = "An approved entry removed offers Undo which brings it back to its place in the list", testName = "f4f6b187-8b4b-4e43-b0d4-e7fcad36f3d4", priority = 135, groups = "UC-033")
    public void anApprovedEntryRemovedOffersUndoWhichBringsItBackToItsPlaceInTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Ledger.give(kept, "restoreEntries");
        final @NotNull String removed = kept.entryIds().get(1);
        Web.on(kept, "entries");
        element("entries.row." + removed).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.title")).hasText(Words.of("ar", "swipe.removed"));
        assertThat(element("entries.row." + removed)).isHidden();
        assertThat(element("entry.undo")).hasText(Words.of("ar", "common.undo"));
        element("entry.undo").click();
        assertThat(element("entries.row." + removed)).isVisible();
        assertThat(element("entry.undo")).hasCount(0);
        Assert.assertEquals(entriesOf(kept), 2);
    }

    @Test(description = "Undo after removing an approved entry is gone six seconds later", testName = "15073820-dddc-4069-91fb-aa9563b58f84", priority = 136, groups = "UC-033")
    public void undoAfterRemovingAnApprovedEntryIsGoneSixSecondsLater() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Ledger.give(kept, "restoreEntries");
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.undo")).isVisible();
        assertThat(element("entry.undo")).isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(8000));
    }

    @Test(description = "Undo stays gray saying the permission it needs for whoever may remove an approved entry but not restore it", testName = "7343bb06-e1e6-4674-9fd0-9ee29ec23f46", priority = 137, groups = "UC-033")
    public void undoStaysGraySayingThePermissionItNeedsForWhoeverMayRemoveAnApprovedEntryButNotRestoreIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.undo")).isDisabled();
        assertThat(element("entry.undo")).hasAttribute("title", Words.needs("restoreEntries"));
        Assert.assertEquals(entriesOf(kept), 0);
    }
}
