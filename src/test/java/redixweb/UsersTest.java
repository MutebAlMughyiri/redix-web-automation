// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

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

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Users, a person in the details panel and New user (redix-api #173, UC-007, UC-008), on a new manager's project made through the API. */
public class UsersTest {
    /** Users of kept's project, signed in as its manager. */
    private static @NotNull Page onUsers(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        element("web.item.users").click();
        assertThat(element("users.title")).isVisible();
        return page;
    }

    /** The row of the person whose username is username. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String username) {
        return page.locator("[id^='users.row.']").filter(new Locator.FilterOptions().setHasText(username));
    }

    @Test(description = "Add an existing user puts them in the project, and Edit gives them a role name", testName = "2e884186-95a1-4dd0-8ad3-8236211ddbeb", priority = 1)
    public void addAnExistingUserPutsThemInTheProjectAndEditGivesThemARoleName() {
        final @NotNull People.Person someone = People.newcomer();
        final @NotNull Page page = onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.addExisting").click();
        element("users.existingUsername").fill(someone.username());
        element("user.add").click();
        assertThat(element("user.title")).hasText(someone.displayName());
        assertThat(row(page, someone.username())).isVisible();
        panelAction("user", "users.edit").click();
        element("users.editRoleName").fill("Site engineer");
        element("user.save").click();
        assertThat(element("user.roleName")).hasText("Site engineer");
    }

    @Test(description = "A person disabled, asked first, is said disabled, and Enable brings them back", testName = "ef741da9-2a53-4df5-ba9e-583cc9e825e4", priority = 2)
    public void aPersonDisabledAskedFirstIsSaidDisabledAndEnableBringsThemBack() {
        final @NotNull People.Person someone = People.newcomer();
        final @NotNull Page page = onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.addExisting").click();
        element("users.existingUsername").fill(someone.username());
        element("user.add").click();
        panelAction("user", "users.disable").click();
        element("user.disableConfirm").click();
        assertThat(row(page, someone.username())).containsText(Words.of("ar", "users.disabled"));
        panelAction("user", "users.enable").click();
        assertThat(panelAction("user", "users.disable")).isVisible();
    }

    @Test(description = "New user adds the person with the permissions ticked, and the details panel shows them", testName = "e72faae1-c43e-442d-a30f-9c5207a4d186", priority = 3)
    public void newUserAddsThePersonWithThePermissionsTickedAndTheDetailsPanelShowsThem() {
        final @NotNull String tag = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
        final @NotNull Page page = onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        element("newUser.name").fill("Person " + tag);
        element("newUser.username").fill("person" + tag);
        element("newUser.roleName").fill("Accountant");
        element("newUser.mobile").fill("05" + tag);
        element("newUser.email").fill("person" + tag + "@redix.test");
        element("newUser.password").fill(People.TEMPORARY);
        assertThat(element("newUser.readProject.input")).isChecked();
        element("newUser.recordEntries.input").check();
        element("newUser.submit").click();
        assertThat(element("user.title")).hasText("Person " + tag);
        assertThat(element("user.roleName")).hasText("Accountant");
        assertThat(element("user.permissionsLine")).containsText("2");
        assertThat(element("newUser.name")).isEmpty();
        element("web.item.users").click();
        assertThat(row(page, "person" + tag)).isVisible();
    }

    @Test(description = "New user ticks each partner among the tables, seen until unticked, and has no capital tick", testName = "e0e92c8e-3033-4032-b74c-9a3d21bfb17b",
            priority = 4)
    public void newUserTicksEachPartnerAmongTheTablesSeenUntilUntickedAndHasNoCapitalTick() {
        final @NotNull Page page = onUsers(Ledger.withPartner("Partner A"));
        element("users.new").click();
        final @NotNull Locator partner = page.locator("label[id^='tables.table.']").filter(new Locator.FilterOptions().setHasText("Partner A")).locator("input");
        assertThat(partner).isChecked();
        partner.uncheck();
        assertThat(partner).not().isChecked();
        assertThat(element("newUser.seeAllCapital")).hasCount(0);
        assertThat(element("newUser.seeChosenCapital")).hasCount(0);
    }

    @Test(description = "Each tick on a person's Permissions is kept at once, and their panel counts it", testName = "5b0c3f0e-8f8e-4c4c-9a55-2f4b8f1d6a21", priority = 5)
    public void eachTickOnAPersonsPermissionsIsKeptAtOnceAndTheirPanelCountsIt() {
        final @NotNull People.Person someone = People.newcomer();
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.addExisting").click();
        element("users.existingUsername").fill(someone.username());
        element("user.add").click();
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.name")).hasText(someone.displayName());
        assertThat(element("userPermissions.readProject.input")).isChecked();
        element("userPermissions.recordEntries.input").check();
        assertThat(element("user.permissionsLine")).containsText("2");
        element("userPermissions.recordEntries.input").uncheck();
        assertThat(element("user.permissionsLine")).containsText("1");
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.recordEntries.input")).not().isChecked();
    }

    @Test(description = "The project's only manager of users cannot disable themselves, and the app's words say why", testName = "1664867e-b5b5-45f1-8bd5-b8996e41ff35",
            priority = 6)
    public void theProjectsOnlyManagerOfUsersCannotDisableThemselvesAndTheAppsWordsSayWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull Page page = onUsers(kept);
        row(page, kept.manager().username()).click();
        assertThat(element("user.title")).hasText(kept.manager().displayName());
        panelAction("user", "users.disable").click();
        element("user.disableConfirm").click();
        assertThat(element("user.refusal")).hasText(Words.of("ar", "users.lastManager"));
        assertThat(row(page, kept.manager().username())).not().containsText(Words.of("ar", "users.disabled"));
    }

    @Test(description = "A person's name is required and holds the API's longest name", testName = "133348b5-514f-4574-8116-c3bbc779e672", priority = 7)
    public void aPersonsNameIsRequiredAndHoldsTheApisLongestName() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.name")).hasAttribute("maxlength", Limits.of("personNameMaxLength"));
        assertTrue(Web.refuses("newUser.name"), "an empty name");
        element("newUser.name").fill("Site engineer");
        assertFalse(Web.refuses("newUser.name"), "a name");
    }

    @Test(description = "A person's mobile takes digits after one plus at most up to the API's length", testName = "b7a35a1c-1cef-4383-9cec-82c17d24d965", priority = 8)
    public void aPersonsMobileTakesDigitsAfterOnePlusAtMostUpToTheApisLength() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.mobile")).hasAttribute("maxlength", Limits.of("mobileMaxLength"));
        element("newUser.mobile").fill("05-123");
        assertTrue(Web.refuses("newUser.mobile"), "a dash");
        element("newUser.mobile").fill("+966500000000");
        assertFalse(Web.refuses("newUser.mobile"), "a plus and digits");
    }

    @Test(description = "A person's email is an address the API's length at most", testName = "854c601f-e5f6-417a-9371-a4c32d18e2fc", priority = 9)
    public void aPersonsEmailIsAnAddressTheApisLengthAtMost() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.email")).hasAttribute("maxlength", Limits.of("emailMaxLength"));
        assertTrue(Web.refuses("newUser.email"), "no email");
        element("newUser.email").fill("not an address");
        assertTrue(Web.refuses("newUser.email"), "no address");
        element("newUser.email").fill("engineer@redix.test");
        assertFalse(Web.refuses("newUser.email"), "an address");
    }

    @Test(description = "An email another account holds is refused with its words", testName = "85ae4c36-81bc-49d8-a519-c7f874825721", priority = 10)
    public void anEmailAnotherAccountHoldsIsRefusedWithItsWords() {
        final @NotNull People.Person someone = People.newcomer();
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        element("newUser.name").fill("Site engineer");
        element("newUser.username").fill("engineer" + System.nanoTime() % 100_000_000);
        element("newUser.email").fill(People.emailOf(someone));
        element("newUser.password").fill(People.PASSWORD);
        element("newUser.submit").click();
        assertThat(element("newUser.message")).hasText(Words.of("ar", "users.emailTaken"));
    }

    @Test(description = "A username is required and holds the API's longest username", testName = "d5fe9e5f-57c9-4fc6-9c84-d088a88a446b", priority = 11)
    public void aUsernameIsRequiredAndHoldsTheApisLongestUsername() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.username")).hasAttribute("maxlength", Limits.of("usernameMaxLength"));
        assertTrue(Web.refuses("newUser.username"), "an empty username");
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.addExisting").click();
        assertThat(element("users.existingUsername")).hasAttribute("maxlength", Limits.of("usernameMaxLength"));
        assertTrue(Web.refuses("users.existingUsername"), "an empty username");
    }

    @Test(description = "A role name holds the API's longest role name", testName = "12a625ce-c10a-4840-99f6-5e548834fe4a", priority = 12)
    public void aRoleNameHoldsTheApisLongestRoleName() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.roleName")).hasAttribute("maxlength", Limits.of("roleNameMaxLength"));
        assertFalse(Web.refuses("newUser.roleName"), "no role name");
    }

    @Test(description = "A person's tables are ticked among the project's own", testName = "44039b64-0d30-4ac6-bae3-3bf48040b4ff", priority = 13)
    public void aPersonsTablesAreTickedAmongTheProjectsOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull List<String> tables = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/tables").then().statusCode(200)
                .extract().jsonPath().getList("collectMany { it.items }.collectMany { it.tables }.id");
        final @NotNull Page page = onUsers(kept);
        element("users.new").click();
        final @NotNull Locator ticks = page.locator("#newUser\\.tables input[name='seen']");
        assertThat(ticks.first()).isAttached();
        for (final @NotNull String offered : ticks.all().stream().map(tick -> tick.getAttribute("value")).toList()) {
            assertTrue(tables.contains(offered), offered + " is a table of the project");
        }
    }

    @Test(description = "Adding someone by a username no account holds is refused with its words", testName = "f8ea023f-0fab-4f6f-9e03-072854b3f7c1", priority = 14)
    public void addingSomeoneByAUsernameNoAccountHoldsIsRefusedWithItsWords() {
        onUsers(Ledger.withEntries(List.of(), List.of()));
        element("users.addExisting").click();
        element("users.existingUsername").fill("nobody" + System.nanoTime() % 100_000_000);
        element("user.add").click();
        assertThat(element("user.refusal")).hasText(Words.of("ar", "users.unknownUser"));
    }
}
