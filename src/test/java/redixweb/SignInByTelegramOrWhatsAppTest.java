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

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's sign-in by a mobile where the instance sends its code by Telegram, WhatsApp or both (redix-api #215 R4, R9, R19, D13), as the app's. */
public class SignInByTelegramOrWhatsAppTest {
    /** Types person's mobile and sends it, on a fresh page. */
    private static void sendMobileOf(final @NotNull Person person) {
        Web.page();
        element("signIn.login").fill(person.mobile());
        element("signIn.sendCode").click();
    }

    /** The code form says the code went to Telegram, how to link the first time, and opens REDIX's bot. */
    private static void showsTheTelegramWay() {
        assertThat(element("signIn.codeSent")).hasText(Words.of("ar", "signIn.codeSentToTelegram"));
        assertThat(element("signIn.telegramFirstTime")).hasText(Words.of("ar", "signIn.telegramFirstTime"));
        assertThat(element("signIn.openTelegram")).hasAttribute("href", "https://t.me/" + Channels.setting("Telegram__Bot"));
        assertThat(element("signIn.code")).isFocused();
    }

    /** The code form opens a chat with REDIX's number, the message written, again for another code, and offers the email when no message comes. */
    private static void showsTheWhatsAppWay() {
        final @NotNull String chat = "https://wa.me/" + Channels.setting("WhatsApp__Number").substring(1) + "?text="
                + URLEncoder.encode(Words.of("ar", "signIn.whatsAppMessage"), StandardCharsets.UTF_8);
        assertThat(element("signIn.codeSent")).hasText(Words.of("ar", "signIn.codeByWhatsApp"));
        assertThat(element("signIn.openWhatsApp")).hasAttribute("href", chat);
        assertThat(element("signIn.anotherCode")).hasAttribute("href", chat);
        assertThat(element("signIn.orEmail")).hasText(Words.of("ar", "signIn.orEmail"));
    }

    @Test(description = "With both ways on a mobile chooses Telegram", testName = "3e247445-7ee3-4d3c-9ea9-5b8b48a31778", priority = 1, groups = Channels.BOTH)
    public void withBothWaysOnAMobileChoosesTelegram() {
        sendMobileOf(People.inAProject());
        assertThat(element("signIn.chooseChannel")).hasText(Words.of("ar", "signIn.chooseChannel"));
        assertThat(element("signIn.byWhatsApp")).hasText(Words.of("ar", "signIn.byWhatsApp"));
        element("signIn.byTelegram").click();
        showsTheTelegramWay();
    }

    @Test(description = "With both ways on a mobile chooses WhatsApp", testName = "c9c58914-ea6d-4f41-9de0-e252b002e6d8", priority = 2, groups = Channels.BOTH)
    public void withBothWaysOnAMobileChoosesWhatsApp() {
        sendMobileOf(People.inAProject());
        assertThat(element("signIn.byTelegram")).hasText(Words.of("ar", "signIn.byTelegram"));
        element("signIn.byWhatsApp").click();
        showsTheWhatsAppWay();
    }

    @Test(description = "With Telegram alone a mobile goes to it with nothing to choose", testName = "0bd95bce-1753-4612-b0bd-1b5ed1ed3dd0", priority = 3, groups = Channels.TELEGRAM)
    public void withTelegramAloneAMobileGoesToItWithNothingToChoose() {
        sendMobileOf(People.inAProject());
        showsTheTelegramWay();
        assertThat(element("signIn.chooseChannel")).hasCount(0);
    }

    @Test(description = "With WhatsApp alone a mobile goes to it with nothing to choose", testName = "cdbfd676-2146-4ba0-a3cf-18836298f5c6", priority = 4, groups = Channels.WHATSAPP)
    public void withWhatsAppAloneAMobileGoesToItWithNothingToChoose() {
        sendMobileOf(People.inAProject());
        showsTheWhatsAppWay();
        assertThat(element("signIn.chooseChannel")).hasCount(0);
    }

    @Test(description = "With either way on an email still signs in by its emailed code", testName = "e8d23ad9-e494-430e-aa4d-38e1b4e7f02b", priority = 5,
            groups = {Channels.TELEGRAM, Channels.WHATSAPP, Channels.BOTH})
    public void withEitherWayOnAnEmailStillSignsInByItsEmailedCode() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        element("signIn.code").fill(Web.codeAskedFor(person.email(), person.email()));
        assertThat(element("signIn.chooseChannel")).hasCount(0);
        element("signIn.submit").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }
}
