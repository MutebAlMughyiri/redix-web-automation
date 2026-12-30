// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SelectOption;
import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Accounts and an account in the details panel (redix-api #168, UC-015), on a new manager's project made through the API. */
public class AccountsTest {
    /** The row of the project's bank account, which the ledger calls Bank. */
    private static @NotNull Locator bank(final @NotNull Page page) {
        return page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Bank"));
    }

    @Test(description = "Accounts lists the bank account with its balance, and says nothing was counted yet", testName = "6a1f9055-f037-4b60-88a7-827a45edad45", priority = 1, groups = "UC-015")
    public void accountsListsTheBankAccountWithItsBalanceAndSaysNothingWasCountedYet() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        assertThat(element("accounts.group.bank")).hasText(Words.of("ar", "accounts.banks"));
        assertThat(bank(page)).isVisible();
        assertThat(element("reconciliation.never")).hasText(Words.of("ar", "reconciliations.never"));
    }

    @Test(description = "An account in use is disabled and enabled again, and cannot be deleted", testName = "8c15d310-e393-4056-9406-0857a6ddf6e5", priority = 2, groups = "UC-015")
    public void anAccountInUseIsDisabledAndEnabledAgainAndCannotBeDeleted() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "accounts");
        bank(page).click();
        assertThat(panelAction("account", "accounts.delete")).isDisabled();
        panelAction("account", "accounts.disable").click();
        assertThat(bank(page)).hasClass(Pattern.compile("disabled"));
        panelAction("account", "accounts.enable").click();
        assertThat(bank(page)).not().hasClass(Pattern.compile("disabled"));
    }

    @Test(description = "New account adds a cash custody held by the manager, under the custodies", testName = "9c0dd5fd-1add-4130-87eb-fa29cb1e262f", priority = 3, groups = "UC-015")
    public void newAccountAddsACashCustodyHeldByTheManagerUnderTheCustodies() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Site cash");
        element("accounts.type.cashCustody").click();
        element("account.save").click();
        assertThat(element("account.refusal")).hasText(Words.of("ar", "accounts.custodianRequired"));
        element("accounts.custodian").selectOption(new SelectOption().setLabel(kept.manager().displayName()));
        element("account.save").click();
        assertThat(element("account.title")).hasText("Site cash");
        assertThat(element("accounts.group.cashCustody")).hasText(Words.of("ar", "accounts.custodies"));
        assertThat(page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Site cash"))).isVisible();
    }

    @Test(description = "Transfer opens once two accounts are active, and refuses more than the account holds", testName = "927b1cb7-398c-4f58-976b-6e4d2b14ecb8", priority = 4, groups = "UC-015")
    public void transferOpensOnceTwoAccountsAreActiveAndRefusesMoreThanTheAccountHolds() {
        Web.on(Ledger.withNoEntries(), "accounts");
        assertThat(element("accounts.transfer")).isDisabled();
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        element("transfer.amount").fill("100");
        element("transfer.save").click();
        assertThat(element("transfer.refusal")).hasText(Words.of("ar", "transfers.insufficientBalance"));
    }

    @Test(description = "Updating the actual balances keeps the count, and Accounts shows its total", testName = "db784129-4839-4483-b064-dc21898e6e4c", priority = 5, groups = "UC-015")
    public void updatingTheActualBalancesKeepsTheCountAndAccountsShowsItsTotal() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "accounts");
        element("accounts.update").click();
        assertThat(element("reconcile.title")).hasText(Words.of("ar", "reconciliations.enterTitle"));
        final @NotNull Locator bankField = page.locator("[id^='reconcile.balance.'][name]");
        bankField.fill("-100");
        bankField.press("Tab");
        assertThat(element("reconcile.difference")).containsText("0.00");
        element("reconcile.save").click();
        assertThat(element("accounts.title")).isVisible();
        assertThat(element("reconciliation.actualTotal")).hasText("(100.00)");
    }

    @Test(description = "The account history tells an approved entry and who approved it", testName = "eab0890b-d5f5-45e9-8a09-57219791558f", priority = 6, groups = "UC-015")
    public void theAccountHistoryTellsAnApprovedEntryAndWhoApprovedIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.on(kept, "accounts");
        element("accounts.history").click();
        assertThat(element("accountHistory.title")).isVisible();
        final @NotNull Locator approved = page.locator("[id^='accountHistory.line.']").filter(new Locator.FilterOptions().setHasText("100.00"));
        assertThat(approved).containsText("Bank");
        assertThat(approved).containsText(kept.manager().displayName());
    }

    @Test(description = "A transfer's date lies between the project's start and today", testName = "b0d83eb8-9dd2-4d4f-9e73-7b8937ff6cdc", priority = 7, groups = "UC-013")
    public void aTransfersDateLiesBetweenTheProjectsStartAndToday() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Ledger.Days days = Ledger.daysOf(kept);
        Web.on(kept, "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        element("transfer.date").fill(days.today().plusDays(1).toString());
        assertTrue(Web.refuses("transfer.date"), "tomorrow");
        element("transfer.date").fill(days.start().minusDays(1).toString());
        assertTrue(Web.refuses("transfer.date"), "before the project's start");
        element("transfer.date").fill(days.today().toString());
        assertFalse(Web.refuses("transfer.date"), "today");
    }

    @Test(description = "An account's name is required and holds the API's longest name", testName = "0c53b831-d654-4605-8efb-744d0342f5e0", priority = 8, groups = "UC-013")
    public void anAccountsNameIsRequiredAndHoldsTheApisLongestName() {
        Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        assertThat(element("accounts.accountName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("accounts.accountName"), "an empty name");
        element("accounts.accountName").fill("Reserve");
        assertFalse(Web.refuses("accounts.accountName"), "a name");
    }

    @Test(description = "A custody's holder is chosen among the project's people only", testName = "36268eff-f1cb-4de2-a331-e4f8208106d9", priority = 9, groups = "UC-013")
    public void aCustodysHolderIsChosenAmongTheProjectsPeopleOnly() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        assertThat(element("accounts.custodian.option.none")).hasCount(1);
        assertThat(page.locator("[id^='accounts.custodian.option.']")).hasCount(2);
    }

    @Test(description = "A transfer moves money between the project's active accounts only", testName = "495b04a6-9d30-477b-8dfe-40ac91148043", priority = 10, groups = "UC-013")
    public void aTransferMovesMoneyBetweenTheProjectsActiveAccountsOnly() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        assertThat(page.locator("[id^='transfer.from.option.']")).hasCount(2);
        assertThat(page.locator("[id^='transfer.to.option.']")).hasCount(1);
    }

    @Test(description = "A transfer's To never offers its From", testName = "b9ebfc08-40c3-40ff-b946-abbdf0a745a7", priority = 11, groups = "UC-013")
    public void aTransfersToNeverOffersItsFrom() {
        Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        final @NotNull String from = element("transfer.from").inputValue();
        assertThat(element("transfer.to.option." + from)).hasCount(0);
    }

    @Test(description = "A disabled account is offered to no transfer", testName = "bdcbdd74-eac8-43dc-9e2a-637b7df49c39", priority = 12, groups = "UC-013")
    public void aDisabledAccountIsOfferedToNoTransfer() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Old safe");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Old safe");
        panelAction("account", "accounts.disable").click();
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        assertThat(page.locator("[id^='transfer.from.option.']").filter(new Locator.FilterOptions().setHasText("Old safe"))).hasCount(0);
        assertThat(page.locator("[id^='transfer.to.option.']").filter(new Locator.FilterOptions().setHasText("Old safe"))).hasCount(0);
    }

    @Test(description = "A transfer's notes hold the API's longest notes", testName = "5b5c1488-088d-4722-8b24-a1c209f25be1", priority = 13, groups = "UC-013")
    public void aTransfersNotesHoldTheApisLongestNotes() {
        Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        assertThat(element("transfer.notes")).hasAttribute("maxlength", Limits.of("transferNotesMaxLength"));
    }

    @Test(description = "A transfer saved after the project was finished says the project is finished", testName = "47b085c1-a11d-4e9d-b8d3-6999a4d7232e", priority = 14, groups = "UC-015")
    public void aTransferSavedAfterTheProjectWasFinishedSaysTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
        element("transfer.amount").fill("100");
        Ledger.close(kept);
        element("transfer.save").click();
        assertThat(element("transfer.refusal")).hasText(Words.of("ar", "projects.projectFinished"));
    }

    @Test(description = "Update the actual balances is gray with its reason once a table is unticked for the person", testName = "14cc0858-17b2-43cd-b65d-0de81332197a", priority = 15, groups = "UC-015")
    public void updateTheActualBalancesIsGrayWithItsReasonOnceATableIsUntickedForThePerson() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull People.Person checker = People.in(kept, "reconcileAccounts");
        Web.on(kept, checker, "accounts");
        assertThat(element("accounts.update")).isEnabled();
        People.untick(kept, checker, Ledger.excavationTable(kept));
        Web.on(kept, checker, "accounts");
        assertThat(element("accounts.update")).isDisabled();
        assertThat(element("accounts.update")).hasAttribute("title", Words.of("ar", "permissions.needsEveryTable"));
    }

    /** kept's project's accounts, as its manager reads them through the API. */
    private static @NotNull JsonPath accountsOf(final @NotNull Ledger.Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/accounts").then().statusCode(200).extract().jsonPath();
    }

    /** The id of kept's bank account, which the ledger calls Bank. */
    private static @NotNull String bankOf(final @NotNull Ledger.Kept kept) {
        return accountsOf(kept).getString("find { it.name == 'Bank' }.id");
    }

    @Test(description = "An account form whose body cannot be read is not found, and no account changes", testName = "f0a659cc-86b2-43e5-b71c-24cab8c6632d", priority = 16, groups = "UC-015")
    public void anAccountFormWhoseBodyCannotBeReadIsNotFoundAndNoAccountChanges() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "accounts");
        final @NotNull RequestOptions unreadable = RequestOptions.create().setHeader("Content-Type", "application/x-www-form-urlencoded").setData("name=%zz");
        for (final @NotNull String address : List.of("/account", "/account/" + bankOf(kept) + "/edit")) {
            assertEquals(page.request().post(Web.URL + address, unreadable).status(), 404, address);
        }
        assertEquals(accountsOf(kept).getList("name"), List.of("Bank"));
    }

    @Test(description = "An account action there is none of, or one on an account already deleted, is not found", testName = "03ca63d8-5bc8-4e16-95f7-354c21b19e27", priority = 17, groups = "UC-015")
    public void anAccountActionThereIsNoneOfOrOneOnAnAccountAlreadyDeletedIsNotFound() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Reserve", "type", "bank")).post("/projects/" + kept.projectId() + "/accounts").then().statusCode(200);
        final @NotNull String reserve = accountsOf(kept).getString("find { it.name == 'Reserve' }.id");
        final @NotNull Page page = Web.on(kept, "accounts");
        assertEquals(page.request().post(Web.URL + "/account/" + reserve + "/archive").status(), 404);
        assertEquals(page.request().post(Web.URL + "/account/" + reserve + "/delete").status(), 200);
        assertEquals(page.request().post(Web.URL + "/account/" + reserve + "/delete").status(), 404);
        assertEquals(accountsOf(kept).getList("name"), List.of("Bank"));
    }

    @Test(description = "Edit opens an account's form with its name and no type, and saving renames it", testName = "02977ad8-b665-4b84-8870-c7ef712fd458", priority = 18, groups = "UC-015")
    public void editOpensAnAccountsFormWithItsNameAndNoTypeAndSavingRenamesIt() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        bank(page).click();
        panelAction("account", "accounts.edit").click();
        assertThat(element("accounts.accountName")).hasValue("Bank");
        assertThat(element("accounts.typeChoice")).hasCount(0);
        element("accounts.accountName").fill("Main bank");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Main bank");
        assertThat(page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Main bank"))).isVisible();
    }

    @Test(description = "Whoever may not add, edit, disable or delete accounts is refused each by its address, and no account changes",
            testName = "710dfdab-52c2-45de-9e81-774bcaf9a215", priority = 19, groups = "UC-015")
    public void whoeverMayNotAddEditDisableOrDeleteAccountsIsRefusedEachByItsAddressAndNoAccountChanges() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String bank = bankOf(kept);
        final @NotNull Page page = Web.on(kept, People.in(kept), "accounts");
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("name", "Reserve").set("type", "bank"));
        for (final @NotNull String address : List.of("/account", "/account/" + bank + "/edit")) {
            assertEquals(page.request().post(Web.URL + address, typed).status(), 403, address);
        }
        for (final @NotNull String action : List.of("disable", "enable", "delete")) {
            assertEquals(page.request().post(Web.URL + "/account/" + bank + "/" + action).status(), 403, action);
        }
        assertEquals(accountsOf(kept).getList("name"), List.of("Bank"));
        assertTrue(accountsOf(kept).getBoolean("find { it.name == 'Bank' }.isActive"), "the bank stays active");
    }

    @Test(description = "The account history tells an account renamed with the name it had, who was handed its custody, a transfer and a check of the balances",
            testName = "f349dc41-29c7-4dd4-a2f2-318113a17d6a", priority = 20, groups = "UC-015")
    public void theAccountHistoryTellsAnAccountRenamedWithTheNameItHadWhoWasGivenItsCustodyATransferAndACheckOfTheBalances() {
        final @NotNull Ledger.Kept kept = Ledger.withMoneyBack(200);
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String bank = bankOf(kept);
        final @NotNull String manager = given(Api.as(token)).get(path + "/users").then().statusCode(200).extract().path("find { it.displayName == '" + kept.manager().displayName() + "' }.id");
        given(Api.as(token)).body(Map.of("name", "Main bank")).put(path + "/accounts/" + bank).then().statusCode(200);
        given(Api.as(token)).body(Map.of("name", "Site cash", "type", "cashCustody", "custodianId", manager)).post(path + "/accounts").then().statusCode(200);
        final @NotNull String cash = accountsOf(kept).getString("find { it.name == 'Site cash' }.id");
        final @NotNull People.Person keeper = People.in(kept);
        final @NotNull String keeperId = given(Api.as(token)).get(path + "/users").then().statusCode(200).extract().path("find { it.displayName == '" + keeper.displayName() + "' }.id");
        given(Api.as(token)).body(Map.of("name", "Site cash", "custodianId", keeperId)).put(path + "/accounts/" + cash).then().statusCode(200);
        given(Api.as(token)).body(Map.of("fromAccountId", bank, "toAccountId", cash, "amount", 50, "date", LocalDate.now().minusDays(1).toString(), "notes", ""))
                .post(path + "/transfers").then().statusCode(200);
        given(Api.as(token)).body(Map.of("balances", List.of(Map.of("accountId", bank, "actualBalance", 150), Map.of("accountId", cash, "actualBalance", 50))))
                .post(path + "/reconciliations").then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "accounts");
        element("accounts.history").click();
        assertThat(page.locator("td.accountChanged")).containsText(Words.of("ar", "history.nameWas").replace("{0}", "Bank"));
        assertThat(page.locator("td.custodianChanged")).containsText(keeper.displayName());
        assertThat(page.locator("td.transfer")).containsText("50.00");
        assertThat(page.locator("td.check")).hasCount(1);
    }

    @Test(description = "The account history narrows to the account chosen in its filter", testName = "9357d832-6ac9-49fd-a800-1d5b7999053f", priority = 21, groups = "UC-015")
    public void theAccountHistoryNarrowsToTheAccountChosenInItsFilter() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Safe", "type", "bank")).post("/projects/" + kept.projectId() + "/accounts").then().statusCode(200);
        final @NotNull String safe = accountsOf(kept).getString("find { it.name == 'Safe' }.id");
        final @NotNull Page page = Web.on(kept, "accounts");
        element("accounts.history").click();
        Web.openSearch("accountHistory");
        element("accountHistory.filter").click();
        element("accountHistory.accountChoice.label").click();
        element("accountHistory.account." + safe).click();
        page.keyboard().press("Escape");
        assertThat(element("accountHistory.accountChoice.chosen")).hasText("Safe");
        final @NotNull Locator lines = page.locator("[id^='accountHistory.line.']");
        assertThat(lines.first()).containsText("Safe");
        assertThat(lines.filter(new Locator.FilterOptions().setHasNotText("Safe"))).hasCount(0);
    }

    @Test(description = "Update the actual balances opens on the balances last counted, skips a field left empty, and says why a count of nothing or of no number is refused",
            testName = "24e35cb8-5679-4314-86e3-a4c63db12abc", priority = 22, groups = "UC-015")
    public void updateTheActualBalancesOpensOnTheBalancesLastCountedSkipsAFieldLeftEmptyAndSaysWhyACountOfNothingOrOfNoNumberIsRefused() {
        final @NotNull Ledger.Kept kept = Ledger.withMoneyBack(200);
        final @NotNull String bank = bankOf(kept);
        final @NotNull String path = "/projects/" + kept.projectId();
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Safe", "type", "bank")).post(path + "/accounts").then().statusCode(200);
        given(Api.as(People.token(kept.manager()))).body(Map.of("balances", List.of(Map.of("accountId", bank, "actualBalance", 150)))).post(path + "/reconciliations")
                .then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "accounts");
        element("accounts.update").click();
        assertThat(element("reconcile.balance." + bank)).hasValue("150");
        final @NotNull String nothing = page.request().post(Web.URL + "/count", RequestOptions.create().setForm(FormData.create().set("balance." + bank, ""))).text();
        assertTrue(nothing.contains(Words.of("ar", "reconciliations.nothingCounted")), nothing);
        final @NotNull String noNumber = page.request().post(Web.URL + "/count", RequestOptions.create().setForm(FormData.create().set("balance." + bank, "abc"))).text();
        assertTrue(noNumber.contains(Words.of("ar", "reconciliations.invalidAmount")), noNumber);
        element("reconcile.save").click();
        assertThat(element("accounts.title")).isVisible();
    }

    @Test(description = "Updating the actual balances is refused by its address for whoever may not update them", testName = "763ed263-3722-4a51-91d6-24c12bf44c89", priority = 23, groups = "UC-015")
    public void updatingTheActualBalancesIsRefusedByItsAddressForWhoeverMayNotUpdateThem() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        assertTrue(member.request().get(Web.URL + "/tab/reconcile").text().contains(Words.needs("reconcileAccounts")), "the tab says what it needs");
        assertEquals(member.request().get(Web.URL + "/count-figures").status(), 404);
        assertEquals(member.request().post(Web.URL + "/count").status(), 403);
        assertEquals(member.request().get(Web.URL + "/details/account/new").status(), 404);
    }

    @Test(description = "Updating the actual balances needs every table, as its tab says", testName = "2f87e56a-2973-48a0-9106-6df8bfd9309b", priority = 24, groups = "UC-041")
    public void updatingTheActualBalancesNeedsEveryTableAsItsTabSays() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull People.Person person = People.in(kept, "reconcileAccounts");
        People.untick(kept, person, Ledger.excavationTable(kept));
        final @NotNull Page member = Web.atHome(kept, person);
        assertTrue(member.request().get(Web.URL + "/tab/reconcile").text().contains(Words.of("ar", "permissions.needsEveryTable")));
    }

    @Test(description = "A transfer moves the amount between two accounts, Accounts shows both and the project history says from which to which",
            testName = "d13b949d-1e9b-40e6-9035-a626c2f2b3e5", priority = 25, groups = {"UC-015", "UC-069"})
    public void aTransferMovesTheAmountBetweenTwoAccountsAccountsShowsBothAndTheProjectHistorySaysFromWhichToWhich() {
        final @NotNull Page page = Web.on(Ledger.withMoneyBack(100), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        element("transfer.to").selectOption(new SelectOption().setLabel("Reserve"));
        element("transfer.amount").fill("40");
        element("transfer.save").click();
        assertThat(bank(page)).containsText("60.00");
        assertThat(page.locator("[id^='accounts.row.']").filter(new Locator.FilterOptions().setHasText("Reserve"))).containsText("40.00");
        element("web.item.projectHistory").click();
        assertThat(page.locator("[id^='projectHistory.line.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "history.fromTo").replace("{0}", "Bank")
                .replace("{1}", "Reserve")))).hasCount(1);
    }

    @Test(description = "A count's total takes an account left empty at its books balance, so the difference holds only what the typed accounts differ by",
            testName = "0197f7a7-17ac-4e00-a220-e6c241822417", priority = 26, groups = "UC-041")
    public void aCountsTotalTakesAnAccountLeftEmptyAtItsBooksBalanceSoTheDifferenceHoldsOnlyWhatTheTypedAccountsDifferBy() {
        final @NotNull Ledger.Kept kept = Ledger.withMoneyBack(200);
        final @NotNull String bank = bankOf(kept);
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        given(Api.as(token)).body(Map.of("name", "Safe", "type", "bank")).post(path + "/accounts").then().statusCode(200);
        final @NotNull String safe = accountsOf(kept).getString("find { it.name == 'Safe' }.id");
        given(Api.as(token)).body(Map.of("fromAccountId", bank, "toAccountId", safe, "amount", 50, "date", LocalDate.now().minusDays(1).toString(), "notes", ""))
                .post(path + "/transfers").then().statusCode(200);
        Web.on(kept, "accounts");
        element("accounts.update").click();
        element("reconcile.balance." + bank).fill("150");
        element("reconcile.balance." + bank).press("Tab");
        assertThat(element("reconcile.total")).containsText("200.00");
        assertThat(element("reconcile.difference")).containsText("0.00");
        element("reconcile.balance." + bank).fill("140");
        element("reconcile.balance." + bank).press("Tab");
        assertThat(element("reconcile.total")).containsText("190.00");
        assertThat(element("reconcile.difference")).containsText("(10.00)");
    }

    @Test(description = "Transfer, with one active account, is gray and says a transfer needs two active accounts", testName = "5993cb10-cbdd-4dba-881f-6b74f8f7156e", priority = 27,
            groups = "UC-015")
    public void transferWithOneActiveAccountIsGrayAndSaysATransferNeedsTwoActiveAccounts() {
        Web.on(Ledger.withNoEntries(), "accounts");
        assertThat(element("accounts.transfer")).isDisabled();
        assertThat(element("accounts.transfer")).hasAttribute("title", Words.of("ar", "transfers.needsTwoAccounts"));
    }

    @Test(description = "Transfer, with two active accounts, works and carries no reason", testName = "02b7e4f8-1252-4377-8d17-50baadc4227c", priority = 28, groups = "UC-015")
    public void transferWithTwoActiveAccountsWorksAndCarriesNoReason() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Reserve", "type", "bank")).post("/projects/" + kept.projectId() + "/accounts").then()
                .statusCode(200);
        Web.on(kept, "accounts");
        assertThat(element("accounts.transfer")).isEnabled();
        assertThat(element("accounts.transfer")).not().hasAttribute("title", Pattern.compile(".*"));
        element("accounts.transfer").click();
        assertThat(element("transfer.title")).hasText(Words.of("ar", "transfers.title"));
    }

    @Test(description = "redix-api #232, the one rule for gzip both ways: a form with no file over 1 KB, a transfer with long notes, is sent gzipped and read as before",
            testName = "8f1c7e10-047c-4ab4-876f-9e8240c52164", priority = 29, groups = "UC-015")
    public void aFormWithNoFileOver1KbIsSentGzippedAndReadAsBefore() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "accounts");
        element("accounts.add").click();
        element("accounts.accountName").fill("Reserve");
        element("account.save").click();
        assertThat(element("account.title")).hasText("Reserve");
        element("accounts.transfer").click();
        element("transfer.amount").fill("100");
        element("transfer.notes").fill("ملاحظة ".repeat(140));
        final @NotNull Request sent = page.waitForRequest(Web.URL + "/transfer", () -> element("transfer.save").click());
        assertThat(element("transfer.refusal")).hasText(Words.of("ar", "transfers.insufficientBalance"));
        assertEquals(sent.headerValue("content-encoding"), "gzip", "sent gzipped, and read: the amount is refused for the balance, not as missing");
    }
}
