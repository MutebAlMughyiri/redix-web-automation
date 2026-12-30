// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;

/** The web's project history and My history (redix-api #172, UC-069), on a new manager's project made through the API. */
public class HistoryTest {
    @Test(description = "The project history lists the entries approved, and narrows to a kind", testName = "ef14bcf2-2bf6-459f-8980-d6c8baca4c19", priority = 1, groups = "UC-069")
    public void theProjectHistoryListsTheEntriesApprovedAndNarrowsToAKind() {
        final @NotNull Page page = Web.atHome(Ledger.withEntries(List.of(100), List.of()));
        element("web.item.projectHistory").click();
        assertThat(element("projectHistory.title")).hasText(Words.of("ar", "history.projectTitle"));
        assertThat(page.locator("[id^='projectHistory.line.']").first()).isVisible();
        Web.openSearch("projectHistory");
        element("projectHistory.filter").click();
        element("projectHistory.kindChoice.label").click();
        element("projectHistory.kind.accounts").click();
        page.keyboard().press("Escape");
        assertThat(element("projectHistory.kindChoice.chosen")).hasText(Words.of("ar", "history.area.accounts"));
        assertThat(page.locator("[id^='projectHistory.line.']").filter(new Locator.FilterOptions().setHasText("Bank")).first()).isVisible();
    }

    @Test(description = "My history, from the top bar, lists my signing in", testName = "7f48c39b-09af-4d0e-b148-89c69a4f39d9", priority = 2, groups = "UC-069")
    public void myHistoryFromTheTopBarListsMySigningIn() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        Web.openAccount("web.myHistory");
        assertThat(element("myHistory.title")).hasText(Words.of("ar", "history.myTitle"));
        assertThat(page.locator("[id^='myHistory.line.']").filter(new Locator.FilterOptions().setHasText(Words.of("ar", "history.login.signIn"))).first()).isVisible();
    }

    @Test(description = "My history narrows to signing in, the fingerprint and the details, and offers no password kind", testName = "58e69b2e-e3d4-4b94-a652-1180c612a662", priority = 3, groups = "UC-069")
    public void myHistoryNarrowsToSigningInTheFingerprintAndTheDetailsAndOffersNoPasswordKind() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        Web.openAccount("web.myHistory");
        Web.openSearch("myHistory");
        element("myHistory.filter").click();
        element("myHistory.kindChoice.label").click();
        assertEquals(page.locator("label[id^='myHistory.kind.']").evaluateAll("labels => labels.map(label => label.id)"),
                List.of("myHistory.kind.signIn", "myHistory.kind.biometrics", "myHistory.kind.details"));
    }

    @Test(description = "A choice added to a list column on its own is a line of its own", testName = "8440e90c-5665-4bed-9046-ee74c6dc2ed7", priority = 4, groups = "UC-069")
    public void aChoiceAddedToAListColumnOnItsOwnIsALineOfItsOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String columns = "/projects/" + kept.projectId() + "/columns";
        final @NotNull String grade = given(Api.as(token)).body(Map.of("name", "Grade", "holds", "list", "showInReports", false, "choices", List.of("A"))).post(columns).then()
                .statusCode(201).extract().path("id");
        given(Api.as(token)).body(Map.of("name", "B")).post(columns + "/" + grade + "/choices").then().statusCode(200);
        final @NotNull Page page = Web.atHome(kept);
        element("web.item.projectHistory").click();
        final @NotNull String created = String.join(" ", Words.of("ar", "history.action.created"), Words.of("ar", "history.thing.columnChoice"), "B");
        assertThat(page.locator("[id^='projectHistory.what.']").first()).containsText(created);
    }

    @Test(description = "Scrolling to the end adds the next page of a full history, keeping its kind, and a history the person may not read is not found", testName = "ea3b1810-4f61-4370-af68-929f0a8dc1b3", priority = 5, groups = "UC-069")
    public void scrollingToTheEndAddsTheNextPageOfAFullHistoryKeepingItsKindAndAHistoryThePersonMayNotReadIsNotFound() {
        final int pageSize = People.NUMBER_OF_ROWS;
        final @NotNull Ledger.Kept kept = Ledger.withEntries(Collections.nCopies(pageSize + 1, 100), List.of());
        final @NotNull Page page = Web.atHome(kept);
        // A window shorter than a page of lines, so the mark is out of view until the test scrolls to it.
        page.setViewportSize(Web.WIDTH, 400);
        element("web.item.projectHistory").click();
        Web.openSearch("projectHistory");
        element("projectHistory.filter").click();
        element("projectHistory.kindChoice.label").click();
        element("projectHistory.kind.entries").click();
        page.waitForResponse(answer -> answer.url().contains("area=entries"), () -> page.keyboard().press("Escape"));
        final @NotNull Locator lines = page.locator("[id^='projectHistory.line.']");
        assertThat(lines).hasCount(pageSize);
        Web.idle();
        page.waitForResponse(answer -> answer.url().contains("before="), () -> element("projectHistory.next").scrollIntoViewIfNeeded());
        assertThat(lines.nth(pageSize)).isVisible();
        assertThat(lines.filter(new Locator.FilterOptions().setHasText("Bank"))).hasCount(0);
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        assertEquals(member.request().get(Web.URL + "/project-history").status(), 404);
        final @NotNull Page outsider = Web.page();
        Web.signIn(People.newcomer());
        assertEquals(outsider.request().get(Web.URL + "/project-history").status(), 404);
    }

    @Test(description = "The project history says a permission by its word and the name a renamed account had", testName = "f88fa7b4-b33d-4187-9baf-b4bd49481dd3", priority = 6, groups = "UC-069")
    public void theProjectHistorySaysAPermissionByItsWordAndTheNameARenamedAccountHad() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String accounts = "/projects/" + kept.projectId() + "/accounts";
        final @NotNull String bank = given(Api.as(token)).get(accounts).then().statusCode(200).extract().path("find { it.type == 'bank' }.id");
        given(Api.as(token)).body(Map.of("name", "Reserve")).put(accounts + "/" + bank).then().statusCode(200);
        People.in(kept, "seeAccounts");
        final @NotNull Page page = Web.atHome(kept);
        element("web.item.projectHistory").click();
        final @NotNull Locator lines = page.locator("[id^='projectHistory.what.']");
        assertThat(lines.filter(new Locator.FilterOptions().setHasText(Words.of("ar", "history.nameWas").replace("{0}", "Bank"))).first()).containsText("Reserve");
        assertThat(lines.filter(new Locator.FilterOptions().setHasText(Words.of("ar", "permissions.seeAccounts"))).first()).isVisible();
    }
}
