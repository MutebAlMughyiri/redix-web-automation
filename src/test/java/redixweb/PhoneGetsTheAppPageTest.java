// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;

/** What a phone's browser gets at the web's address (redix-api #176, UC-002): the page sending it to the app, and the web only when asked for. */
public class PhoneGetsTheAppPageTest {
    @Test(description = "A phone's browser gets the page naming the app's stores, not the sign-in", testName = "9937539f-3ea6-4049-bd3f-24d05a88865a", priority = 1, groups = "UC-002")
    public void aPhoneBrowserGetsThePhonePageNotTheSignIn() {
        Web.phone();
        assertThat(element("phone.title")).hasText(Words.of("ar", "phone.title"));
        assertThat(element("phone.why")).hasText(Words.of("ar", "phone.why"));
        assertThat(element("signIn.stores")).isVisible();
        assertThat(element("phone.webAnyway")).hasText(Words.of("ar", "phone.webAnyway"));
        assertThat(element("phone.webAnyway.hint")).hasText(Words.of("ar", "phone.webAnywayHint"));
        assertThat(element("signIn.login")).hasCount(0);
    }

    @Test(description = "A computer's browser gets the sign-in, never the phone page", testName = "fa10ef89-1c72-4bba-9a0c-e46c16051ef3", priority = 2, groups = "UC-002")
    public void aComputerBrowserGetsTheSignIn() {
        Web.page();
        assertThat(element("signIn.login")).isVisible();
        assertThat(element("phone.page")).hasCount(0);
    }

    @Test(description = "Open the web anyway opens the sign-in on the phone and keeps the choice there", testName = "208357b9-2db9-4611-995e-f2d9a3be1d77", priority = 3, groups = "UC-002")
    public void openTheWebAnywayOpensTheSignInAndKeepsTheChoice() {
        final @NotNull Page page = Web.phone();
        element("phone.webAnyway").click();
        assertThat(element("signIn.login")).isVisible();
        assertEquals(Web.cookie("redix_phone"), "web");
        page.navigate("/");
        assertThat(element("signIn.login")).isVisible();
        assertThat(element("phone.page")).hasCount(0);
    }
}
