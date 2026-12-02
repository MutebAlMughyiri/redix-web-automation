// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import java.time.LocalDate;
import static io.restassured.RestAssured.given;
import java.util.Map;
import redix.support.Api;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** Register new project on the web (redix-api #164, UC-066): from the sign-in, with the manager's own new login. */
public class RegisterAProjectTest {
    /** Opens Register new project from the sign-in, once the form has given the project's name the focus. */
    private static @NotNull Page onTheForm() {
        final @NotNull Page page = Web.page();
        element("signIn.registerProject").click();
        assertThat(element("newProject.name")).isFocused();
        return page;
    }

    /**
     * Adds what to the list through its field and Enter, once the list came back with the cursor in its field: the new field has no value, and
     * takes the focus only after htmx has settled it and bound its Enter, so the next one typed is not pressed into a field still being set up.
     */
    private static void added(final @NotNull String field, final @NotNull String what) {
        element(field).fill(what);
        element(field).press("Enter");
        assertThat(element(field)).hasValue("");
        assertThat(element(field)).isFocused();
    }

    /** Fills the whole form for a manager whose username is username, with two units and a partner. */
    private static void filled(final @NotNull String username) {
        element("newProject.name").fill("Project " + username);
        added("newProject.unitName", "A1");
        added("newProject.unitName", "A2");
        added("newProject.partnerName", "Partner A");
        element("newProject.managerName").fill("Manager " + username);
        element("newProject.username").fill(username);
        element("newProject.mobile").fill("0500000000");
        element("newProject.password").fill(People.PASSWORD);
    }

    private static @NotNull String newUsername() {
        return "manager" + ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999);
    }

    @Test(description = "Register new project opens its form in the sign-in's place, and Cancel goes back", testName = "1f475da5-779f-475d-a87c-0e04ecb2c2e5", priority = 1)
    public void registerNewProjectOpensItsFormInTheSignInsPlaceAndCancelGoesBack() {
        onTheForm();
        assertThat(element("newProject.title")).hasText(Words.of("ar", "projects.new"));
        assertThat(element("newProject.hint")).hasText(Words.of("ar", "register.hint"));
        assertThat(element("legal.agreement")).hasText(Words.of("ar", "legal.agreement"));
        assertThat(element("signIn.username")).hasCount(0);
        element("newProject.cancel").click();
        assertThat(element("signIn.username")).isFocused();
    }

    @Test(description = "Units and partners are added one at a time, by Enter or Add, and removed", testName = "ca44adb9-bce5-4fcf-8836-4aacf0eead9c", priority = 2)
    public void unitsAndPartnersAreAddedOneAtATimeByEnterOrAddAndRemoved() {
        onTheForm();
        added("newProject.unitName", "A1");
        element("newProject.unitName").fill("A2");
        element("newProject.addUnit").click();
        assertThat(element("newProject.unit.1")).containsText("A2");
        assertThat(element("newProject.unitName")).isFocused();
        added("newProject.partnerName", "Partner A");
        assertThat(element("newProject.partner.0")).containsText("Partner A");
        element("newProject.unit.0").locator("button").click();
        assertThat(element("newProject.unit.0")).containsText("A2");
        assertThat(element("newProject.unit.1")).hasCount(0);
        assertThat(element("newProject.partner.0")).containsText("Partner A");
    }

    @Test(description = "A registration waits for the admin, and its manager signs in to follow it", testName = "360d5384-8921-464e-bb39-8d050566892b", priority = 3)
    public void aRegistrationWaitsForTheAdminAndItsManagerSignsInToFollowIt() {
        final @NotNull String username = newUsername();
        onTheForm();
        filled(username);
        element("newProject.submit").click();
        assertThat(element("signIn.notice")).hasText(Words.of("ar", "register.sent"));
        Web.signIn(username, People.PASSWORD);
        assertThat(element("projects.title")).isVisible();
        assertThat(Web.current().locator("[id^='projects.card.']").first()).isDisabled();
        assertThat(Web.current().locator("[id^='projects.card.']").first()).containsText(Words.of("ar", "projects.pending"));
    }

    @Test(description = "A taken username is refused with the app's words, and what was typed stays", testName = "a5d4c5a5-a7a4-4b46-9267-8a94c6ddb941", priority = 4)
    public void aTakenUsernameIsRefusedWithTheAppsWordsAndWhatWasTypedStays() {
        final @NotNull String username = People.signedUp().username();
        onTheForm();
        filled(username);
        element("newProject.submit").click();
        assertThat(element("newProject.message")).hasText(Words.of("ar", "register.usernameTaken"));
        assertThat(element("newProject.name")).hasValue("Project " + username);
        assertThat(element("newProject.unit.1")).containsText("A2");
        assertThat(element("newProject.partner.0")).containsText("Partner A");
        assertThat(element("newProject.password")).hasValue("");
    }

    @Test(description = "Signed in, the project menu registers a project the person manages", testName = "a78f3037-9347-4ca3-974f-500e77a0fac4", priority = 5)
    public void signedInTheProjectMenuRegistersAProjectThePersonManages() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        element("web.project").click();
        element("projects.new").click();
        assertThat(element("newProject.title")).hasText(Words.of("ar", "projects.new"));
        assertThat(element("newProject.password")).hasCount(0);
        final @NotNull String name = "Second " + newUsername();
        element("newProject.name").fill(name);
        added("newProject.unitName", "B1");
        element("newProject.submit").click();
        assertThat(element("newProject.notice")).containsText(name);
        assertThat(element("web.projects")).containsText(name);
    }

    @Test(description = "A new project's name is required and it, its units and its partners hold the API's longest name", testName = "5bb4c74f-7d30-493d-b638-77b3a07320f3", priority = 6)
    public void aNewProjectsNameIsRequiredAndItItsUnitsAndItsPartnersHoldTheApisLongestName() {
        onTheForm();
        for (final @NotNull String field : List.of("newProject.name", "newProject.unitName", "newProject.partnerName")) {
            assertThat(element(field)).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        }
        assertTrue(Web.refuses("newProject.name"), "an empty name");
        element("newProject.name").fill("Garden villas");
        assertFalse(Web.refuses("newProject.name"), "a name");
    }

    @Test(description = "A new project's description holds the API's longest description", testName = "19a70c8f-e34b-4256-b074-a01f7c458d31", priority = 7)
    public void aNewProjectsDescriptionHoldsTheApisLongestDescription() {
        onTheForm();
        assertThat(element("newProject.description")).hasAttribute("maxlength", Limits.of("projectDescriptionMaxLength"));
    }

    @Test(description = "Two units of one name are refused with the API's words and what was typed stays", testName = "b26a44b6-2a12-4b1b-9105-0fa738d6f1f9", priority = 8)
    public void twoUnitsOfOneNameAreRefusedWithTheApisWordsAndWhatWasTypedStays() {
        onTheForm();
        final @NotNull String username = newUsername();
        filled(username);
        added("newProject.unitName", "A1");
        element("newProject.submit").click();
        assertThat(element("newProject.message")).hasText(Words.of("ar", "register.unitNameTaken"));
        assertThat(element("newProject.username")).hasValue(username);
    }

    @Test(description = "A new project's structure is copied only from the default or the person's own templates", testName = "1c1038b2-16e0-4af1-9b82-62f7ff47c4d4", priority = 9)
    public void aNewProjectsStructureIsCopiedOnlyFromTheDefaultOrThePersonsOwnTemplates() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String template = given(Api.as(People.token(kept.manager()))).body(Map.of("name", "Template " + kept.projectId().substring(0, 8)))
                .post("/templates").then().statusCode(201).extract().path("id");
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        element("web.project").click();
        element("projects.new").click();
        assertThat(element("newProject.structureSource.option.none")).hasCount(1);
        assertThat(element("newProject.structureSource.option." + template)).hasCount(1);
        assertThat(element("newProject.structureSource.option." + kept.projectId())).hasCount(0);
        assertThat(page.locator("[id^='newProject.structureSource.option.']")).hasCount(2);
    }

    @Test(description = "Rejecting a registered project asks for a reason", testName = "93dd62c2-addd-45c8-a170-51db12b87c46", priority = 10)
    public void rejectingARegisteredProjectAsksForAReason() {
        final @NotNull String username = newUsername();
        final @NotNull String pending = given(Api.anonymous()).body(Map.of("name", "Project " + username, "startDate", LocalDate.now().toString(), "units", List.of("A1"),
                "partners", List.of(), "description", "", "displayName", "Manager " + username, "username", username, "mobile", "0500000000", "password",
                People.PASSWORD)).post("/projects/register").then().statusCode(201).extract().path("id");
        Web.page();
        element("signIn.username").fill(System.getenv("REDIX_ADMIN_USERNAME"));
        element("signIn.password").fill(System.getenv("REDIX_ADMIN_NEW_PASSWORD"));
        element("signIn.submit").click();
        Web.openSettings();
        element("sharedSettings.registered").click();
        element("registered.reject." + pending).click();
        assertTrue(Web.refuses("registered.reason"), "no reason");
        element("registered.reason").fill("No land deed attached");
        assertFalse(Web.refuses("registered.reason"), "a reason");
    }

    @Test(description = "A rejection's reason holds the API's longest reason", testName = "a06e1cd1-09ff-433f-8a60-fbc7937c6a90", priority = 11)
    public void aRejectionsReasonHoldsTheApisLongestReason() {
        final @NotNull String username = newUsername();
        final @NotNull String pending = given(Api.anonymous()).body(Map.of("name", "Project " + username, "startDate", LocalDate.now().toString(), "units", List.of("A1"),
                "partners", List.of(), "description", "", "displayName", "Manager " + username, "username", username, "mobile", "0500000000", "password",
                People.PASSWORD)).post("/projects/register").then().statusCode(201).extract().path("id");
        Web.page();
        element("signIn.username").fill(System.getenv("REDIX_ADMIN_USERNAME"));
        element("signIn.password").fill(System.getenv("REDIX_ADMIN_NEW_PASSWORD"));
        element("signIn.submit").click();
        Web.openSettings();
        element("sharedSettings.registered").click();
        element("registered.reject." + pending).click();
        assertThat(element("registered.reason")).hasAttribute("maxlength", Limits.of("projectReasonMaxLength"));
    }
}
