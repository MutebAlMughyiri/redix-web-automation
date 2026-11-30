// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import java.util.UUID;
import com.microsoft.playwright.options.SelectOption;
import static io.restassured.RestAssured.given;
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

/** The web's Partners and a partner in the details panel (redix-api #169, UC-016, UC-040), on a new manager's project made through the API. */
public class PartnersTest {
    /** Partners of kept's project, signed in as its manager. */
    private static @NotNull Page onPartners(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        element("web.item.partners").click();
        assertThat(element("partners.title")).isVisible();
        return page;
    }

    @Test(description = "Partners lists the capital and a partner with no login, whose panel lists no movements", testName = "4d8151a3-e15b-4e97-864e-3c05ebfa7633", priority = 1)
    public void partnersListsTheCapitalAndAPartnerWithNoLoginWhosePanelListsNoMovements() {
        final @NotNull Page page = onPartners(Ledger.withPartner("Partner A"));
        assertThat(element("partners.total")).hasText("0.00 \u20C1");
        final @NotNull Locator partner = page.locator("[id^='partners.row.']").filter(new Locator.FilterOptions().setHasText("Partner A"));
        assertThat(partner).containsText(Words.of("ar", "partners.noLogin"));
        partner.click();
        assertThat(element("partner.title")).hasText("Partner A");
        assertThat(element("partner.balance")).isVisible();
        assertThat(page.locator("[id^='partner.movements'], [id='partner.noMovements']")).hasCount(0);
    }

    @Test(description = "New partner adds a partner, and one with no capital is deleted, asked first", testName = "c764702a-cfc1-48c1-9831-d495a69ea3ab", priority = 2)
    public void newPartnerAddsAPartnerAndOneWithNoCapitalIsDeletedAskedFirst() {
        final @NotNull Page page = onPartners(Ledger.withPartner("Partner A"));
        element("partners.add").click();
        element("partners.partnerName").fill("Partner B");
        element("partner.save").click();
        assertThat(element("partner.title")).hasText("Partner B");
        final @NotNull Locator added = page.locator("[id^='partners.row.']").filter(new Locator.FilterOptions().setHasText("Partner B"));
        assertThat(added).isVisible();
        panelAction("partner", "partners.delete").click();
        element("partner.deleteConfirm").click();
        assertThat(element("partner.title")).hasText(Words.of("ar", "partners.deleted"));
        assertThat(added).hasCount(0);
    }

    @Test(description = "The partner history tells a partner added from Partners", testName = "34a54463-dbdf-45d5-ba28-b5c9df491c0d", priority = 3)
    public void thePartnerHistoryTellsAPartnerAddedFromPartners() {
        final @NotNull Page page = onPartners(Ledger.withPartner("Partner A"));
        element("partners.add").click();
        element("partners.partnerName").fill("Partner B");
        element("partner.save").click();
        assertThat(element("partner.title")).hasText("Partner B");
        element("partners.history").click();
        assertThat(element("partnerHistory.title")).isVisible();
        assertThat(page.locator("[id^='partnerHistory.line.']").filter(new Locator.FilterOptions().setHasText("Partner B")).first()).isVisible();
    }

    @Test(description = "A partner's name is required and holds the API's longest name", testName = "19ba4d4d-e789-4e6e-ada8-3c677154c879", priority = 4)
    public void aPartnersNameIsRequiredAndHoldsTheApisLongestName() {
        onPartners(Ledger.withPartner("Partner A"));
        element("partners.add").click();
        assertThat(element("partners.partnerName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("partners.partnerName"), "an empty name");
        element("partners.partnerName").fill("Partner B");
        assertFalse(Web.refuses("partners.partnerName"), "a name");
    }

    @Test(description = "A login already another partner's is refused with its words", testName = "9329c702-a03b-4fc1-b38c-0746b84a16ae", priority = 5)
    public void aLoginAlreadyAnotherPartnersIsRefusedWithItsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withPartner("Partner A");
        onPartners(kept);
        element("partners.add").click();
        element("partners.partnerName").fill("Partner B");
        element("partners.login").selectOption(new SelectOption().setLabel(kept.manager().displayName()));
        element("partner.save").click();
        assertThat(element("partner.title")).hasText("Partner B");
        element("partners.add").click();
        element("partners.partnerName").fill("Partner C");
        element("partners.login").selectOption(new SelectOption().setLabel(kept.manager().displayName()));
        element("partner.save").click();
        assertThat(element("partner.refusal")).hasText(Words.of("ar", "partners.userTaken"));
    }

    @Test(description = "A partner's login is chosen among the project's people only", testName = "5f7fba9f-2fee-46d3-b924-697480bb8755", priority = 6)
    public void aPartnersLoginIsChosenAmongTheProjectsPeopleOnly() {
        final @NotNull Page page = onPartners(Ledger.withPartner("Partner A"));
        element("partners.add").click();
        assertThat(element("partners.login.option.none")).hasCount(1);
        assertThat(page.locator("[id^='partners.login.option.']")).hasCount(2);
    }

    @Test(description = "A partner cannot be added while the capital item is disabled", testName = "16298112-06a7-44bf-be66-6dac9e4ce3c6", priority = 7)
    public void aPartnerCannotBeAddedWhileTheCapitalItemIsDisabled() {
        final @NotNull Ledger.Kept kept = Ledger.withPartner("Partner A");
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String capital = given(Api.as(token)).get("/projects/" + kept.projectId() + "/categories").then().statusCode(200).extract().jsonPath()
                .getString("collectMany { it.items }.find { it.name == 'رأس المال' }.id");
        given(Api.as(token)).post("/projects/" + kept.projectId() + "/items/" + capital + "/disable").then().statusCode(200);
        onPartners(kept);
        element("partners.add").click();
        element("partners.partnerName").fill("Partner B");
        element("partner.save").click();
        assertThat(element("partner.refusal")).hasText(Words.of("ar", "partners.itemNotOffered"));
    }

    @Test(description = "The partner history of a partner the caller does not see lists nothing", testName = "a4755d1a-12ac-4a5c-ab80-2611be0a646c", priority = 8)
    public void thePartnerHistoryOfAPartnerTheCallerDoesNotSeeListsNothing() {
        final @NotNull Page page = onPartners(Ledger.withPartner("Partner A"));
        final @NotNull String answer = page.request().get("/tab/partnerHistory?partner=" + UUID.randomUUID()).text();
        assertTrue(answer.contains("id=\"partnerHistory.empty\""), "no line for an unknown partner");
    }
}
