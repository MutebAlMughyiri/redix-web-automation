// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.People.Person;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static redix.support.Web.element;

/**
 * Projects and the home on the web (redix-api #165, UC-049). A new person is in one project with no default and no entries, and holds no approval,
 * so these cases prove the list, the choice and the summary's shape; the figures with entries are proved by the API's Go tests.
 */
public class ProjectsAndTheHomeTest {
    /** A page signed in as a new person, on the project list a first visit lands on. */
    private static @NotNull Page onTheList() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        assertThat(element("projects.title")).hasText(Words.of("ar", "projects.choose"));
        return page;
    }

    /** The first project the list offers. */
    private static @NotNull Locator firstChoice(final @NotNull Page page) {
        return page.locator("[id^='projects.card.']").first();
    }

    /** Signs a new person in and opens their project's home from the list; it is the project's id. */
    private static @NotNull String atHome(final @NotNull Page page) {
        final @NotNull String id = firstChoice(page).getAttribute("id").substring("projects.card.".length());
        firstChoice(page).click();
        assertThat(element("home.title")).isVisible();
        return id;
    }

    @Test(description = "With no default project, the home lists my projects and choosing one opens its home", testName = "b5123465-502b-407e-83db-c0917f9e95b2", priority = 1, groups = "UC-049")
    public void withNoDefaultProjectTheHomeListsMyProjectsAndChoosingOneOpensItsHome() {
        final @NotNull Page page = onTheList();
        assertThat(element("web.project")).containsText(Words.of("ar", "projects.choose"));
        final @NotNull String name = firstChoice(page).locator("span").first().textContent();
        atHome(page);
        assertThat(element("home.title")).hasText(name);
        assertThat(element("web.project")).containsText(name);
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
    }

    @Test(description = "The home lists no entries, and Add entry stands gray for whoever may not enter them", testName = "450b3eed-31a2-480d-8962-ce60d2d6c63a",
            priority = 2, groups = "UC-049")
    public void theHomeListsNoEntriesAndAddEntryStandsGrayForWhoeverMayNotEnterThem() {
        final @NotNull Page page = onTheList();
        final @NotNull String id = atHome(page);
        assertThat(page.locator("[id^='entries.row.'], [id^='home.entriesEmpty.']")).hasCount(0);
        assertThat(element("home.addEntry." + id)).isDisabled();
        assertThat(element("summary.surplus")).containsText("0.00");
        assertThat(element("summary.pending")).hasCount(0);
    }

    @Test(description = "Revenue and Expenses stand side by side, each opening its categories by its arrow, one side at a time", testName = "34a45ba1-49fe-48b1-a437-e77cf592c9a8",
            priority = 3, groups = "UC-049")
    public void revenueAndExpensesStandSideBySideEachOpeningItsCategoriesByItsArrowOneSideAtATime() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.atHome(kept);
        final @NotNull BoundingBox revenue = element("summary.revenue.card").boundingBox(), expenses = element("summary.expenses.card").boundingBox();
        Assert.assertTrue(Math.abs(revenue.y - expenses.y) < 2 && revenue.x > expenses.x, "side by side, revenue first in Arabic");
        assertThat(element("summary.expenses.arrow")).isVisible();
        assertThat(element("summary.expenses.shares")).isHidden();
        opened("expenses");
        assertThat(element("summary.expenses.shares")).containsText("Works");
        opened("revenue");
        assertThat(element("summary.revenue.shares")).isVisible();
        assertThat(element("summary.expenses.shares")).isHidden();
        opened("revenue");
        assertThat(element("summary.revenue.shares")).isHidden();
        final @NotNull BoundingBox page = element("home.page").boundingBox(), content = element("web.content").boundingBox();
        Assert.assertTrue(Math.abs((page.x + page.width / 2) - (content.x + content.width / 2)) < 20, "the home stands in the middle of the page");
    }

    @Test(description = "The home shows the summary always, with no Hide details", testName = "9a7484ac-812b-4fd8-9c44-32a075f836fc", priority = 4, groups = "UC-049")
    public void theHomeShowsTheSummaryAlwaysWithNoHideDetails() {
        final @NotNull Page page = onTheList();
        atHome(page);
        assertThat(element("summary.card")).isVisible();
        assertThat(element("home.collapse")).hasCount(0);
        page.reload();
        assertThat(element("summary.card")).isVisible();
    }

    @Test(description = "A tab's buttons stand at its head's far end, away from its title", testName = "03e67e78-2aa2-48e3-a17f-21ba8d4a7625", priority = 5, groups = "UC-049")
    public void aTabsButtonsStandAtItsHeadsFarEndAwayFromItsTitle() {
        final @NotNull Page page = onTheList();
        atHome(page);
        element("web.item.entries").click();
        assertThat(element("entries.title")).isVisible();
        final @NotNull BoundingBox title = element("entries.title").boundingBox(), actions = element("entries.actions").boundingBox(),
                content = element("web.content").boundingBox();
        Assert.assertTrue(actions.x + actions.width < title.x, "in Arabic the buttons stand left of the title");
        Assert.assertTrue(actions.x - content.x < 40, "at the head's far end: " + (actions.x - content.x));
    }

    @Test(description = "The project button lists my projects and opens one's home", testName = "6755d992-2ec1-4db7-9217-b7a0515070be", priority = 6, groups = "UC-049")
    public void theProjectButtonListsMyProjectsAndOpensOnesHome() {
        final @NotNull Page page = onTheList();
        final @NotNull String id = firstChoice(page).getAttribute("id").substring("projects.card.".length());
        element("web.project").click();
        assertThat(element("web.projects")).isVisible();
        element("web.projects." + id).click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("home.addEntry." + id)).isVisible();
    }

    /** The line of the summary's category or item standing alone called name. */
    private static @NotNull Locator lineOf(final @NotNull Page page, final @NotNull String name) {
        return page.locator("[id^='summary.category.'][id$='.line']").filter(new Locator.FilterOptions().setHasText(name));
    }

    /** The summary's side, revenue or expenses, opened by its arrow, as the app's tile opens (the owner, 28 Dec 2026). */
    private static void opened(final @NotNull String side) {
        element("summary." + side + ".body").click();
    }

    /** What the summary's categories hold matching selector, the sides' own fold and arrow left out. */
    private static @NotNull Locator inTheCategories(final @NotNull Page page, final @NotNull String selector) {
        return page.locator("[id^='summary.category.'] :is(" + selector + ")");
    }

    @Test(description = "A category of several sheets unfolds on them, with no arrow, and a sheet opens its report", testName = "ad339adc-6e97-45c0-a02c-c865c6b60237",
            priority = 7, groups = "UC-049")
    public void aCategoryOfSeveralSheetsUnfoldsOnThemAndASheetOpensItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String concrete = Ledger.addSheetToWorks(kept, "Concrete");
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull String excavation = Ledger.excavation(kept);
        opened("expenses");
        assertThat(element("summary.item." + excavation + ".open")).isHidden();
        lineOf(page, "Works").click();
        assertThat(element("summary.item." + excavation + ".name")).hasText("Excavation");
        assertThat(element("summary.item." + excavation + ".figure")).containsText("100");
        assertThat(element("summary.item." + concrete + ".name")).hasText("Concrete");
        assertThat(inTheCategories(page, ".arrow")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("summary.item." + excavation + ".open")).isHidden();
        lineOf(page, "Works").press("Enter");
        assertThat(element("summary.item." + excavation + ".open")).isVisible();
        lineOf(page, "Works").press("Enter");
        assertThat(element("summary.item." + excavation + ".open")).isHidden();
        lineOf(page, "Works").click();
        element("summary.item." + excavation + ".open").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "A category holding one sheet opens that sheet's report at once, unfolding nothing", testName = "c19e1894-6701-4875-8cfc-c7ee590077a6", priority = 18, groups = "UC-049")
    public void aCategoryHoldingOneSheetOpensItsReportAtOnce() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.atHome(kept);
        opened("expenses");
        assertThat(inTheCategories(page, "details")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "An item standing alone in the summary opens its report", testName = "4526063f-397a-4808-a254-a63b4943d936", priority = 8, groups = "UC-049")
    public void anItemStandingAloneInTheSummaryOpensItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Villa sales", "side", "revenue", "tables", List.of())).post("/projects/" + kept.projectId() + "/items")
                .then().statusCode(201);
        final @NotNull Page page = Web.atHome(kept);
        opened("revenue");
        lineOf(page, "Villa sales").click();
        assertThat(element("itemReport.path.item")).hasText("Villa sales");
    }

    @Test(description = "A line of the summary opens nothing for whoever may not see reports", testName = "df15abad-1cad-4867-84c3-2718e3088c51", priority = 9, groups = "UC-049")
    public void aLineOfTheSummaryOpensNothingForWhoeverMayNotSeeReports() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.atHome(kept, People.in(kept));
        opened("expenses");
        assertThat(inTheCategories(page, "details, a")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("summary.item." + Ledger.excavation(kept) + ".open")).hasCount(0);
    }

    @Test(description = "A revenue category of several sheets unfolds on them as an expenses one does", testName = "bee165a4-98de-42c9-89b9-644061d4c8a8", priority = 10, groups = "UC-049")
    public void aRevenueCategoryOfSeveralSheetsUnfoldsOnThemAsAnExpensesOneDoes() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String sales = Ledger.addCategory(kept, "Sales", true);
        final @NotNull String flats = Ledger.addSheet(kept, sales, "Flats", "revenue"), shops = Ledger.addSheet(kept, sales, "Shops", "revenue");
        final @NotNull Page page = Web.atHome(kept);
        opened("revenue");
        lineOf(page, "Sales").click();
        assertThat(element("summary.item." + flats + ".name")).hasText("Flats");
        element("summary.item." + shops + ".open").click();
        assertThat(element("itemReport.title")).hasText("Shops");
    }

    @Test(description = "A category showing no sheet opens nothing", testName = "23dabb44-d05e-45c3-b1cb-4d77aeed19a7", priority = 11, groups = "UC-049")
    public void aCategoryShowingNoSheetOpensNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addCategory(kept, "Landscaping", false);
        final @NotNull Page page = Web.atHome(kept);
        opened("expenses");
        assertThat(lineOf(page, "Landscaping")).hasCount(1);
        assertThat(element("summary.sides").locator("a, summary").filter(new Locator.FilterOptions().setHasText("Landscaping"))).hasCount(0);
        lineOf(page, "Landscaping").click();
        assertThat(element("home.title")).isVisible();
    }

    @Test(description = "A star makes a project the default saying so the next visit opens its home straight and a second star clears it", testName = "4dac153f-07ad-461a-b113-6e12fa31d65c", priority = 12, groups = "UC-049")
    public void aStarMakesAProjectTheDefaultSayingSoTheNextVisitOpensItsHomeStraightAndASecondStarClearsIt() {
        final @NotNull Page page = onTheList();
        final @NotNull String id = firstChoice(page).getAttribute("id").substring("projects.card.".length());
        final @NotNull String name = firstChoice(page).locator("span").first().textContent();
        element("web.project").click();
        element("projects.star." + id).click();
        assertThat(element("projects.star." + id)).hasAttribute("aria-pressed", "true");
        assertThat(element("web.projects.notice")).containsText(name);
        page.navigate(Web.URL);
        assertThat(element("home.title")).hasText(name);
        element("web.project").click();
        element("projects.star." + id).click();
        assertThat(element("projects.star." + id)).hasAttribute("aria-pressed", "false");
    }

    @Test(description = "What waits shows on the home to whoever sees approvals and to no one else", testName = "f12145a8-0079-49f5-b5da-1f3508e456fc", priority = 13, groups = "UC-049")
    public void whatWaitsShowsOnTheHomeToWhoeverSeesApprovalsAndToNoOneElse() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        Web.atHome(kept);
        assertThat(element("summary.pendingExpenses")).containsText("100.00");
        Web.atHome(kept, People.in(kept));
        assertThat(element("summary.surplus")).isVisible();
        assertThat(element("summary.pending")).hasCount(0);
    }

    @Test(description = "My custody shows on the home of whoever holds it while it is active", testName = "99c1a4cd-e4ab-43d3-9cde-e73cae7a846f", priority = 14, groups = "UC-049")
    public void myCustodyShowsOnTheHomeOfWhoeverHoldsItWhileItIsActive() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String manager = given(Api.as(token)).get(path + "/users").then().statusCode(200).extract().path("find { it.displayName == '" + kept.manager().displayName() + "' }.id");
        given(Api.as(token)).body(Map.of("name", "Site cash", "type", "cashCustody", "custodianId", manager)).post(path + "/accounts").then().statusCode(200);
        final @NotNull String custody = given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.name == 'Site cash' }.id");
        Web.atHome(kept);
        assertThat(element("home.custodyName." + custody)).containsText("Site cash");
        assertThat(element("home.custodyBalance." + custody)).containsText("0.00");
        given(Api.as(token)).post(path + "/accounts/" + custody + "/disable").then().statusCode(200);
        Web.atHome(kept);
        assertThat(element("summary.surplus")).isVisible();
        assertThat(element("home.custody." + custody)).hasCount(0);
    }

    @Test(description = "A project one may not open is neither chosen nor starred", testName = "f1627642-83f6-4e0f-961c-d9f4b2cdc5d1", priority = 15, groups = "UC-049")
    public void aProjectOneMayNotOpenIsNeitherChosenNorStarred() {
        final @NotNull Ledger.Kept other = Ledger.withNoEntries();
        final @NotNull Page page = onTheList();
        Assert.assertEquals(page.request().post(Web.URL + "/project/" + other.projectId()).status(), 404);
        Assert.assertEquals(page.request().post(Web.URL + "/project/" + other.projectId() + "/default").status(), 404);
        page.reload();
        assertThat(element("projects.title")).hasText(Words.of("ar", "projects.choose"));
    }

    @Test(description = "Without see expenses the homes category lines stay with their totals and open nothing", testName = "5f467227-fef4-4ff1-973e-51ee7e480373", priority = 16, groups = "UC-049")
    public void withoutSeeExpensesTheHomesCategoryLinesStayWithTheirTotalsAndOpenNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.atHome(kept, People.in(kept, "seeItemReports"));
        opened("expenses");
        assertThat(lineOf(page, "Works")).containsText("100.00");
        assertThat(inTheCategories(page, "details, a")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("home.title")).isVisible();
        final @NotNull Page seeing = Web.atHome(kept, People.in(kept, "seeItemReports", "seeExpenses"));
        opened("expenses");
        lineOf(seeing, "Works").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "An entry or an account of another project is not found by its address, and Change says the entry cannot be changed",
            testName = "a526b3db-7045-4d49-a093-b130098b620a", priority = 17, groups = "UC-049")
    public void anEntryOrAnAccountOfAnotherProjectIsNotFoundByItsAddressAndChangeSaysTheEntryCannotBeChanged() {
        final @NotNull Ledger.Kept other = Ledger.withEntries(List.of(), List.of(300));
        final @NotNull String entry = other.entryIds().get(0);
        final @NotNull String accounts = "/projects/" + other.projectId() + "/accounts";
        final @NotNull String token = People.token(other.manager());
        final @NotNull String bank = given(Api.as(token)).get(accounts).then().statusCode(200).extract().path("find { it.name == 'Bank' }.id");
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        final @NotNull RequestOptions typed = RequestOptions.create().setForm(FormData.create().set("amount", "1").set("name", "Renamed").set("entry", entry)
                .set("quickAddName", "Supplier A"));
        Assert.assertEquals(page.request().get(Web.URL + "/details/entry/" + entry).status(), 404);
        Assert.assertEquals(page.request().post(Web.URL + "/entry/" + entry, typed).status(), 404);
        Assert.assertEquals(page.request().get(Web.URL + "/details/account/" + bank).status(), 404);
        Assert.assertEquals(page.request().post(Web.URL + "/account/" + bank + "/disable").status(), 404);
        Assert.assertEquals(page.request().post(Web.URL + "/account/" + bank + "/edit", typed).status(), 404);
        Assert.assertTrue(page.request().post(Web.URL + "/entry/supplier", typed).text().contains(Words.of("ar", "approvals.unknownEntry")), "Quick add on Change");
        Assert.assertEquals(given(Api.as(token)).get(accounts).then().statusCode(200).extract().path("find { it.name == 'Bank' }.isActive"), Boolean.TRUE);
        Assert.assertEquals(given(Api.as(token)).get("/projects/" + other.projectId() + "/entries/" + entry).then().statusCode(200).extract().jsonPath()
                .getDouble("entry.amount"), 300.0, 0);
    }

    @Test(description = "The home shows the net cost only in «البيع والربح», which shows only while the project sells", testName = "21948b8c-aa5f-4bf3-915b-f5076091062b",
            priority = 19, groups = "UC-049")
    public void theHomeShowsTheNetCostOnlyInSalesAndProfitWhichShowsOnlyWhileTheProjectSells() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.atHome(kept);
        assertThat(element("summary.netCost")).hasCount(0);
        assertThat(element("summary.sales.card")).hasCount(0);
        Ledger.sells(kept, true);
        Web.atHome(kept);
        assertThat(element("summary.sales.label")).hasText(Words.of("ar", "summary.salesAndProfit"));
        assertThat(element("summary.sales.sales.figure")).hasText("0.00");
        assertThat(element("summary.sales.netCost.name")).hasText(Words.of("ar", "summary.netCost"));
        assertThat(element("summary.sales.netCost.figure")).hasText("100.00");
        assertThat(element("summary.sales.netProfit.figure")).hasText("(100.00)");
        assertThat(element("summary.sales.profitPercent.figure")).hasText("-100.0000000000%");
    }

    @Test(description = "«رأس المال» on the home opens its report, and stands gray without seePartnersEquity, saying why", testName = "2fbbcde7-10e2-4780-a55f-c75e1f8a9028",
            priority = 21, groups = "UC-049")
    public void theCapitalOnTheHomeOpensItsReportAndStandsGrayWithoutSeePartnersEquity() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.atHome(kept);
        element("summary.capital.open").click();
        assertThat(element("itemReport.title")).hasText(Words.of("ar", "items.capital"));
        Web.atHome(kept, People.in(kept));
        assertThat(element("summary.capital")).isVisible();
        assertThat(element("summary.capital.open")).hasAttribute("aria-disabled", "true");
        assertThat(element("summary.capital.open")).hasAttribute("title", Words.needs("seePartnersEquity"));
    }

    @Test(description = "«المبيعات» in «البيع والربح» opens its report, and stands gray without seeRevenue, saying why", testName = "145d00d4-52e8-45ac-8680-7c6d3895237b",
            priority = 22, groups = "UC-049")
    public void theSalesInSalesAndProfitOpenTheirReportAndStandGrayWithoutSeeRevenue() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.sells(kept, true);
        Web.atHome(kept);
        element("summary.sales.sales.open").click();
        assertThat(element("itemReport.title")).hasText(Words.of("ar", "items.sales"));
        Web.atHome(kept, People.in(kept, "seeSummary"));
        assertThat(element("summary.sales.sales.figure")).hasText("0.00");
        assertThat(element("summary.sales.sales.open")).hasAttribute("aria-disabled", "true");
        assertThat(element("summary.sales.sales.open")).hasAttribute("title", Words.needs("seeRevenue"));
    }

    @Test(description = "«التوزيعات» in «البيع والربح» opens its report, and stands gray without seePartnersEquity, saying why", testName = "ab8809f1-23e5-4504-a14a-1a007038045a",
            priority = 23, groups = "UC-049")
    public void theDistributionsInSalesAndProfitOpenTheirReportAndStandGrayWithoutSeePartnersEquity() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.sells(kept, true);
        Web.atHome(kept);
        element("summary.sales.distributions.open").click();
        assertThat(element("itemReport.title")).hasText(Words.of("ar", "items.distributions"));
        Web.atHome(kept, People.in(kept, "seeSummary"));
        assertThat(element("summary.sales.distributions.figure")).hasText("0.00");
        assertThat(element("summary.sales.distributions.open")).hasAttribute("aria-disabled", "true");
        assertThat(element("summary.sales.distributions.open")).hasAttribute("title", Words.needs("seePartnersEquity"));
    }
}
