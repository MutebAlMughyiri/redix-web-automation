// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static io.restassured.RestAssured.given;
import java.util.List;
import java.util.Map;
import redix.support.Api;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Contracts and a contract in the details panel (redix-api #170, UC-020), on a new manager's project made through the API. */
public class ContractsTest {
    /** Contracts of kept's project, signed in as its manager. */
    private static @NotNull Page onContracts(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        element("web.item.contracts").click();
        assertThat(element("contracts.title")).isVisible();
        return page;
    }

    /** The row of the contract with Contractor, the only one the ledger makes. */
    private static @NotNull Locator contractor(final @NotNull Page page) {
        return page.locator("[id^='contracts.row.']").filter(new Locator.FilterOptions().setHasText("Contractor"));
    }

    @Test(description = "Contracts lists a contract with its value, paid and remaining, and its panel says it has not started", testName = "c235adad-421a-47a6-b19e-887ded11c894", priority = 1)
    public void contractsListsAContractWithItsValuePaidAndRemainingAndItsPanelSaysItHasNotStarted() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        final @NotNull Locator row = contractor(page);
        assertThat(row.locator("[id^='contracts.valueOf.']")).hasText("100.00");
        assertThat(row.locator("[id^='contracts.paid.']")).hasText("0.00");
        assertThat(row.locator("[id^='contracts.remaining.']")).hasText("100.00");
        row.click();
        assertThat(element("contract.title")).hasText("Contractor");
        assertThat(element("contract.standing")).hasText(Words.of("ar", "contracts.notStarted"));
    }

    @Test(description = "A contract disabled from its panel stays in Contracts, said disabled, and Enable brings it back", testName = "426e87ca-83b7-4db0-8fc7-8e42b49fe307", priority = 2)
    public void aContractDisabledFromItsPanelStaysInContractsSaidDisabledAndEnableBringsItBack() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        contractor(page).click();
        panelAction("contract", "contracts.disable").click();
        assertThat(contractor(page)).containsText(Words.of("ar", "contracts.disabled"));
        panelAction("contract", "contracts.enable").click();
        assertThat(panelAction("contract", "contracts.disable")).isVisible();
    }

    @Test(description = "A contract's contractor is chosen among the active suppliers only", testName = "e0303063-8067-4d9c-a070-b4329c7b779d", priority = 3)
    public void aContractsContractorIsChosenAmongTheActiveSuppliersOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String disabled = given(Api.as(token)).body(Map.of("name", "Disabled Co")).post("/projects/" + kept.projectId() + "/suppliers").then().statusCode(201)
                .extract().path("id");
        given(Api.as(token)).post("/projects/" + kept.projectId() + "/suppliers/" + disabled + "/disable").then().statusCode(200);
        given(Api.as(token)).body(Map.of("name", "Active Co")).post("/projects/" + kept.projectId() + "/suppliers").then().statusCode(201);
        final @NotNull Page page = onContracts(kept);
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        final @NotNull Locator offered = page.locator("[id^='contracts.contractor.option.']");
        assertThat(offered.filter(new Locator.FilterOptions().setHasText("Active Co"))).hasCount(1);
        assertThat(offered.filter(new Locator.FilterOptions().setHasText("Disabled Co"))).hasCount(0);
    }

    @Test(description = "A contract's item is chosen among the items of the expenses only", testName = "873d332b-7205-4889-a02a-9e61811afdd6", priority = 4)
    public void aContractsItemIsChosenAmongTheItemsOfTheExpensesOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Villa sales", "type", "revenue", "tables", List.of())).post("/projects/" + kept.projectId() + "/items")
                .then().statusCode(201);
        final @NotNull Page page = onContracts(kept);
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        assertThat(element("contracts.item")).isVisible();
        assertThat(page.locator("[id^='contracts.item.option.']").filter(new Locator.FilterOptions().setHasText("Villa sales"))).hasCount(0);
        assertThat(page.locator("[id^='contracts.item.option.']:not([id$='.none'])").filter(new Locator.FilterOptions().setHasText("Excavation"))).hasCount(1);
    }

    @Test(description = "A contract's value takes two decimals at most and zero is refused with its words", testName = "f9d506a5-d20b-4c9b-bc82-04327fa7f99a", priority = 5)
    public void aContractsValueTakesTwoDecimalsAtMostAndZeroIsRefusedWithItsWords() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.value").fill("1.234");
        assertTrue(Web.refuses("contracts.value"), "three decimals");
        element("contracts.value").fill("0");
        assertFalse(Web.refuses("contracts.value"), "zero passes the browser");
        element("contract.save").click();
        assertThat(element("contract.refusal")).hasText(Words.of("ar", "contracts.invalidValue"));
    }

    @Test(description = "A contract's unit price is never below zero nor more than two decimals", testName = "70c238d0-da9b-473d-88a5-ec102e060649", priority = 6)
    public void aContractsUnitPriceIsNeverBelowZeroNorMoreThanTwoDecimals() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.unitPrice").fill("-5");
        assertTrue(Web.refuses("contracts.unitPrice"), "a minus");
        element("contracts.unitPrice").fill("1.234");
        assertTrue(Web.refuses("contracts.unitPrice"), "three decimals");
        element("contracts.unitPrice").fill("12.5");
        assertFalse(Web.refuses("contracts.unitPrice"), "a price");
    }

    @Test(description = "A contract's quantity is never below zero nor more than two decimals", testName = "3b8c8ce2-6cdb-4d90-9f0b-3fac25f08874", priority = 7)
    public void aContractsQuantityIsNeverBelowZeroNorMoreThanTwoDecimals() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        element("contracts.quantity").fill("-1");
        assertTrue(Web.refuses("contracts.quantity"), "a minus");
        element("contracts.quantity").fill("1.234");
        assertTrue(Web.refuses("contracts.quantity"), "three decimals");
        element("contracts.quantity").fill("4");
        assertFalse(Web.refuses("contracts.quantity"), "a quantity");
    }

    @Test(description = "A contract's notes hold the API's longest notes", testName = "5d59af93-db61-40fd-bac5-5a0d08857ff7", priority = 8)
    public void aContractsNotesHoldTheApisLongestNotes() {
        final @NotNull Page page = onContracts(Ledger.withContract(100));
        contractor(page).click();
        panelAction("contract", "contracts.edit").click();
        assertThat(element("contracts.notes")).hasAttribute("maxlength", Limits.of("contractNotesMaxLength"));
    }
}
