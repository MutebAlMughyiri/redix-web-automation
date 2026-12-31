// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People.Person;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

public class WorkInTheShellTest {
    /** A page signed in as a new person, the shell as a first visit leaves it. */
    private static @NotNull Page signedIn() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        return page;
    }

    /** The side menu's width on screen, in whole pixels; 0 or 1 once it is folded. */
    private static int sideMenuWidth() {
        return ((Number) element("web.sideMenu").evaluate("side => Math.round(side.getBoundingClientRect().width)")).intValue();
    }

    /** Drags the side menu's line by pixels toward the content, to the left in Arabic: a positive number widens the menu, a negative narrows it. */
    private static void dragTheLine(final @NotNull Page page, final int pixels) {
        final @NotNull BoundingBox line = element("web.sideLine").boundingBox();
        final double x = line.x + line.width / 2, y = line.y + 200;
        page.mouse().move(x, y);
        page.mouse().down();
        page.mouse().move(x - pixels, y, new Mouse.MoveOptions().setSteps(8));
        page.mouse().up();
    }

    @Test(description = "Settings opens as a list beside My account, with no tab, and before a project is chosen no side-menu item stands gray",
            testName = "03cdbc0f-a1f7-4872-b54b-0d962f91913f", priority = 1, groups = "#161")
    public void settingsOpensInATabFromMyAccountAndNoSideMenuItemStandsGray() {
        final @NotNull Page page = signedIn();
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        Web.openSettings();
        assertThat(element("legal.terms")).isVisible();
        assertThat(element("web.tab.settings")).hasCount(0);
        assertThat(element("web.item.settings")).hasCount(0);
        assertThat(page.locator("#web\\.tree [aria-disabled='true']")).hasCount(0);
        assertThat(element("web.item.documents")).hasAttribute("hx-get", "/tab/documents");
    }

    @Test(description = "Closing the last tab asks to pick from the side menu", testName = "90259f56-671c-4054-88f6-cfddafcefd62", priority = 2, groups = "#161")
    public void closingTheLastTabAsksToPickFromTheSideMenu() {
        signedIn();
        Web.openAccount("web.myHistory");
        assertThat(element("myHistory.title")).isVisible();
        element("web.tab.myHistory.close").click();
        assertThat(element("web.tab.myHistory")).hasCount(0);
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        element("web.tab.home.close").click();
        assertThat(element("web.tab.home")).hasCount(0);
        assertThat(element("web.pickFromMenu")).hasText(Words.of("ar", "web.pickFromMenu"));
        assertThat(element("web.item.home")).hasAttribute("aria-current", "false");
    }

    @Test(description = "The side menu folds with its arrow and comes back with the other", testName = "3d98276a-60dc-46b4-a5da-e3d7b16cc65f", priority = 3, groups = "#161")
    public void theSideMenuFoldsWithItsArrowAndComesBackWithTheOther() {
        signedIn();
        assertThat(element("web.fold")).hasText("»");
        element("web.fold").click();
        assertThat(element("web.unfold")).isVisible();
        Web.sideMenuSettled(true);
        assertTrue(sideMenuWidth() <= 1, "folded, the side menu takes no room");
        element("web.unfold").click();
        assertThat(element("web.unfold")).isHidden();
        Web.sideMenuSettled(false);
        assertEquals(sideMenuWidth(), 248, "unfolded, the side menu is back at its width");
    }

    @Test(description = "Alt+1 folds and unfolds the side menu", testName = "d2af2916-06cd-49bc-afb5-9a53a97c2d54", priority = 4, groups = "#161")
    public void alt1FoldsAndUnfoldsTheSideMenu() {
        final @NotNull Page page = signedIn();
        page.keyboard().press("Alt+1");
        assertThat(element("web.unfold")).isVisible();
        assertThat(element("web.view.sideMenu")).not().isChecked();
        Web.sideMenuSettled(true);
        page.keyboard().press("Alt+1");
        assertThat(element("web.unfold")).isHidden();
        assertThat(element("web.view.sideMenu")).isChecked();
        Web.sideMenuSettled(false);
    }

    @Test(description = "The View menu hides the top bar and the status bar, My account with it", testName = "31603eea-62cd-4ae3-90a5-5369f9dd6a6a", priority = 5, groups = "#161")
    public void theViewMenuHidesTheTopBarAndTheStatusBarMyAccountWithIt() {
        signedIn();
        element("web.view").click();
        assertThat(element("web.viewMenu")).isVisible();
        assertThat(element("web.view")).hasAttribute("aria-label", Words.of("ar", "web.view"));
        assertThat(element("web.view.arrow")).isVisible();
        element("web.view.topBar").click();
        element("web.view.statusBar").click();
        assertThat(element("web.topBar")).isHidden();
        assertThat(element("web.statusBar")).isHidden();
        assertThat(element("web.account")).isHidden();
        element("web.view.topBar").click();
        assertThat(element("web.topBar")).isVisible();
    }

    @Test(description = "The side menu's line drags wider and narrower within its limits", testName = "55563c48-3b35-451e-be1d-0d973c3eb982", priority = 6, groups = "#161")
    public void theSideMenusLineDragsWiderAndNarrowerWithinItsLimits() {
        final @NotNull Page page = signedIn();
        final int before = sideMenuWidth();
        dragTheLine(page, 100);
        assertTrue(Math.abs(sideMenuWidth() - (before + 100)) <= 4, "100 pixels toward the content widen it by 100: " + sideMenuWidth());
        dragTheLine(page, 2000);
        assertEquals(sideMenuWidth(), 480, "no wider than 480");
        dragTheLine(page, -2000);
        assertEquals(sideMenuWidth(), 180, "no narrower than 180");
    }

    @Test(description = "A reload keeps the top bar, the side menu, its width and the open tab", testName = "7da7c1ee-7523-4db9-82dd-846d0dfef39c", priority = 7, groups = "#161")
    public void aReloadKeepsTheTopBarTheSideMenuItsWidthAndTheOpenTab() {
        final @NotNull Page page = signedIn();
        Web.openAccount("web.myHistory");
        page.waitForResponse(saved -> saved.url().endsWith("/view"), () -> dragTheLine(page, 52));
        final int width = sideMenuWidth();
        element("web.view").click();
        page.waitForResponse(saved -> saved.url().endsWith("/view"), () -> element("web.view.topBar").click());
        page.keyboard().press("Escape");
        page.reload();
        assertThat(element("web.topBar")).isHidden();
        assertThat(element("web.statusBar")).isVisible();
        assertThat(element("web.tab.myHistory")).hasAttribute("aria-selected", "true");
        assertThat(element("myHistory.title")).isVisible();
        assertTrue(Math.abs(sideMenuWidth() - width) <= 1, "the width is kept: " + sideMenuWidth() + " for " + width);
    }

    @Test(description = "The language is chosen in Settings' list, not in the top bar", testName = "adc698ce-41cb-4b89-8c89-6a4d51b0a772", priority = 8, groups = "#161")
    public void theLanguageIsChosenInSettingsNotInTheTopBar() {
        final @NotNull Page page = signedIn();
        final @NotNull Locator topBar = element("web.topBar");
        assertThat(topBar.locator("a[href^='/language/']")).hasCount(0);
        Web.openSettings();
        assertThat(element("myAccount.language")).hasText(Words.of("ar", "myAccount.language"));
        element("myAccount.english").click();
        assertThat(page.locator("html")).hasAttribute("dir", "ltr");
        assertThat(element("web.sharedSettings")).containsText(Words.of("en", "sharedSettings.title"));
        assertThat(element("web.fold")).hasText("«");
    }

    @Test(description = "The page never scrolls", testName = "fff489e1-517b-4d6b-a81e-f8792ce3e9b5", priority = 9, groups = "#161")
    public void thePageNeverScrolls() {
        final @NotNull Page page = signedIn();
        Web.openAccount("web.myHistory");
        assertFalse((Boolean) page.evaluate("() => document.documentElement.scrollHeight > innerHeight || document.documentElement.scrollWidth > innerWidth"),
                "at a laptop's width");
        page.setViewportSize(390, 760);
        assertFalse((Boolean) page.evaluate("() => document.documentElement.scrollHeight > innerHeight || document.documentElement.scrollWidth > innerWidth"),
                "at a phone's width");
    }

    @Test(description = "My account in the status bar opens My history, Shared settings and Sign out", testName = "fcbd40c5-62bd-4511-8b65-12a298695356",
            priority = 10, groups = "#161")
    public void myAccountInTheStatusBarOpensMyHistorySharedSettingsAndSignOut() {
        signedIn();
        assertThat(element("web.topBar").locator("[id='myAccount.signOut']")).hasCount(0);
        assertThat(element("web.accountMenu")).isHidden();
        element("web.account").click();
        assertThat(element("web.accountMenu")).isVisible();
        final @NotNull BoundingBox menu = element("web.accountMenu").boundingBox(), account = element("web.account").boundingBox();
        assertTrue(menu.y + menu.height <= account.y + 1 && Math.abs(menu.x - account.x) < 200, "My account opens above its button: " + menu.y + " for " + account.y);
        assertThat(element("web.account.name")).hasText(Words.of("ar", "web.myAccount"));
        assertThat(element("web.accountMenu.name")).not().isEmpty();
        assertThat(element("web.myHistory")).hasText(Words.of("ar", "history.myTitle"));
        assertThat(element("web.sharedSettings")).containsText(Words.of("ar", "sharedSettings.title"));
        element("web.myHistory").click();
        assertThat(element("myHistory.title")).isVisible();
        assertThat(element("web.accountMenu")).isHidden();
        Web.openAccount("myAccount.signOut");
        assertThat(element("signIn.login")).isVisible();
    }

    @Test(description = "More folds the side menu's items used now and then until it is clicked, and opens with them when one is in front",
            testName = "3fe0ba62-3eec-4700-b2aa-47112660bcf5", priority = 11, groups = "#161")
    public void moreFoldsTheSideMenusItemsUsedNowAndThenUntilItIsClicked() {
        final @NotNull Page page = signedIn();
        assertThat(element("web.item.documents")).isHidden();
        element("web.more.toggle").click();
        assertThat(element("web.item.documents")).isVisible();
        element("web.item.myPermissions").click();
        assertThat(element("web.tab.myPermissions")).hasAttribute("aria-selected", "true");
        page.reload();
        assertThat(element("web.more")).hasAttribute("open", "");
        assertThat(element("web.item.myPermissions")).hasAttribute("aria-current", "true");
    }

    @Test(description = "Alt+W closes the tab in front", testName = "6e608b7c-5c32-44ad-af97-c53edbd6f5c1", priority = 12, groups = "#161")
    public void altWClosesTheTabInFront() {
        final @NotNull Page page = signedIn();
        Web.openAccount("web.myHistory");
        assertThat(element("web.tab.myHistory")).hasAttribute("aria-selected", "true");
        assertThat(element("web.tab.myHistory.close")).hasAttribute("data-tip", Words.of("ar", "web.close") + " \u2068(Alt+W)\u2069");
        page.keyboard().press("Alt+KeyW");
        assertThat(element("web.tab.myHistory")).hasCount(0);
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
    }

    @Test(description = "Every side menu item a person may not open is gray with the permission it needs", testName = "6f5b2ad1-a00d-440e-a88c-c9df0160ce49", priority = 13, groups = "#161")
    public void everySideMenuItemAPersonMayNotOpenIsGrayWithThePermissionItNeeds() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept), "home");
        Map.ofEntries(Map.entry("approvals", "seeApprovals"), Map.entry("reports", "seeReports"), Map.entry("expenses", "seeExpenses"), Map.entry("revenue", "seeRevenue"),
                Map.entry("projectHistory", "seeProjectHistory"), Map.entry("users", "seeUsers"), Map.entry("requests", "seePermissionRequests"),
                Map.entry("joinRequests", "seeJoinRequests"), Map.entry("items", "seeStructure"), Map.entry("columns", "seeStructure"),
                Map.entry("paymentMethods", "seePaymentMethods"), Map.entry("vat", "seeVat")).forEach(WorkInTheShellTest::itemGrayWithout);
        Web.on(kept, People.bare(kept), "home");
        Map.of("accounts", "seeAccounts", "suppliers", "seeSuppliers", "contracts", "seeContracts", "documents", "seeDocuments").forEach(WorkInTheShellTest::itemGrayWithout);
        assertThat(element("summary.refused")).hasText(Words.needs("seeSummary"));
    }

    @Test(description = "Every control of a page a person may not use is gray with the permission it needs", testName = "a3cad8a7-0046-4bb6-a4be-80c995e0089d", priority = 14, groups = "#161")
    public void everyControlOfAPageAPersonMayNotUseIsGrayWithThePermissionItNeeds() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        controlsGrayOn(kept, "accounts", Map.of("accounts.add", "addAccounts", "accounts.transfer", "transferMoney"));
        controlsGrayOn(kept, "approvals", Map.of("approvals.history", "seeApprovalHistory", "approvals.approveSelected", "approveEntries"), "seeApprovals");
        controlsGrayOn(kept, "suppliers", Map.of("suppliers.add", "addSupplier"));
        controlsGrayOn(kept, "contracts", Map.of("contracts.add", "addContracts"));
        controlsGrayOn(kept, "documents", Map.of("documents.add", "addDocuments"));
        controlsGrayOn(kept, "users", Map.of("users.new", "addUsers"), "seeUsers");
        controlsGrayOn(kept, "paymentMethods", Map.of("paymentMethods.add", "addPaymentMethods"), "seePaymentMethods");
        controlsGrayOn(kept, "items", Map.of("categories.add", "addCategories", "items.add", "addItems"), "seeStructure");
        controlsGrayOn(kept, "columns", Map.of("columns.add", "addColumns"), "seeStructure");
        controlsGrayOn(kept, "projectInfo", Map.of("projectInfo.rename", "editProject", "projectInfo.description", "editProject", "projectInfo.addUnit", "addUnits",
                "projectInfo.close", "closeProject", "projectInfo.exportTables", "exportProjectFile", "projectInfo.importFile", "importProjectFile",
                "projectInfo.archive", "archiveProject", "projectInfo.retrieve", "retrieveProject"));
    }

    /** The side menu's item called item stands gray, titled with the reason the lack of permission gives (redix-api #208 R1, D13). */
    private static void itemGrayWithout(final @NotNull String item, final @NotNull String permission) {
        assertThat(element("web.item." + item)).hasAttribute("aria-disabled", "true");
        assertThat(element("web.item." + item)).hasAttribute("title", Words.needs(permission));
    }

    /** Each of controls, by its id, stands disabled on the page item opens, titled with the reason the lack of its permission gives, for a new member
     *  of kept's project holding what every member holds and opening, which the page needs (redix-api #208 R1, R7). */
    private static void controlsGrayOn(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull Map<String, String> controls, final @NotNull String... opening) {
        Web.on(kept, People.in(kept, opening), item);
        controls.forEach((control, permission) -> {
            assertThat(element(control)).isDisabled();
            assertThat(element(control)).hasAttribute("title", Words.needs(permission));
        });
    }

    @Test(description = "Every action of a records panel a person may not use is gray with the permission it needs", testName = "243a860f-a63c-465b-bec0-a4e9f261e13c", priority = 15, groups = "#161")
    public void everyActionOfARecordsPanelAPersonMayNotUseIsGrayWithThePermissionItNeeds() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        actionsGrayOn(kept, "accounts", "[id^='accounts.row.']", "account", Map.of("accounts.edit", "editAccounts", "accounts.disable", "disableAccounts", "accounts.delete", "deleteAccounts"));
        actionsGrayOn(kept, "contracts", "[id^='contracts.row.']", "contract", Map.of("contracts.edit", "editContracts", "contracts.disable", "disableContracts"));
        actionsGrayOn(kept, "paymentMethods", "tr[id^='paymentMethods.row.']", "paymentMethod", Map.of("paymentMethods.rename", "editPaymentMethods", "paymentMethods.disable",
                "disablePaymentMethods", "paymentMethods.delete", "deletePaymentMethods"), "seePaymentMethods");
        actionsGrayOn(kept, "users", "[id^='users.row.']:has-text('" + kept.manager().email() + "')", "user", Map.of("users.edit", "editUsers", "users.disable", "disableUsers"), "seeUsers");
        actionsGrayOn(Ledger.withEntriesNaming(List.of("Supplier A")), "suppliers", "[id^='suppliers.row.']", "supplier", Map.of("suppliers.edit", "editSuppliers", "suppliers.disable",
                "disableSuppliers"));
    }

    /** Each of actions, by its id, stands disabled in the panel of the first row row finds on the page item opens, titled with the reason the lack of its
     *  permission gives, for a new member of kept's project holding what every member holds and opening, which the page needs (redix-api #208 R6, R12). */
    private static void actionsGrayOn(final @NotNull Ledger.Kept kept, final @NotNull String item, final @NotNull String row, final @NotNull String panel, final @NotNull Map<String, String> actions, final @NotNull String... opening) {
        Web.on(kept, People.in(kept, opening), item).locator(row).first().click();
        actions.forEach((action, permission) -> {
            assertThat(panelAction(panel, action)).isDisabled();
            assertThat(element(action)).hasAttribute("title", Words.needs(permission));
        });
    }

    @Test(description = "A tab left open when its permission is taken shows only why on the next visit", testName = "b2255416-9493-457b-82d1-87830cfff596", priority = 16, groups = "#161")
    public void aTabLeftOpenWhenItsPermissionIsTakenShowsOnlyWhyOnTheNextVisit() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Person checker = People.in(kept, "seeApprovals");
        final @NotNull Page page = Web.on(kept, checker, "approvals");
        People.take(kept, checker, "seeApprovals");
        page.reload();
        assertThat(element("web.tab.refused")).hasText(Words.needs("seeApprovals"));
        assertThat(element("approvals.page")).hasCount(0);
    }

    @Test(description = "A form another site posts is refused before it does anything", testName = "ea533853-0455-4c54-9389-9c70e75fceec", priority = 17, groups = "#161")
    public void aFormAnotherSitePostsIsRefusedBeforeItDoesAnything() {
        final @NotNull Page page = signedIn();
        for (final @NotNull Map.Entry<String, String> foreign : Map.of("Origin", "https://another.example", "Sec-Fetch-Site", "cross-site").entrySet()) {
            assertEquals(page.request().post(Web.URL + "/sign-out", RequestOptions.create().setHeader(foreign.getKey(), foreign.getValue())).status(), 403,
                    foreign.getKey());
        }
        page.reload();
        assertThat(element("web.sideMenu")).isVisible();
    }

    @Test(description = "A tab no feature opens is not found, and the shell keeps its tabs", testName = "88f6db45-f2e5-4132-b5d5-7f13e4ed6327", priority = 18, groups = "#161")
    public void aTabNoFeatureOpensIsNotFoundAndTheShellKeepsItsTabs() {
        final @NotNull Page page = signedIn();
        assertEquals(page.request().get(Web.URL + "/tab/nothing").status(), 404);
        page.reload();
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        assertThat(element("web.tab.nothing")).hasCount(0);
    }

    @Test(description = "A report tab left open in a project the person no longer works in is titled by its page's word", testName = "d65cbbb2-3d63-4e4a-a1b7-f7c8d08658ec",
            priority = 19, groups = "#161")
    public void aReportTabLeftOpenInAProjectThePersonNoLongerWorksInIsTitledByItsPagesWord() {
        final @NotNull Ledger.Kept left = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Ledger.Kept staying = Ledger.withNoEntries();
        final @NotNull Person person = People.in(left, "seeExpenses", "seeItemReports");
        given(Api.as(People.token(staying.manager()))).body(Map.of("displayName", "", "mobile", "", "email", person.email(), "permissions",
                List.of("seeSummary", "seeExpenses", "seeItemReports"), "roleName", "")).post("/projects/" + staying.projectId() + "/users").then().statusCode(201);
        given(Api.as(People.token(person))).post("/projects/" + staying.projectId() + "/default").then().statusCode(200);
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        element("web.project").click();
        element("web.projects." + left.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("expenses");
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("web.tab.itemReport.title")).hasText("Excavation");
        People.take(left, person, "readProject");
        page.reload();
        assertThat(element("web.project")).containsText(given(Api.as(People.token(person))).get("/projects").then().statusCode(200).extract()
                .<String>path("find { it.id == '" + staying.projectId() + "' }.name"));
        assertThat(element("web.tab.itemReport.title")).hasText(Words.of("ar", "contracts.item"));
    }

    @Test(description = "A record's panel of a page the person may not open is refused by its address", testName = "766251b6-99e1-4840-9bb8-a74272768810", priority = 20, groups = "#161")
    public void aRecordsPanelOfAPageThePersonMayNotOpenIsRefusedByItsAddress() {
        final @NotNull Ledger.Kept kept = Ledger.withContract(100);
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull List<String> addresses = List.of(
                "/details/account/" + given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("[0].id"),
                "/details/supplier/" + given(Api.as(token)).get(path + "/suppliers").then().statusCode(200).extract().path("[0].id"),
                "/details/contract/" + given(Api.as(token)).get(path + "/contracts").then().statusCode(200).extract().path("[0].id"),
                "/details/payment-method/" + given(Api.as(token)).get(path + "/payment-methods").then().statusCode(200).extract().path("[0].id"),
                "/details/user/" + given(Api.as(token)).get(path + "/users").then().statusCode(200).extract().path("[0].id"),
                "/details/document/new");
        final @NotNull Page manager = Web.atHome(kept);
        for (final @NotNull String address : addresses) {
            assertEquals(manager.request().get(Web.URL + address).status(), 200, address);
        }
        final @NotNull Page bare = Web.atHome(kept, People.bare(kept));
        for (final @NotNull String address : addresses) {
            assertEquals(bare.request().get(Web.URL + address).status(), 403, address);
        }
    }

    @Test(description = "The shell's stylesheet and script are served from addresses kept a year, and a file the web has not is not found",
            testName = "1fba5f57-ecce-4bee-9704-3d54f61e5a27", priority = 21, groups = "#161")
    public void theShellsStylesheetAndScriptAreServedFromAddressesKeptAYearAndAFileTheWebHasNotIsNotFound() {
        final @NotNull Page page = Web.page();
        final @NotNull Map<String, String> kinds = Map.of(page.locator("link[rel=stylesheet]").getAttribute("href"), "text/css; charset=utf-8",
                page.locator("script[src]").getAttribute("src"), "text/javascript; charset=utf-8");
        kinds.forEach((address, kind) -> {
            final @NotNull APIResponse served = page.request().get(Web.URL + address);
            assertEquals(served.status(), 200, address);
            assertEquals(served.headers().get("content-type"), kind, address);
            assertEquals(served.headers().get("cache-control"), "public, max-age=31536000, immutable", address);
        });
        assertEquals(page.request().get(Web.URL + "/assets/redix.css").status(), 404);
    }

    @Test(description = "A page sets where it may be framed, sent and embedded, and the files it shows keep only what every answer carries",
            testName = "a507a2e2-4b33-4c84-8401-7ccd07510d33", priority = 22, groups = "#161")
    public void aPageSetsWhereItMayBeFramedSentAndEmbeddedAndTheFilesItShowsKeepOnlyWhatEveryAnswerCarries() {
        final @NotNull Page page = Web.page();
        final @NotNull APIResponse shell = page.request().get(Web.URL + "/");
        final @NotNull APIResponse stylesheet = page.request().get(Web.URL + page.locator("link[rel=stylesheet]").getAttribute("href"));
        assertEquals(shell.headers().get("content-security-policy"), "frame-ancestors 'none'; base-uri 'none'; form-action 'self'; object-src 'none'");
        for (final @NotNull APIResponse answer : List.of(shell, stylesheet)) {
            assertEquals(answer.headers().get("x-content-type-options"), "nosniff", answer.url());
            assertEquals(answer.headers().get("referrer-policy"), "same-origin", answer.url());
        }
        assertNull(stylesheet.headers().get("content-security-policy"));
    }

    @Test(description = "Whoever works in no project finds every form that changes a project missing by its address", testName = "fac5128a-7a42-45f9-8bda-90ca35f889b2", priority = 23, groups = "#161")
    public void whoeverWorksInNoProjectFindsEveryFormThatChangesAProjectMissingByItsAddress() {
        final @NotNull Page page = Web.page();
        Web.signIn(People.newcomer());
        for (final @NotNull String path : List.of("/approvals/approve", "/transfer", "/count", "/users/new", "/permission-request", "/reports/issue")) {
            assertEquals(page.request().post(Web.URL + path).status(), 404, path);
        }
        assertEquals(page.request().get(Web.URL + "/details/permission-request").status(), 404);
    }

    @Test(description = "A language or a look there is none of is not found, a tab, a project, a change or a list's columns asked with no session answers the sign-in form whatever it names, and a tab or a list's columns there is none of is not found once signed in (findings row 750)",
            testName = "5f7c1803-ca66-45b0-9516-629fa5489f27", priority = 24, groups = "#161")
    public void aLanguageOrALookThereIsNoneOfIsNotFoundAndAnythingAskedWithNoSessionAnswersTheSignInFormWhileATabOrAListsColumnsThereIsNoneOfIsNotFoundSignedIn() {
        final @NotNull Page page = Web.page();
        assertEquals(page.request().get(Web.URL + "/language/fr").status(), 404);
        assertEquals(page.request().get(Web.URL + "/theme/sepia").status(), 404);
        assertTrue(page.request().get(Web.URL + "/tab/entries").text().contains("signIn.login"), "a tab");
        assertTrue(page.request().get(Web.URL + "/tab/nothing").text().contains("signIn.login"), "a tab there is none of");
        assertTrue(page.request().post(Web.URL + "/project/" + UUID.randomUUID()).text().contains("signIn.login"), "a project");
        assertTrue(page.request().post(Web.URL + "/column/new/add").text().contains("signIn.login"), "a change");
        assertTrue(page.request().post(Web.URL + "/columns/suppliers").text().contains("signIn.login"), "a list's columns there is none of");
        Web.signIn(People.newcomer());
        assertEquals(page.request().get(Web.URL + "/tab/nothing").status(), 404);
        assertEquals(page.request().post(Web.URL + "/columns/suppliers").status(), 404);
    }

    @Test(description = "A member without a form's permission is refused it by its address", testName = "364a4f97-b67f-4a16-a4d0-ff72d12dd1d5", priority = 25, groups = "#208")
    public void aMemberWithoutAFormsPermissionIsRefusedItByItsAddress() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        for (final @NotNull String path : List.of("/approvals/approve", "/transfer", "/users/new", "/reports/issue", "/retrieve/preview")) {
            assertEquals(member.request().post(Web.URL + path).status(), 403, path);
        }
        assertEquals(member.request().get(Web.URL + "/details/transfer").status(), 404);
    }

    @Test(description = "A member without reports is refused the periodic report's file by its address", testName = "b16622c7-f4b4-4894-bd12-9484219ce2b9", priority = 26, groups = "#208")
    public void aMemberWithoutReportsIsRefusedThePeriodicReportsFileByItsAddress() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        for (final @NotNull String format : List.of("pdf", "xlsx")) {
            assertEquals(member.request().get(Web.URL + "/report-file/periodic/1/" + format).status(), 403, format);
        }
    }

    @Test(description = "Once signed in, the version stands in the status bar's middle, between the host and My account, and no longer at the foot of Settings",
            testName = "2c0f5b64-7603-4f24-ac74-5097a7d48ea4", priority = 27, groups = "#161")
    public void onceSignedInTheVersionStandsInTheStatusBarsMiddleAndNoLongerInSettings() {
        signedIn();
        assertThat(element("web.statusBar").locator("[id='appVersion.line']")).hasText(Pattern.compile(Words.of("ar", "app.version") + " \\d+\\.\\d+\\.\\d+"));
        final @NotNull BoundingBox host = element("web.host").boundingBox(), version = element("appVersion.line").boundingBox(), account = element("web.account").boundingBox();
        final double towardsTheHost = host.x - (version.x + version.width), towardsMyAccount = version.x - (account.x + account.width);
        assertTrue(towardsTheHost > 0 && towardsMyAccount > 0 && Math.abs(towardsTheHost - towardsMyAccount) < 2, "in the middle: " + towardsTheHost + " and " + towardsMyAccount);
        assertThat(element("web.topBar").locator("[id='appVersion.line']")).hasCount(0);
        Web.openSettings();
        assertThat(element("sharedSettings.version")).hasCount(0);
    }

    /** The names of the suppliers of kept's project, as its manager reads them. */
    private static @NotNull List<String> suppliersOf(final @NotNull Ledger.Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/suppliers").then().statusCode(200).extract().jsonPath().getList("name");
    }

    @Test(description = "Findings row 681: a tab's request works in the tab's own project, whichever project another tab chose since", testName = "7c02ccd3-7c54-4084-8d15-adc55631b158", priority = 28, groups = "#161")
    public void aTabsRequestWorksInTheTabsOwnProjectWhicheverProjectAnotherTabChoseSince() {
        final @NotNull Ledger.Kept first = Ledger.empty();
        final @NotNull Ledger.Kept second = Ledger.emptyOf(first.manager());
        final @NotNull Page page = Web.atHome(first);
        assertEquals(page.request().post(Web.URL + "/project/" + second.projectId()).status(), 200);

        Web.openItem("suppliers");
        element("suppliers.add").click();
        element("suppliers.supplierName").fill("Steel Co");
        element("supplier.save").click();
        assertThat(element("supplier.title")).hasText("Steel Co");
        assertEquals(page.request().post(Web.URL + "/supplier", RequestOptions.create().setForm(FormData.create().set("name", "Cement Co"))).status(), 200);

        final @NotNull List<String> firsts = suppliersOf(first);
        final @NotNull List<String> seconds = suppliersOf(second);
        assertEquals(List.of(firsts.contains("Steel Co"), firsts.contains("Cement Co"), seconds.contains("Steel Co"), seconds.contains("Cement Co")), List.of(true, false, false, true));
    }

    @Test(description = "Findings row 690: a request refused after the page was drawn says why in the status bar, until the next one succeeds", testName = "2bde759e-6ff8-4a55-9fb1-798104aef29b", priority = 29,
            groups = "#161")
    public void aRequestRefusedAfterThePageWasDrawnSaysWhyInTheStatusBarUntilTheNextOneSucceeds() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Person issuer = People.in(kept, "seeReports", "generateReports");
        Web.on(kept, issuer, "reports");
        element("reports.issue").click();
        assertThat(element("reports.askQuestion")).isVisible();
        People.take(kept, issuer, "generateReports");

        element("reports.issueConfirm").click();
        assertThat(element("web.failure")).hasText(Words.of("ar", "web.forbidden"));
        element("reports.issueCancel").click();
        assertThat(element("web.failure")).isHidden();
    }

    @Test(description = "redix-api #232: a page the web draws is gzipped and whole for a browser that takes it, and plain for one that does not", testName = "3b923a3f-0776-4b1b-9de5-45a881708480",
            priority = 30, groups = "#232")
    public void aPageTheWebDrawsIsGzippedAndWholeForABrowserThatTakesItAndPlainForOneThatDoesNot() {
        final @NotNull Page page = Web.atHome(Ledger.empty());
        final @NotNull APIResponse zipped = page.request().get(Web.URL + "/tab/home", RequestOptions.create().setHeader("Accept-Encoding", "gzip"));
        final @NotNull APIResponse plain = page.request().get(Web.URL + "/tab/home", RequestOptions.create().setHeader("Accept-Encoding", "identity"));
        assertEquals(zipped.headers().get("content-encoding"), "gzip");
        assertNull(plain.headers().get("content-encoding"));
        assertEquals(List.of(zipped.headers().get("vary"), plain.headers().get("vary")), List.of("Accept-Encoding", "Accept-Encoding"));
        assertTrue(plain.text().contains("id=\"web.details\""), "the last part drawn arrived");
        assertEquals(zipped.text(), plain.text());
    }
}
