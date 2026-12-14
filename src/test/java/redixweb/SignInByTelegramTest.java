// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Channels;
import redix.support.People;
import redix.support.People.Person;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's sign-in by a mobile where the instance sends its code by Telegram (redix-api #215 R4, R9, D13), as the app's; WhatsApp went (findings row 556). */
public class SignInByTelegramTest {
    /** Types person's mobile and sends it, on a fresh page. */
    private static void sendMobileOf(final @NotNull Person person) {
        Web.page();
        element("signIn.login").fill(person.mobile());
        element("signIn.sendCode").click();
    }

    @Test(description = "With Telegram on a mobile's code goes to it with nothing to choose", testName = "0bd95bce-1753-4612-b0bd-1b5ed1ed3dd0", priority = 1,
            groups = {Channels.TELEGRAM, "UC-002"})
    public void withTelegramOnAMobilesCodeGoesToItWithNothingToChoose() {
        sendMobileOf(People.inAProject());
        assertThat(element("signIn.codeSent")).hasText(Words.of("ar", "signIn.codeSentToTelegram"));
        assertThat(element("signIn.telegramFirstTime")).hasText(Words.of("ar", "signIn.telegramFirstTime"));
        assertThat(element("signIn.openTelegram")).hasAttribute("href", "https://t.me/" + Channels.setting("Telegram__Bot"));
        assertThat(element("signIn.code")).isFocused();
        assertThat(element("signIn.chooseChannel")).hasCount(0);
        assertThat(element("signIn.openWhatsApp")).hasCount(0);
    }

    @Test(description = "With Telegram on an email still signs in by its emailed code", testName = "e8d23ad9-e494-430e-aa4d-38e1b4e7f02b", priority = 2,
            groups = {Channels.TELEGRAM, "UC-002"})
    public void withTelegramOnAnEmailStillSignsInByItsEmailedCode() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        element("signIn.code").fill(Web.codeAskedFor(person.email(), person.email()));
        assertThat(element("signIn.codeSent")).containsText(person.email());
        element("signIn.submit").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }
}
