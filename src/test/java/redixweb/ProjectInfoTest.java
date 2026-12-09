// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static io.restassured.RestAssured.given;
import redix.support.Api;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's More info (redix-api #175, UC-006), on a new manager's project made through the API. */
public class ProjectInfoTest {
    /** More info of a new manager's project, signed in as its manager. */
    private static @NotNull Page onProjectInfo() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.title")).isVisible();
        return page;
    }

    /** A map link no place answers, which a project's location may hold. */
    private static final @NotNull String MAP_LINK = "https://maps.app.goo.gl/AbC123xYz";

    @Test(description = "More info's Rename, Add unit and the description are kept as the app's dialogs", testName = "9a4e2c7b-5d1f-4b3a-8e6c-0f2d7a9c4b15", priority = 1)
    public void moreInfosRenameAddUnitAndTheDescriptionAreKeptAsTheAppsDialogs() {
        final @NotNull Page page = onProjectInfo();
        element("projectInfo.rename").click();
        element("projectInfo.field").fill("Garden villas");
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.name")).hasText("Garden villas");
        assertThat(element("web.project")).containsText("Garden villas");
        element("projectInfo.addUnit").click();
        element("projectInfo.field").fill("B7");
        element("projectInfo.formSave").click();
        assertThat(page.locator("[id^='projectInfo.unit.']").filter(new com.microsoft.playwright.Locator.FilterOptions().setHasText("B7"))).isVisible();
        element("projectInfo.description").fill("Six villas around a garden");
        element("projectInfo.saveDescription").click();
        assertThat(element("projectInfo.notice")).hasText(Words.of("ar", "projectInfo.saved"));
    }

    @Test(description = "Close the project, asked first, leaves it read only", testName = "c5d8a1f3-7b2e-4c9d-a4f6-3e1b0c8d2a74", priority = 2)
    public void closeTheProjectAskedFirstLeavesItReadOnly() {
        onProjectInfo();
        element("projectInfo.close").click();
        assertThat(element("projectInfo.question")).hasText(Words.of("ar", "projects.closeQuestion"));
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.details")).containsText(Words.of("ar", "projects.readOnly"));
        assertThat(element("projectInfo.rename")).isDisabled();
        assertThat(element("projectInfo.close")).isDisabled();
    }

    @Test(description = "A project's time zone is chosen among the API's own", testName = "3768c941-21d7-4621-84ed-f8749f4d836f", priority = 3)
    public void aProjectsTimeZoneIsChosenAmongTheApisOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull List<String> zones = given(Api.as(People.token(kept.manager()))).get("/time-zones").then().statusCode(200).extract().jsonPath().getList("name");
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        Web.openItem("projectInfo");
        element("projectInfo.changeTimeZone").click();
        assertThat(page.locator("[id^='projectInfo.timeZoneOption.'][id$='.input']")).hasCount(zones.size());
        for (final @NotNull String zone : zones) {
            assertThat(element("projectInfo.timeZoneOption." + zone + ".input")).hasCount(1);
        }
    }

    @Test(description = "A manager keeps a location and it opens in a new tab", testName = "2e0f1941-45c3-4ec3-a672-390188fc799c", priority = 4)
    public void aManagerKeepsALocationAndItOpensInANewTab() {
        onProjectInfo();
        assertThat(element("projectInfo.noLocation")).hasText(Words.of("ar", "projectInfo.noLocation"));
        element("projectInfo.changeLocation").click();
        assertThat(element("projectInfo.field.label")).hasText(Words.of("ar", "projectInfo.locationLink"));
        element("projectInfo.field").fill(MAP_LINK);
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.openLocation")).hasText(Words.of("ar", "projectInfo.openLocation"));
        assertThat(element("projectInfo.openLocation")).hasAttribute("href", MAP_LINK);
        assertThat(element("projectInfo.openLocation")).hasAttribute("target", "_blank");
        assertThat(element("projectInfo.noLocation")).hasCount(0);
    }

    @Test(description = "A link that is not https is refused by the field before it is sent", testName = "7b55d706-4ec0-41ee-85d9-b6bd7af2646a", priority = 5)
    public void aLinkThatIsNotHttpsIsRefusedByTheFieldBeforeItIsSent() {
        onProjectInfo();
        element("projectInfo.changeLocation").click();
        for (final @NotNull String typed : List.of("Al Yasmin, Riyadh", "http://maps.google.com/?q=24.7,46.6")) {
            element("projectInfo.field").fill(typed);
            element("projectInfo.formSave").click();
            assertThat(element("projectInfo.form")).isVisible();
            Assert.assertFalse((Boolean) element("projectInfo.field").evaluate("field => field.validity.valid"), typed);
        }
        assertThat(element("projectInfo.noLocation")).isVisible();
    }

    @Test(description = "A member reads the location with its change button gray", testName = "c82869de-ba1c-45c0-a579-79ce88642981", priority = 6)
    public void aMemberReadsTheLocationWithItsChangeButtonGray() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        given(Api.as(People.token(kept.manager()))).body(Map.of("location", MAP_LINK)).put("/projects/" + kept.projectId() + "/location").then().statusCode(200);
        Web.page();
        Web.signIn(People.in(kept));
        element("projects.card." + kept.projectId()).click();
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.openLocation")).hasAttribute("href", MAP_LINK);
        assertThat(element("projectInfo.changeLocation")).isDisabled();
    }
}
