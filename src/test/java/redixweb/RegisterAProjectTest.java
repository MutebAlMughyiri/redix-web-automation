// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import java.time.LocalDate;
import static io.restassured.RestAssured.given;
import java.util.Map;
import redix.support.Admin;
import redix.support.Api;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import java.util.UUID;
import static org.testng.Assert.assertEquals;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.stream.IntStream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** Register new project on the web (redix-api #164, UC-066): by someone signed in, from the project menu (redix-api #190 R15). */
public class RegisterAProjectTest {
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

    /** Opens Register new project from the project menu of page, once the form has given the project's name the focus. */
    private static void onTheForm(final @NotNull Page page) {
        element("web.project").click();
        element("projects.new").click();
        assertThat(element("newProject.name")).isFocused();
    }

    /** The form, for a new person in no project yet. */
    private static @NotNull Page onTheForm() {
        final @NotNull Page page = Web.page();
        Web.signIn(People.newcomer());
        onTheForm(page);
        return page;
    }

    /** Fills the whole form with a name of its own and two units; it is the name. */
    private static @NotNull String filled() {
        final @NotNull String name = "Project " + People.tag();
        element("newProject.name").fill(name);
        added("newProject.unitName", "A1");
        added("newProject.unitName", "A2");
        return name;
    }

    /** A project a new person registered, waiting for the admin: its id. */
    private static @NotNull String pending() {
        return given(Api.as(People.token(People.newcomer()))).body(Map.of("name", "Project " + People.tag(), "startDate", LocalDate.now().toString(), "units",
                List.of("A1"), "description", "")).post("/projects").then().statusCode(201).extract().path("id");
    }

    /** Registered projects from Settings, signed in as the admin. */
    private static @NotNull Page registered() {
        final @NotNull Page page = Web.page();
        Web.signIn(Admin.email());
        Web.openSettings();
        element("sharedSettings.registered").click();
        return page;
    }

    /** Registered projects, signed in as the admin, asking why the project whose id is pending is rejected. */
    private static void rejecting(final @NotNull String pending) {
        registered();
        element("registered.reject." + pending).click();
    }

    @Test(description = "Register new project opens its form in a tab of its own, and Cancel closes it", testName = "1f475da5-779f-475d-a87c-0e04ecb2c2e5", priority = 1, groups = "UC-066")
    public void registerNewProjectOpensItsFormInATabOfItsOwnAndCancelClosesIt() {
        onTheForm();
        assertThat(element("newProject.title")).hasText(Words.of("ar", "projects.new"));
        assertThat(element("web.tab.registerProject")).hasAttribute("aria-selected", "true");
        for (final @NotNull String id : List.of("newProject.username", "newProject.password", "newProject.structureSource")) {
            assertThat(element(id)).hasCount(0);
        }
        element("newProject.cancel").click();
        assertThat(element("web.tab.registerProject")).hasCount(0);
        assertThat(element("newProject.title")).hasCount(0);
    }

    @Test(description = "Units are added one at a time, by Enter or Add, and removed", testName = "ca44adb9-bce5-4fcf-8836-4aacf0eead9c", priority = 2, groups = "UC-066")
    public void unitsAreAddedOneAtATimeByEnterOrAddAndRemoved() {
        onTheForm();
        added("newProject.unitName", "A1");
        element("newProject.unitName").fill("A2");
        element("newProject.addUnit").click();
        assertThat(element("newProject.unit.1")).containsText("A2");
        assertThat(element("newProject.unitName")).isFocused();
        assertThat(element("newProject.partnerName")).hasCount(0);
        element("newProject.unit.0").locator("button").click();
        assertThat(element("newProject.unit.0")).containsText("A2");
        assertThat(element("newProject.unit.1")).hasCount(0);
    }

    @Test(description = "A registration waits for the admin, and its manager follows it in their list", testName = "360d5384-8921-464e-bb39-8d050566892b", priority = 3, groups = "UC-066")
    public void aRegistrationWaitsForTheAdminAndItsManagerFollowsItInTheirList() {
        onTheForm();
        final @NotNull String name = filled();
        element("newProject.submit").click();
        assertThat(element("newProject.notice")).containsText(name);
        element("web.tab.home").click();
        final @NotNull Locator card = Web.current().locator("[id^='projects.card.']").first();
        assertThat(card).isDisabled();
        assertThat(card).containsText(name);
        assertThat(card).containsText(Words.of("ar", "projects.pending"));
    }

    @Test(description = "Signed in, the project menu registers a project the person manages", testName = "a78f3037-9347-4ca3-974f-500e77a0fac4", priority = 4, groups = "UC-066")
    public void signedInTheProjectMenuRegistersAProjectThePersonManages() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.atHome(kept);
        onTheForm(page);
        assertThat(element("newProject.title")).hasText(Words.of("ar", "projects.new"));
        final @NotNull String name = "Second " + People.tag();
        element("newProject.name").fill(name);
        added("newProject.unitName", "B1");
        element("newProject.submit").click();
        assertThat(element("newProject.notice")).containsText(name);
        assertThat(element("web.projects")).containsText(name);
    }

    @Test(description = "A new project's name is required and it and its units hold the API's longest name", testName = "5bb4c74f-7d30-493d-b638-77b3a07320f3", priority = 5, groups = "UC-066")
    public void aNewProjectsNameIsRequiredAndItAndItsUnitsHoldTheApisLongestName() {
        onTheForm();
        for (final @NotNull String field : List.of("newProject.name", "newProject.unitName")) {
            assertThat(element(field)).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        }
        assertTrue(Web.refuses("newProject.name"), "an empty name");
        element("newProject.name").fill("Garden villas");
        assertFalse(Web.refuses("newProject.name"), "a name");
    }

    @Test(description = "A new project's description holds the API's longest description", testName = "19a70c8f-e34b-4256-b074-a01f7c458d31", priority = 6, groups = "UC-066")
    public void aNewProjectsDescriptionHoldsTheApisLongestDescription() {
        onTheForm();
        assertThat(element("newProject.description")).hasAttribute("maxlength", Limits.of("projectDescriptionMaxLength"));
    }

    @Test(description = "Two units of one name are refused with the API's words and what was typed stays", testName = "b26a44b6-2a12-4b1b-9105-0fa738d6f1f9", priority = 7, groups = "UC-066")
    public void twoUnitsOfOneNameAreRefusedWithTheApisWordsAndWhatWasTypedStays() {
        onTheForm();
        final @NotNull String name = filled();
        added("newProject.unitName", "A1");
        element("newProject.submit").click();
        assertThat(element("newProject.message")).hasText(Words.of("ar", "projects.unitNameTaken"));
        assertThat(element("newProject.name")).hasValue(name);
        assertThat(element("newProject.unit.1")).containsText("A2");
    }

    @Test(description = "Rejecting a registered project asks for a reason", testName = "93dd62c2-addd-45c8-a170-51db12b87c46", priority = 8, groups = "UC-066")
    public void rejectingARegisteredProjectAsksForAReason() {
        rejecting(pending());
        assertTrue(Web.refuses("registered.reason"), "no reason");
        element("registered.reason").fill("No land deed attached");
        assertFalse(Web.refuses("registered.reason"), "a reason");
    }

    @Test(description = "A rejection's reason holds the API's longest reason", testName = "a06e1cd1-09ff-433f-8a60-fbc7937c6a90", priority = 9, groups = "UC-066")
    public void aRejectionsReasonHoldsTheApisLongestReason() {
        rejecting(pending());
        assertThat(element("registered.reason")).hasAttribute("maxlength", Limits.of("projectReasonMaxLength"));
    }

    @Test(description = "Approve takes a registered project off Registered projects", testName = "5df59d13-37c8-4db6-807d-d7a6016c748d", priority = 10, groups = "UC-006")
    public void approveTakesARegisteredProjectOffRegisteredProjects() {
        final @NotNull String pending = pending();
        registered();
        element("registered.approve." + pending).click();
        assertThat(element("registered.card." + pending)).hasCount(0);
    }

    @Test(description = "Reject sends its reason and takes a registered project off Registered projects", testName = "0d69a5ba-a0e6-4183-81a1-a43a6858d611", priority = 11, groups = "UC-006")
    public void rejectSendsItsReasonAndTakesARegisteredProjectOffRegisteredProjects() {
        final @NotNull String pending = pending();
        rejecting(pending);
        element("registered.reason").fill("No land deed attached");
        element("registered.rejectSend").click();
        assertThat(element("registered.card." + pending)).hasCount(0);
    }

    @Test(description = "A rejection whose reason is blank keeps its sheet saying why, and the project still waits", testName = "b5ec8221-ee08-496f-a5e6-56530cb5fc90", priority = 12, groups = "UC-006")
    public void aRejectionWhoseReasonIsBlankKeepsItsSheetSayingWhyAndTheProjectStillWaits() {
        final @NotNull String pending = pending();
        final @NotNull Page page = registered();
        final @NotNull APIResponse answer = page.request().post(Web.URL + "/registered/" + pending + "/reject", RequestOptions.create().setForm(FormData.create().set("reason", " ")));
        assertEquals(answer.status(), 200);
        assertTrue(answer.text().contains("registered.rejectRefusal"), "the sheet says why");
        assertThat(element("registered.card." + pending)).isVisible();
    }

    @Test(description = "Registered projects, its decisions and Reject's sheet are refused to whoever may not approve projects, and an action or a project there is none of is not found",
            testName = "d9e02ae8-ef0e-4fec-b6ad-8c98c64a4298", priority = 13, groups = "UC-006")
    public void registeredProjectsItsDecisionsAndRejectsSheetAreRefusedToWhoeverMayNotApproveProjectsAndAnActionOrAProjectThereIsNoneOfIsNotFound() {
        final @NotNull String pending = pending();
        final @NotNull Page manager = Web.atHome(Ledger.withNoEntries());
        assertTrue(manager.request().get(Web.URL + "/tab/registered").text().contains(Words.needs("approveProjects")), "the tab says what it needs");
        assertEquals(manager.request().get(Web.URL + "/details/registered/" + pending + "/reject").status(), 404);
        assertEquals(manager.request().post(Web.URL + "/registered/" + pending + "/approve").status(), 403);
        final @NotNull Page admin = registered();
        assertEquals(admin.request().post(Web.URL + "/registered/" + pending + "/archive").status(), 404);
        assertEquals(admin.request().post(Web.URL + "/registered/" + UUID.randomUUID() + "/approve").status(), 404);
        assertEquals(admin.request().post(Web.URL + "/registered/not-an-id/approve").status(), 404);
        assertEquals(admin.request().get(Web.URL + "/details/registered/" + UUID.randomUUID() + "/reject").status(), 404);
        assertThat(element("registered.card." + pending)).isVisible();
    }

    @Test(description = "Scrolling to the end of Registered projects adds the projects after the last one shown",
            testName = "4c5a3103-9d38-4a6e-8279-72a565c59862", priority = 14, groups = "UC-006")
    public void scrollingToTheEndOfRegisteredProjectsAddsTheProjectsAfterTheLastOneShown() {
        final @NotNull List<String> pending = IntStream.rangeClosed(0, People.NUMBER_OF_ROWS).mapToObj(number -> pending()).toList();
        try {
            final @NotNull List<String> waiting = given(Api.asAdmin()).queryParam("take", 2 * People.NUMBER_OF_ROWS).get("/projects/registered").then().statusCode(200).extract().path("id");
            final @NotNull List<String> own = waiting.stream().filter(pending::contains).map(project -> "registered.card." + project).toList();
            final @NotNull Page page = registered();
            assertThat(element("registered.title")).isVisible();
            Web.inAShortWindow();
            final @NotNull Locator rows = page.locator("li[id^='registered.card.']");
            assertThat(rows).hasCount(People.NUMBER_OF_ROWS);
            Web.scrollToTheNextPageOf("registered");
            // The admin's list is every case's, and cases running beside this one register and reject theirs: its own projects are the ones it compares.
            final @NotNull List<?> shown = (List<?>) rows.evaluateAll("rows => rows.map(row => row.id)");
            assertEquals(shown.stream().map(String::valueOf).filter(own::contains).toList(), own);
        } finally {
            // The admin's list is every case's: what this one registered leaves it, so another's project stays on its first page.
            pending.forEach(project -> given(Api.asAdmin()).body(Map.of("reason", "Not needed")).post("/projects/" + project + "/reject").then().statusCode(200));
        }
    }
}
