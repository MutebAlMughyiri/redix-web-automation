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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertFalse;
import static redix.support.Ledger.entriesOf;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Add entry (redix-api #166, UC-022) and Quick add supplier in it (UC-019), on a new manager's project of entries made through the API. */
public class AddEntryTest {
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

    @Test(description = "Add entry asked to carry an invoice of a table the person no longer sees names no file", testName = "40131e74-a25f-49e6-8cb8-3f628d0a254c", priority = 101,
            groups = "UC-022")
    public void addEntryAskedToCarryAnInvoiceOfATableThePersonNoLongerSeesNamesNoFile() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String tables = path + "/items/" + Ledger.excavation(kept) + "/tables";
        final @NotNull List<Map<String, Object>> columns = given(Api.as(token)).get(tables).then().statusCode(200).extract().jsonPath().<Map<String, Object>>getList("[0].columns")
                .stream().map(column -> Map.of("columnId", column.get("columnId"), "isRequired", column.get("isRequired"))).toList();
        given(Api.as(token)).body(Map.of("name", "Second", "columns", columns)).post(tables).then().statusCode(201);
        final @NotNull String invoice = given(Api.as(token)).contentType("multipart/form-data").multiPart("file", "seen-invoice.pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8), "application/pdf")
                .post(path + "/attachments").then().statusCode(201).extract().path("id");
        given(Api.as(token)).body(Map.of("attachmentId", invoice)).post(path + "/entries/" + kept.entryIds().get(0) + "/invoice").then().statusCode(200);
        final @NotNull People.Person person = People.in(kept, "recordEntries");
        final @NotNull Page page = Web.atHome(kept, person);
        Assert.assertTrue(page.request().get(Web.URL + "/tab/addEntry?attachment=" + invoice).text().contains("seen-invoice.pdf"), "Add entry carries the invoice of a table the person sees");
        People.untick(kept, person, Ledger.excavationTable(kept));
        final @NotNull String form = page.request().get(Web.URL + "/tab/addEntry?attachment=" + invoice).text();
        Assert.assertTrue(form.contains("id=\"addEntry.file\""), "Add entry draws its file field on the table the person still sees");
        Assert.assertFalse(form.contains("seen-invoice.pdf"), "Add entry names no file of a table the person no longer sees");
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
}
