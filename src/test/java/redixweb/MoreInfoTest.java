// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static io.restassured.RestAssured.given;
import redix.support.Api;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.Limits;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's More info (redix-api #175, UC-006), on a new manager's project made through the API. */
public class MoreInfoTest {
    /** More info of a new manager's project, signed in as its manager. */
    private static @NotNull Page onProjectInfo() {
        return Web.on(Ledger.withNoEntries(), "projectInfo");
    }

    /** A map link no place answers, which a project's location may hold. */
    private static final @NotNull String MAP_LINK = "https://maps.app.goo.gl/AbC123xYz";

    @Test(description = "More info's Rename, Add unit and the description are kept as the app's dialogs", testName = "9a4e2c7b-5d1f-4b3a-8e6c-0f2d7a9c4b15", priority = 1, groups = "UC-006")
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
        assertThat(page.locator("[id^='projectInfo.unit.']").filter(new Locator.FilterOptions().setHasText("B7"))).isVisible();
        element("projectInfo.description").fill("Six villas around a garden");
        element("projectInfo.saveDescription").click();
        assertThat(element("projectInfo.notice")).hasText(Words.of("ar", "projectInfo.saved"));
    }

    @Test(description = "Close the project, asked first, leaves it read only", testName = "c5d8a1f3-7b2e-4c9d-a4f6-3e1b0c8d2a74", priority = 2, groups = "UC-006")
    public void closeTheProjectAskedFirstLeavesItReadOnly() {
        onProjectInfo();
        element("projectInfo.close").click();
        assertThat(element("projectInfo.question")).hasText(Words.of("ar", "projects.closeQuestion"));
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.details")).containsText(Words.of("ar", "projects.readOnly"));
        assertThat(element("projectInfo.rename")).isDisabled();
        assertThat(element("projectInfo.close")).isDisabled();
        assertThat(element("projectInfo.changeLocation")).isDisabled();
    }

    @Test(description = "A project's time zone is chosen among the API's own", testName = "3768c941-21d7-4621-84ed-f8749f4d836f", priority = 3, groups = "UC-005")
    public void aProjectsTimeZoneIsChosenAmongTheApisOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> zones = given(Api.as(People.token(kept.manager()))).get("/time-zones").then().statusCode(200).extract().jsonPath().getList("name");
        final @NotNull Page page = Web.on(kept, "projectInfo");
        element("projectInfo.changeTimeZone").click();
        assertThat(page.locator("[id^='projectInfo.timeZoneOption.'][id$='.input']")).hasCount(zones.size());
        for (final @NotNull String zone : zones) {
            assertThat(element("projectInfo.timeZoneOption." + zone + ".input")).hasCount(1);
        }
    }

    @Test(description = "A manager keeps a location and it opens in a new tab", testName = "2e0f1941-45c3-4ec3-a672-390188fc799c", priority = 4, groups = "UC-006")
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

    @Test(description = "A link that is not https is refused by the field before it is sent", testName = "7b55d706-4ec0-41ee-85d9-b6bd7af2646a", priority = 5, groups = "UC-006")
    public void aLinkThatIsNotHttpsIsRefusedByTheFieldBeforeItIsSent() {
        onProjectInfo();
        element("projectInfo.changeLocation").click();
        assertThat(element("projectInfo.field")).hasAttribute("maxlength", "2000");
        for (final @NotNull String typed : List.of("Al Yasmin, Riyadh", "http://maps.google.com/?q=24.7,46.6", "https://maps.google.com/?q=Al Yasmin")) {
            element("projectInfo.field").fill(typed);
            element("projectInfo.formSave").click();
            assertThat(element("projectInfo.form")).isVisible();
            Assert.assertFalse((Boolean) element("projectInfo.field").evaluate("field => field.validity.valid"), typed);
        }
        assertThat(element("projectInfo.noLocation")).isVisible();
    }

    @Test(description = "A member reads the location with its change button gray", testName = "c82869de-ba1c-45c0-a579-79ce88642981", priority = 6, groups = "UC-006")
    public void aMemberReadsTheLocationWithItsChangeButtonGray() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        given(Api.as(People.token(kept.manager()))).body(Map.of("location", MAP_LINK)).put("/projects/" + kept.projectId() + "/location").then().statusCode(200);
        Web.on(kept, People.in(kept), "projectInfo");
        assertThat(element("projectInfo.openLocation")).hasAttribute("href", MAP_LINK);
        assertThat(element("projectInfo.changeLocation")).isDisabled();
    }

    @Test(description = "A time zone chosen in More info is kept, and the form opens on it", testName = "208efbcd-b400-42d2-bb67-850909a1e78a", priority = 7, groups = "UC-005")
    public void aTimeZoneChosenInMoreInfoIsKeptAndTheFormOpensOnIt() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> zones = given(Api.as(People.token(kept.manager()))).get("/time-zones").then().statusCode(200).extract().jsonPath().getList("name");
        Web.on(kept, "projectInfo");
        element("projectInfo.changeTimeZone").click();
        final @NotNull String other = zones.stream().filter(zone -> !element("projectInfo.timeZoneOption." + zone + ".input").isChecked()).findFirst().orElseThrow();
        element("projectInfo.timeZoneOption." + other).click();
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.form")).hasCount(0);
        element("projectInfo.changeTimeZone").click();
        assertThat(element("projectInfo.timeZoneOption." + other + ".input")).isChecked();
    }

    @Test(description = "A unit added in More info is renamed and removed from its row", testName = "ffe0db86-4fa9-42ef-b251-ea81385ec13d", priority = 8, groups = "UC-006")
    public void aUnitAddedInMoreInfoIsRenamedAndRemovedFromItsRow() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "projectInfo");
        element("projectInfo.addUnit").click();
        element("projectInfo.field").fill("B7");
        element("projectInfo.formSave").click();
        final @NotNull String unit = page.locator("[id^='projectInfo.unitRow.']").filter(new Locator.FilterOptions().setHasText("B7"))
                .getAttribute("id").substring("projectInfo.unitRow.".length());
        element("projectInfo.renameUnit." + unit).click();
        assertThat(element("projectInfo.field")).hasValue("B7");
        element("projectInfo.field").fill("B8");
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.unit." + unit)).hasText("B8");
        element("projectInfo.deleteUnit." + unit).click();
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.unitRow." + unit)).hasCount(0);
    }

    @Test(description = "More info's forms refuse a form or a unit there is none of and a change without its permission by their addresses, and a name too long keeps what was typed saying why",
            testName = "ee8cbcca-27fe-456b-b764-2ad171c5b7de", priority = 9, groups = "UC-006")
    public void moreInfosFormsRefuseAFormOrAUnitThereIsNoneOfAndAChangeWithoutItsPermissionAndANameTooLongKeepsWhatWasTypedSayingWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page managers = Web.on(kept, "projectInfo");
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        Assert.assertEquals(managers.request().get(Web.URL + "/details/project-info/other").status(), 404);
        Assert.assertEquals(managers.request().get(Web.URL + "/details/project-info/unit?unit=" + elsewhere).status(), 404);
        Assert.assertEquals(managers.request().post(Web.URL + "/project-info/other").status(), 404);
        Assert.assertEquals(managers.request().post(Web.URL + "/project-info/deleteUnit", RequestOptions.create().setForm(FormData.create().set("unit", elsewhere))).status(), 404);
        final @NotNull String tooLong = "n".repeat(Integer.parseInt(Limits.of("nameMaxLength")) + 1);
        final @NotNull String refused = managers.request().post(Web.URL + "/project-info/rename", RequestOptions.create().setForm(FormData.create().set("value", tooLong))).text();
        Assert.assertTrue(refused.contains(Words.of("ar", "projects.invalidName")), refused);
        Assert.assertTrue(refused.contains(tooLong), "the name typed is kept");
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        Assert.assertEquals(member.request().post(Web.URL + "/project-info/rename", RequestOptions.create().setForm(FormData.create().set("value", "Other name"))).status(), 403);
    }

    @Test(description = "More info's «تفعيل البيع», once ticked, shows «البيع والربح» on the home", testName = "0e32686e-2121-40c1-bab5-0765364367bc", priority = 10, groups = "UC-006")
    public void moreInfosSellingOnceTickedShowsSalesAndProfitOnTheHome() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "projectInfo");
        assertThat(element("projectInfo.sells.label")).hasText(Words.of("ar", "projects.sells"));
        assertThat(element("projectInfo.sells.input")).not().isChecked();
        page.waitForResponse(saved -> saved.url().endsWith("/project-info/sells"), () -> element("projectInfo.sells.input").click());
        assertThat(element("projectInfo.sells.input")).isChecked();
        Web.atHome(kept);
        assertThat(element("summary.sales.card")).isVisible();
    }

    @Test(description = "More info's «تفعيل البيع» stands gray without editProject, saying why", testName = "2d86ca30-0bc1-44e3-b6a5-f1539587e5d5", priority = 11, groups = "UC-006")
    public void moreInfosSellingStandsGrayWithoutEditProject() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept), "projectInfo");
        assertThat(element("projectInfo.sells.input")).isDisabled();
        assertThat(element("projectInfo.sells.input")).hasAttribute("title", Words.needs("editProject"));
    }
}
