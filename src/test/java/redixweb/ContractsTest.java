// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static io.restassured.RestAssured.given;
import io.restassured.path.json.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import redix.support.Api;
import redix.support.Attachments;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.SelectOption;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;
import java.util.stream.IntStream;
import java.util.Set;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Contracts and a contract in the details panel (redix-api #170, UC-020), on a new manager's project made through the API. */
public class ContractsTest {
    /** The row of the contract named Earthworks, the only one the ledger makes. */
    private static @NotNull Locator earthworks(final @NotNull Page page) {
        return page.locator("[id^='contracts.row.']").filter(new Locator.FilterOptions().setHasText("Earthworks"));
    }

    /** Pays Earthworks amount from kept's bank account through the API, outside the contract when outside, sent for approval when sent, otherwise a draft;
     *  the entry's id. */
    private static @NotNull String paid(final @NotNull Ledger.Kept kept, final int amount, final boolean sent, final boolean outside) {
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull JsonPath contracts = given(Api.as(token)).get(path + "/contracts").then().statusCode(200).extract().jsonPath();
        final @NotNull String id = UUID.randomUUID().toString();
        given(Api.as(token)).body(Map.of("id", id, "itemId", contracts.getString("[0].itemId"), "tableId", contracts.getString("[0].id"),
                "date", LocalDate.now().minusDays(1).toString(), "amount", amount, "movement", "plus", "description", "Cement", "submit", sent, "isOutsideContract", outside,
                "accountId", given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.type == 'bank' }.id"))).post(path + "/entries")
                .then().statusCode(201);
        return id;
    }

    @Test(description = "Contracts lists a contract with its value, paid and remaining, and its panel says it has not started", testName = "c235adad-421a-47a6-b19e-887ded11c894", priority = 1, groups = "UC-020")
    public void contractsListsAContractWithItsValuePaidAndRemainingAndItsPanelSaysItHasNotStarted() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        final @NotNull Locator row = earthworks(page);
        assertThat(row.locator("[id^='contracts.valueOf.']")).hasText("100.00");
        assertThat(row.locator("[id^='contracts.paid.']")).hasText("0.00");
        assertThat(row.locator("[id^='contracts.remaining.']")).hasText("100.00");
        row.click();
        assertThat(element("contract.title")).hasText("Earthworks");
        assertThat(element("contract.standing")).hasText(Words.of("ar", "contracts.notStarted"));
    }

    @Test(description = "A contract disabled from its panel stays in Contracts, said disabled, and Enable brings it back", testName = "426e87ca-83b7-4db0-8fc7-8e42b49fe307", priority = 2, groups = "UC-020")
    public void aContractDisabledFromItsPanelStaysInContractsSaidDisabledAndEnableBringsItBack() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.disable").click();
        assertThat(earthworks(page)).containsText(Words.of("ar", "contracts.disabled"));
        panelAction("contract", "contracts.enable").click();
        assertThat(panelAction("contract", "contracts.disable")).isVisible();
    }

    @Test(description = "A contract's form asks its name and no contractor, and a name another table of its item has is refused with its words",
            testName = "e0303063-8067-4d9c-a070-b4329c7b779d", priority = 3, groups = "UC-018")
    public void aContractsFormAsksItsNameAndNoContractorAndANameAnotherTableOfItsItemHasIsRefusedWithItsWords() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        assertThat(element("contracts.tableName")).hasValue("Earthworks");
        assertThat(element("contracts.tableName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertThat(page.locator("[id^='contracts.contractor'], [id^='contracts.openValue']")).hasCount(0);
        element("contracts.tableName").fill("Excavation");
        element("contract.save").click();
        assertThat(element("contract.refusal")).hasText(Words.of("ar", "contracts.tableNameTaken"));
        element("contracts.tableName").fill("Main works");
        element("contract.save").click();
        assertThat(element("contract.title")).hasText("Main works");
        assertThat(page.locator("[id^='contracts.name.']")).hasText("Main works");
    }

    @Test(description = "A contract's item is chosen among the items of the expenses only", testName = "873d332b-7205-4889-a02a-9e61811afdd6", priority = 4, groups = "UC-018")
    public void aContractsItemIsChosenAmongTheItemsOfTheExpensesOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Villa sales", "side", "revenue", "tables", List.of())).post("/projects/" + kept.projectId() + "/items")
                .then().statusCode(201);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        assertThat(element("contracts.item")).isVisible();
        assertThat(page.locator("[id^='contracts.item.option.']").filter(new Locator.FilterOptions().setHasText("Villa sales"))).hasCount(0);
        assertThat(page.locator("[id^='contracts.item.option.']:not([id$='.none'])").filter(new Locator.FilterOptions().setHasText("Excavation"))).hasCount(1);
    }

    @Test(description = "A contract's value takes two decimals at most and left empty the contract has none", testName = "f9d506a5-d20b-4c9b-bc82-04327fa7f99a", priority = 5, groups = "UC-018")
    public void aContractsValueTakesTwoDecimalsAtMostAndLeftEmptyTheContractHasNone() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.value").fill("1.234");
        assertTrue(Web.refuses("contracts.value"), "three decimals");
        element("contracts.value").fill("");
        assertFalse(Web.refuses("contracts.value"), "an empty value");
        element("contract.save").click();
        assertThat(element("contract.standing")).hasText(Words.of("ar", "contracts.noValue"));
        assertThat(earthworks(page).locator("[id^='contracts.valueOf.']")).hasText(Words.of("ar", "contracts.valueNotSet"));
    }

    @Test(description = "A contract's unit price is never below zero nor more than two decimals", testName = "70c238d0-da9b-473d-88a5-ec102e060649", priority = 6, groups = "UC-018")
    public void aContractsUnitPriceIsNeverBelowZeroNorMoreThanTwoDecimals() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.unitPrice").fill("-5");
        assertTrue(Web.refuses("contracts.unitPrice"), "a minus");
        element("contracts.unitPrice").fill("1.234");
        assertTrue(Web.refuses("contracts.unitPrice"), "three decimals");
        element("contracts.unitPrice").fill("12.5");
        assertFalse(Web.refuses("contracts.unitPrice"), "a price");
    }

    @Test(description = "A contract's quantity is never below zero nor more than two decimals", testName = "3b8c8ce2-6cdb-4d90-9f0b-3fac25f08874", priority = 7, groups = "UC-018")
    public void aContractsQuantityIsNeverBelowZeroNorMoreThanTwoDecimals() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.quantity").fill("-1");
        assertTrue(Web.refuses("contracts.quantity"), "a minus");
        element("contracts.quantity").fill("1.234");
        assertTrue(Web.refuses("contracts.quantity"), "three decimals");
        element("contracts.quantity").fill("4");
        assertFalse(Web.refuses("contracts.quantity"), "a quantity");
    }

    @Test(description = "A contract's notes hold the API's longest notes", testName = "5d59af93-db61-40fd-bac5-5a0d08857ff7", priority = 8, groups = "UC-018")
    public void aContractsNotesHoldTheApisLongestNotes() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        assertThat(element("contracts.notes")).hasAttribute("maxlength", Limits.of("contractNotesMaxLength"));
    }

    @Test(description = "A contract with a payment still offers its item, and moves to another with it", testName = "5db88bde-f36d-45ed-978c-a55f7ff506e5", priority = 9, groups = "UC-020")
    public void aContractWithAPaymentStillOffersItsItemAndMovesToAnotherWithIt() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        paid(kept, 40, false, false);
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Plumbing", "side", "expenses", "tables", List.of())).post("/projects/" + kept.projectId() + "/items")
                .then().statusCode(201);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.item").selectOption(new SelectOption().setLabel("Plumbing"));
        element("contract.save").click();
        assertThat(element("contract.item")).hasText("Plumbing");
        assertThat(earthworks(page).locator("[id^='contracts.item.']")).hasText("Plumbing");
    }

    @Test(description = "Add entry on a contract asks no supplier even when its table ticks the supplier", testName = "0c8411db-8ed2-4c65-a80b-7c433d3ffeaa", priority = 10, groups = "UC-020")
    public void addEntryOnAContractAsksNoSupplierEvenWhenItsTableTicksTheSupplier() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Map<String, Object> supplier = Map.of("columnId", Ledger.columns(kept).getString("find { it.holds == 'supplier' }.id"), "isRequired", false);
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Contractor Z", "isContract", true, "value", 1000, "columns", List.of(supplier)))
                .post("/projects/" + kept.projectId() + "/items/" + Ledger.excavation(kept) + "/tables").then().statusCode(201);
        Web.on(kept, "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("addEntry.supplier.label")).isVisible();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Contractor Z (Excavation)"));
        Web.idle();
        assertThat(element("addEntry.supplier.label")).hasCount(0);
    }

    @Test(description = "A contract whose table is unticked for the person leaves Contracts, and its panel is not found", testName = "c4a21f48-949b-4702-b292-cd6984f8ac21", priority = 11,
            groups = "UC-020")
    public void aContractWhoseTableIsUntickedForThePersonLeavesContractsAndItsPanelIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull People.Person reader = People.in(kept, "seeContracts", "seeContractReports");
        final @NotNull Page page = Web.on(kept, reader, "contracts");
        final @NotNull String contract = earthworks(page).getAttribute("id").substring("contracts.row.".length());
        People.untick(kept, reader, contract);
        final @NotNull Page again = Web.on(kept, reader, "contracts");
        assertThat(earthworks(again)).hasCount(0);
        assertEquals(again.request().get(Web.URL + "/details/contract/" + contract).status(), 404);
    }

    @Test(description = "Without see contract reports a contracts PDF and Excel stay gray saying so and its file is refused", testName = "2987988a-bce4-44c5-9b43-b680de886b92", priority = 12, groups = "UC-020")
    public void withoutSeeContractReportsAContractsPdfAndExcelStayGraySayingSoAndItsFileIsRefused() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull Page page = Web.on(kept, People.in(kept, "seeContracts", "downloadReports"), "contracts");
        final @NotNull String contract = earthworks(page).getAttribute("id").substring("contracts.row.".length());
        earthworks(page).click();
        assertThat(panelAction("contract", "contracts.file.pdf")).isDisabled();
        assertThat(panelAction("contract", "contracts.file.excel")).isDisabled();
        assertThat(panelAction("contract", "contracts.file.pdf")).hasAttribute("title", Words.needs("seeContractReports"));
        Assert.assertEquals(page.request().get(Web.URL + "/report-file/contract/" + contract + "/pdf").status(), 403);
    }

    @Test(description = "A contracts documents are kept through a refused form and its panel hands each over", testName = "af11179e-cb3d-4cdf-92bc-22e4bc1cfa53", priority = 13, groups = "UC-020")
    public void aContractsDocumentsAreKeptThroughARefusedFormAndItsPanelHandsEachOver() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.documents").setInputFiles(new FilePayload("scope.txt", "text/plain", "Scope of works".getBytes(StandardCharsets.UTF_8)));
        element("contracts.tableName").fill("Excavation");
        element("contract.save").click();
        assertThat(element("contract.refusal")).hasText(Words.of("ar", "contracts.tableNameTaken"));
        assertThat(page.locator("[id^='contracts.added.']")).hasText("scope.txt");
        element("contracts.tableName").fill("Earthworks");
        element("contract.save").click();
        final @NotNull Locator document = page.locator("a[id^='contract.document.']");
        assertThat(document).hasText("scope.txt");
        Assert.assertEquals(page.waitForDownload(document::click).suggestedFilename(), "scope.txt");
    }

    @Test(description = "A contracts documents stand gray for whoever may not attach them saying so", testName = "e4c4409b-e056-45db-9446-c6212b29529f", priority = 14, groups = "UC-020")
    public void aContractsDocumentsStandGrayForWhoeverMayNotAttachThemSayingSo() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        Web.on(kept, People.in(kept, "addContracts"), "contracts");
        element("contracts.add").click();
        assertThat(element("contracts.documents")).isDisabled();
        assertThat(element("contracts.documents")).hasAttribute("title", Words.needs("attachContractDocuments"));
    }

    @Test(description = "A contracts form sending several documents at once keeps every one", testName = "b6f1d3a2-5c84-4e1f-9a37-2d0c8e4b7f15", priority = 15, groups = "UC-020")
    public void aContractsFormSendingSeveralDocumentsAtOnceKeepsEveryOne() {
        final @NotNull Page page = Web.on(Ledger.withContract(100), "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.documents").setInputFiles(new FilePayload[] {new FilePayload("scope.txt", "text/plain", "Scope of works".getBytes(StandardCharsets.UTF_8)),
                new FilePayload("drawings.txt", "text/plain", "Drawings".getBytes(StandardCharsets.UTF_8))});
        element("contract.save").click();
        final @NotNull Locator documents = page.locator("a[id^='contract.document.']");
        assertThat(documents).hasCount(2);
        for (final @NotNull String name : List.of("scope.txt", "drawings.txt")) {
            assertThat(documents.filter(new Locator.FilterOptions().setHasText(name))).hasCount(1);
        }
    }

    @Test(description = "A contracts form whose second document is too large leaves neither file on disk", testName = "f306a9e5-9d31-4d4b-81fa-a6d226dc975c", priority = 16, groups = "UC-020")
    public void aContractsFormWhoseSecondDocumentIsTooLargeLeavesNeitherFileOnDisk() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.documents").setInputFiles(new FilePayload[] {new FilePayload("scope.txt", "text/plain", "Scope of works".getBytes(StandardCharsets.UTF_8)),
                new FilePayload("survey.bin", "application/octet-stream", new byte[Integer.parseInt(Limits.of("fileLimitBytes")) + 1])});
        element("contract.save").click();
        assertThat(element("contract.refusal")).hasText(Words.of("ar", "attachments.fileTooLarge"));
        Assert.assertEquals(Attachments.of(kept.projectId()), List.of());
        element("contracts.documents").setInputFiles(new FilePayload("scope.txt", "text/plain", "Scope of works".getBytes(StandardCharsets.UTF_8)));
        element("contract.save").click();
        assertThat(page.locator("a[id^='contract.document.']")).hasText("scope.txt");
        Assert.assertEquals(Attachments.of(kept.projectId()).size(), 1, "the one file kept, where the refused form left none");
    }

    @Test(description = "Contracts' filter counts every contract, those past their value and those with none, and the one chosen narrows the list",
            testName = "3904080a-7aa2-4403-9ad9-b138d4d41e85", priority = 17, groups = "UC-020")
    public void contractsFilterCountsEveryContractThosePastTheirValueAndThoseWithNoneAndTheOneChosenNarrowsTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        given(Api.as(People.token(kept.manager()))).body(Map.of("entryIds", List.of(paid(kept, 150, true, false)))).post("/projects/" + kept.projectId() + "/entries/approve")
                .then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "contracts");
        Web.openSearch("contracts");
        element("contracts.filter").click();
        element("contracts.filterChoice.label").click();
        assertThat(element("contracts.filter.all")).hasText(Words.of("ar", "contracts.filterAll") + " · 1");
        assertThat(element("contracts.filter.overrun")).hasText(Words.of("ar", "contracts.filterOverrun") + " · 1");
        assertThat(element("contracts.filter.noValue")).hasText(Words.of("ar", "contracts.filterNoValue") + " · 0");
        assertThat(earthworks(page)).isVisible();
        element("contracts.filter.noValue").click();
        page.keyboard().press("Escape");
        assertThat(element("contracts.empty")).hasText(Words.of("ar", "contracts.empty"));
    }

    @Test(description = "A contract's panel says what waits and what will remain once it is approved, and its unit price by its quantity or alone",
            testName = "89d95651-4aac-41cb-b354-cdeb0f976db1", priority = 18, groups = "UC-020")
    public void aContractsPanelSaysWhatWaitsAndWhatWillRemainOnceItIsApprovedAndItsUnitPriceByItsQuantityOrAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        paid(kept, 40, true, false);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        assertThat(element("contract.pending")).hasText(Words.of("ar", "contracts.pending") + " 40.00 · 60.00 " + Words.of("ar", "contracts.afterApproval"));
        panelAction("contract", "contracts.edit").click();
        element("contracts.unitPrice").fill("25");
        element("contracts.quantity").fill("4");
        element("contract.save").click();
        assertThat(element("contract.terms")).hasText("25.00 × 4.00");
        panelAction("contract", "contracts.edit").click();
        element("contracts.quantity").fill("");
        element("contract.save").click();
        assertThat(element("contract.terms")).hasText("25.00");
    }

    @Test(description = "A contract the project does not hold, an action there is none of, New contract without adding contracts and an action without its permission are refused by their addresses",
            testName = "606ee176-b6fd-492f-9b8b-55138e713e7c", priority = 19, groups = "UC-020")
    public void aContractTheProjectDoesNotHoldAnActionThereIsNoneOfNewContractWithoutAddingContractsAndAnActionWithoutItsPermissionAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull Page managers = Web.on(kept, "contracts");
        final @NotNull String contract = earthworks(managers).getAttribute("id").substring("contracts.row.".length());
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        Assert.assertEquals(managers.request().get(Web.URL + "/details/contract/" + elsewhere).status(), 404);
        Assert.assertEquals(managers.request().post(Web.URL + "/contract/" + elsewhere + "/disable").status(), 404);
        Assert.assertEquals(managers.request().post(Web.URL + "/contract/" + contract + "/archive").status(), 404);
        final @NotNull Page seer = Web.on(kept, People.in(kept, "seeContracts"), "contracts");
        Assert.assertEquals(seer.request().get(Web.URL + "/details/contract/new").status(), 404);
        Assert.assertEquals(seer.request().post(Web.URL + "/contract/" + contract + "/disable").status(), 403);
        earthworks(seer).click();
        assertThat(panelAction("contract", "contracts.disable")).isVisible();
    }

    @Test(description = "A contract with no value says what waits without what will remain, and its report says its value is not set", testName = "68c6b598-29a0-42fc-a462-07e6a8a5f695", priority = 20, groups = "UC-020")
    public void aContractWithNoValueSaysWhatWaitsWithoutWhatWillRemainAndItsReportSaysItsValueIsNotSet() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(0);
        given(Api.as(People.token(kept.manager()))).body(Map.of("entryIds", List.of(paid(kept, 60, true, false)))).post("/projects/" + kept.projectId() + "/entries/approve")
                .then().statusCode(200);
        paid(kept, 40, true, false);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        assertThat(element("contract.pending")).containsText(Words.of("ar", "contracts.pending"));
        assertThat(element("contract.pending")).not().containsText(Words.of("ar", "contracts.afterApproval"));
        panelAction("contract", "contract.report").click();
        final @NotNull Locator line = page.locator("[id^='itemReport.contract.']");
        assertThat(line).containsText(Words.of("ar", "reports.valueNotSet"));
        assertThat(line).not().containsText(Words.of("ar", "reports.remaining"));
    }

    @Test(description = "A contract's report says its value, what was paid and what remains, and is refused to whoever may not see contract reports", testName = "4fd0b859-b13f-4b6f-8a76-0b1129707510", priority = 21, groups = "UC-020")
    public void aContractsReportSaysItsValueWhatWasPaidAndWhatRemainsAndIsRefusedToWhoeverMayNotSeeContractReports() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull Page page = Web.on(kept, "contracts");
        earthworks(page).click();
        panelAction("contract", "contract.report").click();
        final @NotNull Locator line = page.locator("[id^='itemReport.contract.']");
        assertThat(line).containsText(Words.of("ar", "reports.contractValue"));
        assertThat(line).containsText(Words.of("ar", "reports.remaining"));
        final @NotNull String contract = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/contracts").then().statusCode(200).extract()
                .path("[0].id");
        final @NotNull Page member = Web.atHome(kept, People.in(kept, "seeItemReports"));
        assertTrue(member.request().get(Web.URL + "/tab/itemReport?contract=" + contract).text().contains(Words.needs("seeContractReports")));
    }

    @Test(description = "Change of a contract payment made outside the contract opens with it outside", testName = "6355d8e2-aa5c-4c89-9457-0497682bee5a", priority = 22, groups = "UC-033")
    public void changeOfAContractPaymentMadeOutsideTheContractOpensWithItOutside() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull String payment = paid(kept, 40, true, true);
        Web.on(kept, "entries");
        element("entries.row." + payment).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.title")).hasText(Words.of("ar", "entries.edit"));
        assertThat(element("addEntry.outside.input")).isChecked();
        assertThat(element("addEntry.inside.input")).not().isChecked();
    }

    @Test(description = "A finished project's contract is not disabled, saying the project is finished", testName = "67c053cf-e0aa-4cd5-a0e7-883c2a6ed5b4", priority = 23, groups = "UC-020")
    public void aFinishedProjectsContractIsNotDisabledSayingTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull String contract = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/contracts").then().statusCode(200).extract()
                .path("[0].id");
        final @NotNull Page page = Web.atHome(kept);
        Ledger.close(kept);
        assertTrue(page.request().post(Web.URL + "/contract/" + contract + "/disable").text().contains(Words.of("ar", "projects.projectFinished")));
        assertEquals(given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/contracts").then().statusCode(200).extract()
                .<Boolean>path("[0].isActive"), Boolean.TRUE);
    }

    @Test(description = "A contract's value, unit price or quantity typed that is no number is refused with its words", testName = "1b92522c-656e-43a4-b1f1-7a3607f27ec7", priority = 24, groups = "UC-020")
    public void aContractsValueUnitPriceOrQuantityTypedThatIsNoNumberIsRefusedWithItsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull String contract = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/contracts").then().statusCode(200).extract()
                .path("[0].id");
        final @NotNull Page page = Web.atHome(kept);
        for (final @NotNull List<String> figure : List.of(List.of("value", "contracts.invalidValue"), List.of("unitPrice", "contracts.invalidUnitPrice"),
                List.of("quantity", "contracts.invalidQuantity"))) {
            final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("name", "Earthworks").set("value", "100").set(figure.get(0), "abc"));
            final @NotNull String said = page.request().post(Web.URL + "/contract/" + contract + "/edit", typed).text();
            assertTrue(said.contains(Words.of("ar", figure.get(1))), figure.get(0));
        }
    }

    @Test(description = "An item's report lists a contract table with its payments' count, last date and total, and a dash for what remains of a contract with no value",
            testName = "856e3634-a10b-466b-be9f-8fb97977fcd7", priority = 25, groups = "UC-053")
    public void anItemsReportListsAContractTableWithItsPaymentsCountLastDateAndTotalAndADashForWhatRemainsOfAContractWithNoValue() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(0);
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull JsonPath contracts = given(Api.as(token)).get(path + "/contracts").then().statusCode(200).extract().jsonPath();
        final @NotNull String table = contracts.getString("[0].id");
        final @NotNull String own = given(Api.as(token)).get(path + "/entry-tables").then().statusCode(200).extract()
                .path("collectMany { it.items }.find { it.name == 'Excavation' }.tables.find { it.id != '" + table + "' }.id");
        final @NotNull String digging = UUID.randomUUID().toString();
        given(Api.as(token)).body(Map.of("id", digging, "itemId", contracts.getString("[0].itemId"), "tableId", own, "date", LocalDate.now().minusDays(2).toString(), "amount", 20,
                "movement", "plus", "description", "Digging", "submit", true, "accountId", given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract()
                        .path("find { it.type == 'bank' }.id"), "paymentMethodId", given(Api.as(token)).get(path + "/payment-methods").then().statusCode(200).extract().path("[0].id")))
                .post(path + "/entries").then().statusCode(201);
        given(Api.as(token)).body(Map.of("entryIds", List.of(paid(kept, 60, true, false), paid(kept, 40, true, false), digging))).post(path + "/entries/approve").then()
                .statusCode(200);
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull String report = page.request().get(Web.URL + "/tab/itemReport?item=" + contracts.getString("[0].itemId")).text();
        final @NotNull String yesterday = LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        assertTrue(report.contains("id=\"itemReport.table." + table + ".last\" class=\"num\">" + yesterday + "<"), report);
        assertTrue(report.contains("id=\"itemReport.table." + table + ".count\" class=\"num\">2<"), report);
        assertTrue(report.contains("id=\"itemReport.table." + table + ".total\" class=\"num\">100.00<"), report);
        assertTrue(report.contains("id=\"itemReport.table." + table + ".remaining\" class=\"num\">—<"), report);
    }

    @Test(description = "Scrolling to the end of Contracts adds the contracts after the last one shown, and the mark goes once none is left",
            testName = "cc82be83-b823-4a98-8776-5b7139916625", priority = 26, groups = "UC-020")
    public void scrollingToTheEndOfContractsAddsTheContractsAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull List<String> names = IntStream.rangeClosed(1, People.NUMBER_OF_ROWS + 1).mapToObj(number -> "Contract " + number).toList();
        final @NotNull Page page = Web.on(Ledger.withContracts(100, names), "contracts");
        Web.inAShortWindow();
        assertThat(page.locator("tr[id^='contracts.row.']")).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("contracts");
        assertThat(page.locator("tr[id^='contracts.row.']")).hasCount(names.size());
        assertEquals(Set.copyOf(page.locator("[id^='contracts.name.']").allInnerTexts()), Set.copyOf(names));
        assertThat(element("contracts.next")).hasCount(0);
    }
}
