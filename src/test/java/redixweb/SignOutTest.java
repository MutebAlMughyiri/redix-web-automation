// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.People.Person;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

public class SignOutTest {
    @Test(description = "Sign out returns to the sign-in form, and a reload stays signed out", testName = "ce38b992-ebc0-4c6c-8e45-4ce24e5f3ac1", priority = 1, groups = "UC-062")
    public void signOutReturnsToTheSignInFormAndAReloadStaysSignedOut() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        Web.openAccount("myAccount.signOut");
        assertThat(element("signIn.login")).isVisible();
        assertThat(element("signIn.message")).isHidden();
        assertThat(element("web.sideMenu")).hasCount(0);
        assertTrue(page.context().cookies().stream().noneMatch(cookie -> cookie.name.equals("redix_access") || cookie.name.equals("redix_refresh")),
                "the session's cookies are gone");
        page.reload();
        assertThat(element("signIn.login")).isVisible();
        assertThat(element("signIn.message")).isHidden();
    }

    @Test(description = "A session ended elsewhere answers the next form sent with the sign-in form saying the session expired, and keeps nothing",
            testName = "2c98dc1f-9b8d-40b7-95bf-a3e2f0117533", priority = 2, groups = "UC-062")
    public void aSessionEndedElsewhereAnswersTheNextFormSentWithTheSignInFormSayingTheSessionExpiredAndKeepsNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        element("addEntry.movement.plus.input").check();
        Web.idle();
        element("addEntry.amount").fill("100");
        given(Api.as(Web.cookie("redix_access"))).post("/auth/sign-out").then().statusCode(204);
        element("addEntry.send").click();
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.sessionExpired"));
        assertThat(element("web.sideMenu")).hasCount(0);
        assertEquals(given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/count").then().statusCode(200).extract()
                .<Integer>path("seen"), 0);
    }
}
