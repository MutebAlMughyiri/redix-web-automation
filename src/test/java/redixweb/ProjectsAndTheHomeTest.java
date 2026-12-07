// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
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

    @Test(description = "With no default project, the home lists my projects and choosing one opens its home", testName = "b5123465-502b-407e-83db-c0917f9e95b2", priority = 1)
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
            priority = 2)
    public void theHomeListsNoEntriesAndAddEntryStandsGrayForWhoeverMayNotEnterThem() {
        final @NotNull Page page = onTheList();
        final @NotNull String id = atHome(page);
        assertThat(page.locator("[id^='entries.row.'], [id^='home.entriesEmpty.']")).hasCount(0);
        assertThat(element("home.addEntry." + id)).isDisabled();
        assertThat(element("summary.surplus")).containsText("0.00");
        assertThat(element("summary.pending")).hasCount(0);
    }

    @Test(description = "Revenue and Expenses show their categories side by side, and neither side folds", testName = "34a45ba1-49fe-48b1-a437-e77cf592c9a8", priority = 3)
    public void revenueAndExpensesShowTheirCategoriesSideBySideAndNeitherSideFolds() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("summary.revenue.shares")).isVisible();
        assertThat(element("summary.expenses.shares")).containsText("Works");
        element("summary.revenue.body").click();
        assertThat(element("summary.expenses.shares")).isVisible();
        final @NotNull BoundingBox page = element("home.page").boundingBox(), content = element("web.content").boundingBox();
        Assert.assertTrue(Math.abs((page.x + page.width / 2) - (content.x + content.width / 2)) < 20, "the home stands in the middle of the page");
    }

    @Test(description = "The home shows the summary always, with no Hide details", testName = "9a7484ac-812b-4fd8-9c44-32a075f836fc", priority = 4)
    public void theHomeShowsTheSummaryAlwaysWithNoHideDetails() {
        final @NotNull Page page = onTheList();
        atHome(page);
        assertThat(element("summary.card")).isVisible();
        assertThat(element("home.collapse")).hasCount(0);
        page.reload();
        assertThat(element("summary.card")).isVisible();
    }

    @Test(description = "A tab's buttons stand at its head's far end, away from its title", testName = "03e67e78-2aa2-48e3-a17f-21ba8d4a7625", priority = 5)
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

    @Test(description = "The project button lists my projects and opens one's home", testName = "6755d992-2ec1-4db7-9217-b7a0515070be", priority = 6)
    public void theProjectButtonListsMyProjectsAndOpensOnesHome() {
        final @NotNull Page page = onTheList();
        final @NotNull String id = firstChoice(page).getAttribute("id").substring("projects.card.".length());
        element("web.project").click();
        assertThat(element("web.projects")).isVisible();
        element("web.projects." + id).click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("home.addEntry." + id)).isVisible();
    }

    /** The home of kept's project, signed in as person. */
    private static @NotNull Page atHomeOf(final @NotNull Ledger.Kept kept, final @NotNull Person person) {
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        return page;
    }

    /** Adds to kept's Works, as its manager, an expenses sheet called name with no table, and answers its id. */
    private static @NotNull String addSheetToWorks(final @NotNull Ledger.Kept kept, final @NotNull String name) {
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String works = given(Api.as(People.token(kept.manager()))).get(path + "/entry-tables").then().statusCode(200).extract()
                .path("find { it.name == 'Works' }.id");
        return given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "type", "expenses", "categoryId", works, "tables", List.of()))
                .post(path + "/items").then().statusCode(201).extract().path("id");
    }

    /** The line of the summary's category or item standing alone called name. */
    private static @NotNull Locator lineOf(final @NotNull Page page, final @NotNull String name) {
        return page.locator("[id^='summary.category.'][id$='.line']").filter(new Locator.FilterOptions().setHasText(name));
    }

    @Test(description = "A category of several sheets unfolds on them, with no arrow, and a sheet opens its report", testName = "ad339adc-6e97-45c0-a02c-c865c6b60237",
            priority = 7)
    public void aCategoryOfSeveralSheetsUnfoldsOnThemAndASheetOpensItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String concrete = addSheetToWorks(kept, "Concrete");
        final @NotNull Page page = atHomeOf(kept, kept.manager());
        final @NotNull String excavation = Ledger.excavation(kept);
        assertThat(element("summary.item." + excavation + ".open")).isHidden();
        lineOf(page, "Works").click();
        assertThat(element("summary.item." + excavation + ".name")).hasText("Excavation");
        assertThat(element("summary.item." + excavation + ".figure")).containsText("100");
        assertThat(element("summary.item." + concrete + ".name")).hasText("Concrete");
        assertThat(element("summary.card").locator(".arrow")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("summary.item." + excavation + ".open")).isHidden();
        lineOf(page, "Works").click();
        element("summary.item." + excavation + ".open").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "A category holding one sheet opens that sheet's report at once, unfolding nothing", testName = "c19e1894-6701-4875-8cfc-c7ee590077a6", priority = 7)
    public void aCategoryHoldingOneSheetOpensItsReportAtOnce() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = atHomeOf(kept, kept.manager());
        assertThat(element("summary.card").locator("details")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "An item standing alone in the summary opens its report", testName = "4526063f-397a-4808-a254-a63b4943d936", priority = 8)
    public void anItemStandingAloneInTheSummaryOpensItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull Page page = atHomeOf(kept, kept.manager());
        lineOf(page, "رأس المال").click();
        assertThat(element("itemReport.title")).hasText("رأس المال");
    }

    @Test(description = "A line of the summary opens nothing for whoever may not see reports", testName = "df15abad-1cad-4867-84c3-2718e3088c51", priority = 9)
    public void aLineOfTheSummaryOpensNothingForWhoeverMayNotSeeReports() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = atHomeOf(kept, People.in(kept));
        assertThat(element("summary.card").locator("details, a")).hasCount(0);
        lineOf(page, "Works").click();
        assertThat(element("home.title")).isVisible();
        assertThat(element("summary.item." + Ledger.excavation(kept) + ".open")).hasCount(0);
    }
}
