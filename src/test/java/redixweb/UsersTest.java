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
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.assertions.LocatorAssertions;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.UUID;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Users, a person in the details panel and New user (redix-api #173, UC-007, UC-008), on a new manager's project made through the API. */
public class UsersTest {
    /** The row of the person whose email is email. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String email) {
        return page.locator("[id^='users.row.']").filter(new Locator.FilterOptions().setHasText(email));
    }

    /** Adds someone who has an account to the project from New user, by their email, once their panel opened. */
    private static void added(final @NotNull People.Person someone) {
        element("users.new").click();
        element("newUser.email").fill(someone.email());
        element("newUser.submit").click();
        assertThat(element("user.title")).hasText(someone.displayName());
    }

    @Test(description = "New user with the email of someone who has an account puts them in the project, and Edit gives them a role name", testName = "2e884186-95a1-4dd0-8ad3-8236211ddbeb", priority = 1, groups = "UC-008")
    public void newUserWithTheEmailOfSomeoneWhoHasAnAccountPutsThemInTheProjectAndEditGivesThemARoleName() {
        final @NotNull People.Person someone = People.newcomer();
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        element("web.item.users").click();
        assertThat(row(page, someone.email())).isVisible();
        row(page, someone.email()).click();
        panelAction("user", "users.edit").click();
        element("users.editRoleName").fill("Site engineer");
        element("user.save").click();
        assertThat(element("user.roleName")).hasText("Site engineer");
    }

    @Test(description = "A person disabled, asked first, is said disabled, and Enable brings them back", testName = "ef741da9-2a53-4df5-ba9e-583cc9e825e4", priority = 2, groups = "UC-008")
    public void aPersonDisabledAskedFirstIsSaidDisabledAndEnableBringsThemBack() {
        final @NotNull People.Person someone = People.newcomer();
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        element("web.item.users").click();
        row(page, someone.email()).click();
        panelAction("user", "users.disable").click();
        element("user.disableConfirm").click();
        assertThat(row(page, someone.email())).containsText(Words.of("ar", "users.disabled"));
        panelAction("user", "users.enable").click();
        assertThat(panelAction("user", "users.disable")).isVisible();
    }

    @Test(description = "New user adds the person with the permissions ticked, the seven every member holds among them, and the details panel shows them",
            testName = "e72faae1-c43e-442d-a30f-9c5207a4d186", priority = 3, groups = "UC-008")
    public void newUserAddsThePersonWithThePermissionsTickedAndTheDetailsPanelShowsThem() {
        final @NotNull String tag = People.tag();
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        for (final @NotNull String id : List.of("newUser.username", "newUser.password", "users.addExisting")) {
            assertThat(element(id)).hasCount(0);
        }
        element("newUser.name").fill("Person " + tag);
        element("newUser.roleName").fill("Accountant");
        element("newUser.mobile").fill("05" + tag);
        element("newUser.email").fill("person" + tag + "@redix.test");
        assertThat(element("newUser.readProject.input")).isChecked();
        assertThat(element("newUser.seeSummary.input")).isChecked();
        element("newUser.recordEntries.input").check();
        element("newUser.submit").click();
        assertThat(element("user.title")).hasText("Person " + tag);
        assertThat(element("user.roleName")).hasText("Accountant");
        assertThat(element("user.permissionsLine")).containsText("9");
        assertThat(element("newUser.name")).isEmpty();
        element("web.item.users").click();
        assertThat(row(page, "person" + tag)).isVisible();
    }

    @Test(description = "New user ticks each table, seen until unticked", testName = "e0e92c8e-3033-4032-b74c-9a3d21bfb17b", priority = 4, groups = "UC-008")
    public void newUserTicksEachTableSeenUntilUnticked() {
        final @NotNull Page page = Web.on(Ledger.withCapital("Partner A"), "users");
        element("users.new").click();
        final @NotNull Locator partner = page.locator("label[id^='tables.table.']").filter(new Locator.FilterOptions().setHasText("Partner A")).locator("input");
        assertThat(partner).isChecked();
        partner.uncheck();
        assertThat(partner).not().isChecked();
    }

    @Test(description = "Each tick on a person's Permissions is kept at once, and their panel counts it", testName = "5b0c3f0e-8f8e-4c4c-9a55-2f4b8f1d6a21", priority = 5, groups = "UC-008")
    public void eachTickOnAPersonsPermissionsIsKeptAtOnceAndTheirPanelCountsIt() {
        final @NotNull People.Person someone = People.newcomer();
        Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.name")).hasText(someone.displayName());
        assertThat(element("userPermissions.readProject.input")).isChecked();
        element("userPermissions.recordEntries.input").check();
        assertThat(element("user.permissionsLine")).containsText("9");
        element("userPermissions.recordEntries.input").uncheck();
        assertThat(element("user.permissionsLine")).containsText("8");
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.recordEntries.input")).not().isChecked();
    }

    @Test(description = "The project's only manager of users cannot disable themselves, and the app's words say why", testName = "1664867e-b5b5-45f1-8bd5-b8996e41ff35",
            priority = 6, groups = "UC-008")
    public void theProjectsOnlyManagerOfUsersCannotDisableThemselvesAndTheAppsWordsSayWhy() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "users");
        row(page, kept.manager().email()).click();
        assertThat(element("user.title")).hasText(kept.manager().displayName());
        panelAction("user", "users.disable").click();
        element("user.disableConfirm").click();
        assertThat(element("user.refusal")).hasText(Words.of("ar", "users.lastManager"));
        assertThat(row(page, kept.manager().email())).not().containsText(Words.of("ar", "users.disabled"));
    }

    @Test(description = "A person's name is optional and holds the API's longest name", testName = "133348b5-514f-4574-8116-c3bbc779e672", priority = 7, groups = "UC-007")
    public void aPersonsNameIsOptionalAndHoldsTheApisLongestName() {
        Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.name")).hasAttribute("maxlength", Limits.of("personNameMaxLength"));
        assertFalse(Web.refuses("newUser.name"), "an empty name");
    }

    @Test(description = "A person's mobile takes digits after one plus at most up to the API's length", testName = "b7a35a1c-1cef-4383-9cec-82c17d24d965", priority = 8, groups = "UC-007")
    public void aPersonsMobileTakesDigitsAfterOnePlusAtMostUpToTheApisLength() {
        Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.mobile")).hasAttribute("maxlength", Limits.of("mobileMaxLength"));
        element("newUser.mobile").fill("05-123");
        assertTrue(Web.refuses("newUser.mobile"), "a dash");
        element("newUser.mobile").fill("+966500000000");
        assertFalse(Web.refuses("newUser.mobile"), "a plus and digits");
    }

    @Test(description = "A person's email is an address the API's length at most", testName = "854c601f-e5f6-417a-9371-a4c32d18e2fc", priority = 9, groups = "UC-007")
    public void aPersonsEmailIsAnAddressTheApisLengthAtMost() {
        Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.email")).hasAttribute("maxlength", Limits.of("emailMaxLength"));
        assertTrue(Web.refuses("newUser.email"), "no email");
        element("newUser.email").fill("not an address");
        assertTrue(Web.refuses("newUser.email"), "no address");
        element("newUser.email").fill("engineer@redix.test");
        assertFalse(Web.refuses("newUser.email"), "an address");
    }

    @Test(description = "An email another account holds is refused with its words", testName = "85ae4c36-81bc-49d8-a519-c7f874825721", priority = 10, groups = "UC-007")
    public void anEmailAnotherAccountHoldsIsRefusedWithItsWords() {
        final @NotNull People.Person taken = People.newcomer();
        final @NotNull People.Person someone = People.newcomer();
        Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        panelAction("user", "users.edit").click();
        element("users.editEmail").fill(taken.email());
        element("user.save").click();
        assertThat(element("user.refusal")).hasText(Words.of("ar", "users.emailTaken"));
        assertThat(element("users.editEmail")).hasValue(taken.email());
    }

    @Test(description = "A role name holds the API's longest role name", testName = "12a625ce-c10a-4840-99f6-5e548834fe4a", priority = 11, groups = "UC-007")
    public void aRoleNameHoldsTheApisLongestRoleName() {
        Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        assertThat(element("newUser.name")).isVisible();
        assertThat(element("newUser.roleName")).hasAttribute("maxlength", Limits.of("roleNameMaxLength"));
        assertFalse(Web.refuses("newUser.roleName"), "no role name");
    }

    @Test(description = "A person's tables are ticked among the project's own", testName = "44039b64-0d30-4ac6-bae3-3bf48040b4ff", priority = 12, groups = "UC-007")
    public void aPersonsTablesAreTickedAmongTheProjectsOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> tables = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/tables").then().statusCode(200)
                .extract().jsonPath().getList("collectMany { it.items }.collectMany { it.tables }.id");
        final @NotNull Page page = Web.on(kept, "users");
        element("users.new").click();
        final @NotNull Locator ticks = page.locator("#newUser\\.tables input[name='seen']");
        assertThat(ticks.first()).isAttached();
        for (final @NotNull String offered : ticks.all().stream().map(tick -> tick.getAttribute("value")).toList()) {
            assertTrue(tables.contains(offered), offered + " is a table of the project");
        }
    }

    @Test(description = "Someone added with no name goes by their email", testName = "b99b4d06-1643-48b0-8cc2-f82f81eaa685", priority = 13, groups = "UC-008")
    public void someoneAddedWithNoNameGoesByTheirEmail() {
        final @NotNull String email = "unnamed" + People.tag() + "@redix.test";
        Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        element("newUser.email").fill(email);
        element("newUser.submit").click();
        assertThat(element("user.title")).hasText(email);
    }

    @Test(description = "Whoever may add people but neither grant permissions, tick tables nor name roles finds the seven free and the rest gray, each saying what it needs", testName = "f6f9ce14-b14c-4142-baed-d95944e72326", priority = 14, groups = "UC-008")
    public void whoeverMayAddPeopleButNotGrantFindsTheSevenFreeAndTheRestGrayEachSayingWhatItNeeds() {
        final @NotNull Ledger.Kept kept = Ledger.withCapital("Partner A");
        final @NotNull Page page = Web.on(kept, People.bare(kept, "seeUsers", "addUsers"), "users");
        element("users.new").click();
        assertThat(element("newUser.roleName")).isDisabled();
        assertThat(element("newUser.roleName")).hasAttribute("title", Words.needs("nameRoles"));
        assertThat(element("newUser.seeSummary.input")).isChecked();
        assertThat(element("newUser.seeSummary.input")).isEnabled();
        assertThat(element("newUser.recordEntries.input")).isDisabled();
        assertThat(element("newUser.recordEntries.input")).hasAttribute("title", Words.needs("grantPermissions"));
        final @NotNull Locator partner = page.locator("label[id^='tables.table.']").filter(new Locator.FilterOptions().setHasText("Partner A")).locator("input");
        assertThat(partner).isDisabled();
        assertThat(partner).hasAttribute("title", Words.needs("tickTables"));
    }

    @Test(description = "New user holds the project's permissions under sixteen group headings", testName = "fc00ebb4-70ce-4128-936a-b4570f904171", priority = 15, groups = "UC-008")
    public void newUserHoldsTheProjectsPermissionsUnderSixteenGroupHeadings() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "users");
        element("users.new").click();
        assertThat(page.locator("[id^='newUser.group.']")).hasCount(16);
        assertThat(element("newUser.group.projectFiles")).isVisible();
    }

    @Test(description = "A table ticked on a person's Permissions is kept at once; once they may tick tables, they see every table and its ticks are gray",
            testName = "446e33f7-e37d-4ebe-9a18-1ad35dee9cd3", priority = 16, groups = "UC-008")
    public void aTableTickedOnAPersonsPermissionsIsKeptAtOnceOnceTheyMayTickTablesTheySeeEveryTableAndItsTicksAreGray() {
        final @NotNull People.Person someone = People.newcomer();
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        panelAction("user", "users.permissions").click();
        final @NotNull Locator excavation = page.locator("label[id^='tables.table.']").filter(new Locator.FilterOptions().setHasText("Excavation")).locator("input");
        final boolean seen = excavation.isChecked();
        excavation.click();
        assertThat(excavation).isChecked(new LocatorAssertions.IsCheckedOptions().setChecked(!seen));
        panelAction("user", "users.permissions").click();
        assertThat(excavation).isChecked(new LocatorAssertions.IsCheckedOptions().setChecked(!seen));
        element("userPermissions.tickTables.input").check();
        assertThat(element("tables.heading.hint")).containsText(Words.of("ar", "permissions.managerSeesEveryTable"));
        assertThat(excavation).isDisabled();
    }

    @Test(description = "Keeping a tick on Permissions is refused by its address for no person, a table that is no table, without its permission, or signed out; taking Read project takes the person out",
            testName = "7e57c18e-5980-4893-9d7c-ea359f212d9b", priority = 17, groups = "UC-008")
    public void keepingATickOnPermissionsIsRefusedByItsAddressForNoPersonATableThatIsNoTableWithoutItsPermissionOrSignedOutTakingReadProjectTakesThePersonOut() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person someone = People.in(kept);
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String person = given(Api.as(People.token(kept.manager()))).get(path + "/users").then().statusCode(200).extract()
                .path("find { it.displayName == '" + someone.displayName() + "' }.id");
        final @NotNull Page managers = Web.on(kept, "users");
        assertEquals(managers.request().post(Web.URL + "/user/not-a-person/tables").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/user/" + person + "/tables?table=not-a-table").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/user/" + person + "/permission/ReadProject").status(), 200);
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        assertEquals(member.request().post(Web.URL + "/user/" + person + "/tables?table=" + UUID.randomUUID()).status(), 403);
        assertTrue(Web.page().request().post(Web.URL + "/user/" + person + "/tables").text().contains("signIn.login"), "signed out");
        assertThat(row(Web.on(kept, "users"), someone.email())).hasCount(0);
    }

    @Test(description = "A person's panel and actions are refused by their addresses for someone not in the project, an unknown action, and Edit or Disable without their permission",
            testName = "7ba78175-c5fa-4691-9530-f043d3e18a27", priority = 18, groups = "UC-007")
    public void aPersonsPanelAndActionsAreRefusedForSomeoneNotInTheProjectAnUnknownActionEditOrDisableWithoutTheirPermission() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person someone = People.in(kept);
        final @NotNull String person = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/users").then().statusCode(200).extract()
                .path("find { it.displayName == '" + someone.displayName() + "' }.id");
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull Page managers = Web.on(kept, "users");
        assertEquals(managers.request().get(Web.URL + "/details/user/" + elsewhere).status(), 404);
        assertEquals(managers.request().post(Web.URL + "/user/" + elsewhere + "/disable").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/user/" + person + "/archive").status(), 404);
        final @NotNull Page reader = Web.on(kept, People.in(kept, "seeUsers"), "users");
        assertEquals(reader.request().get(Web.URL + "/details/user/" + person + "?asking=edit").status(), 404);
        assertEquals(reader.request().post(Web.URL + "/user/" + person + "/disable").status(), 403);
    }

    @Test(description = "Edit renames a persons role for whoever may edit users without Name roles, and Name roles alone cannot",
            testName = "9585a0dd-b3d0-40d7-9497-a5a3476205a3", priority = 21, groups = "UC-007")
    public void editRenamesAPersonsRoleForWhoeverMayEditUsersWithoutNameRolesAndNameRolesAloneCannot() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person someone = People.in(kept);
        final @NotNull String person = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/users").then().statusCode(200).extract()
                .path("find { it.displayName == '" + someone.displayName() + "' }.id");
        final @NotNull Page namer = Web.on(kept, People.in(kept, "seeUsers", "nameRoles"), "users");
        assertEquals(namer.request().post(Web.URL + "/user/" + person + "/edit", RequestOptions.create().setForm(FormData.create().set("name", someone.displayName())
                .set("mobile", someone.mobile()).set("email", someone.email()).set("roleName", "Site lead"))).status(), 403);
        assertThat(row(Web.on(kept, "users"), someone.email())).not().containsText("Site lead");
        final @NotNull Page editor = Web.on(kept, People.in(kept, "seeUsers", "editUsers"), "users");
        row(editor, someone.email()).click();
        panelAction("user", "users.edit").click();
        assertThat(element("users.editRoleName")).isEditable();
        element("users.editRoleName").fill("Site lead");
        element("user.save").click();
        assertThat(element("user.roleName")).hasText("Site lead");
    }

    @Test(description = "New user with the email of someone already in the project is refused with its words", testName = "f684877d-1c6c-4297-9df0-cb51f8831e0b", priority = 19, groups = "UC-007")
    public void newUserWithTheEmailOfSomeoneAlreadyInTheProjectIsRefusedWithItsWords() {
        final @NotNull People.Person someone = People.newcomer();
        Web.on(Ledger.withNoEntries(), "users");
        added(someone);
        element("web.item.users").click();
        element("users.new").click();
        element("newUser.email").fill(someone.email());
        element("newUser.submit").click();
        assertThat(element("newUser.message")).hasText(Words.of("ar", "users.alreadyInProject"));
    }

    @Test(description = "Read projects tick on a persons Permissions takes them out for whoever removes users, gray for whoever only grants permissions",
            testName = "ae203f4e-9ac7-4fce-8be9-a229e60d4e40", priority = 20, groups = "UC-008")
    public void readProjectsTickOnAPersonsPermissionsTakesThemOutForWhoeverRemovesUsersGrayForWhoeverOnlyGrantsPermissions() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person member = People.in(kept, "recordEntries");
        row(Web.on(kept, People.in(kept, "seeUsers", "grantPermissions"), "users"), member.email()).click();
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.readProject.input")).isDisabled();
        assertThat(element("userPermissions.readProject.input")).hasAttribute("title", Words.needs("removeUsers"));
        assertThat(element("userPermissions.recordEntries.input")).isEnabled();
        final @NotNull Page remover = Web.on(kept, People.in(kept, "seeUsers", "removeUsers"), "users");
        row(remover, member.email()).click();
        panelAction("user", "users.permissions").click();
        assertThat(element("userPermissions.recordEntries.input")).isDisabled();
        remover.waitForResponse(answer -> answer.url().endsWith("/permission/ReadProject"), () -> element("userPermissions.readProject.input").uncheck());
        assertThat(row(Web.on(kept, "users"), member.email())).hasCount(0);
    }
}
