// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.Cookie;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SameSiteAttribute;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Emails;
import redix.support.Google;
import redix.support.Limits;
import redix.support.People;
import redix.support.People.Person;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

public class SignInWithACodeSentToTheEmailTest {
    @Test(description = "The right code opens the shell, its parts arriving", testName = "7545083b-99e2-445b-9323-1038517af2ba", priority = 1, groups = "UC-002")
    public void theRightCodeOpensTheShellItsPartsArriving() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Web.signIn(person);
        assertThat(element("web.shell")).hasClass(Pattern.compile("\\barriving\\b"));
        assertThat(element("web.tabs")).isVisible();
        assertThat(element("web.account.name")).hasText(Words.of("ar", "web.myAccount"));
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
        assertThat(element("signIn.login")).hasCount(0);
    }

    @Test(description = "A wrong code is refused with the app's words", testName = "6b31c4c1-3ff3-4f67-98e2-7c3063f350bb", priority = 2, groups = "UC-002")
    public void aWrongCodeIsRefusedWithTheAppsWords() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        final @NotNull String code = Web.codeAskedFor(person.email(), person.email());
        element("signIn.code").fill(Emails.wrongCode(code));
        element("signIn.submit").click();
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.codeWrong"));
        assertThat(element("signIn.codeSent")).containsText(person.email());
        assertThat(element("web.sideMenu")).hasCount(0);
    }

    @Test(description = "The fifth wrong code ends the code", testName = "e94641b4-be3e-4a31-8227-ad444c4e14e3", priority = 3, groups = "UC-002")
    public void theFifthWrongCodeEndsTheCode() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        final @NotNull String code = Web.codeAskedFor(person.email(), person.email());
        element("signIn.code").fill(Emails.wrongCode(code));
        for (int wrong = 0; wrong < 5; wrong++) {
            page.waitForResponse(answer -> answer.url().endsWith("/sign-in/code"), () -> element("signIn.submit").click());
            assertThat(element("signIn.message")).isVisible();
        }
        element("signIn.code").fill(code);
        page.waitForResponse(answer -> answer.url().endsWith("/sign-in/code"), () -> element("signIn.submit").click());
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.codeWrong"));
        assertThat(element("web.sideMenu")).hasCount(0);
    }

    @Test(description = "The sign-in form asks for an email or a mobile and nothing else", testName = "47149d0a-ff76-45cc-a6c3-a65c1c152b01", priority = 4, groups = "UC-002")
    public void theSignInFormAsksForAnEmailOrAMobileAndNothingElse() {
        Web.page();
        for (final @NotNull String id : List.of("signIn.hint", "signIn.login", "signIn.sendCode", "myAccount.arabic", "myAccount.english")) {
            assertThat(element(id)).isVisible();
        }
        assertThat(element("signIn.login.label")).hasText(Words.of("ar", "signIn.emailOrMobile"));
        assertThat(element("signIn.message")).isHidden();
        for (final @NotNull String id : List.of("signIn.title", "signIn.password", "signIn.registerProject", "auth.forgotPassword", "signIn.code", "web.sideMenu")) {
            assertThat(element(id)).hasCount(0);
        }
        assertThat(element("appVersion.line")).hasText(Pattern.compile(Words.of("ar", "app.version") + " \\d+\\.\\d+\\.\\d+"));
    }

    @Test(description = "The email takes the focus, then the code, and Enter does each step", testName = "8fffb6b3-f96e-4cb6-b95d-35c66700f3aa", priority = 5, groups = "UC-002")
    public void theEmailTakesTheFocusThenTheCodeAndEnterDoesEachStep() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        assertThat(element("signIn.login")).isFocused();
        final @NotNull String last = Emails.last();
        page.keyboard().type(person.email());
        page.keyboard().press("Enter");
        assertThat(element("signIn.code")).isFocused();
        page.keyboard().type(Emails.codeIn(Emails.next(person.email(), last)));
        page.keyboard().press("Enter");
        assertThat(element("web.sideMenu")).isVisible();
    }

    @Test(description = "The language is chosen at the sign-in form's foot", testName = "9271ce12-62c8-4510-acb2-ac183988e62d", priority = 6, groups = "UC-002")
    public void theLanguageIsChosenAtTheSignInFormsFoot() {
        final @NotNull Page page = Web.page();
        assertThat(page.locator("html")).hasAttribute("dir", "rtl");
        element("myAccount.english").click();
        assertThat(page.locator("html")).hasAttribute("dir", "ltr");
        assertThat(element("signIn.sendCode")).hasText(Words.of("en", "signIn.sendCode"));
        page.reload();
        assertThat(page.locator("html")).hasAttribute("lang", "en");
        assertThat(element("myAccount.english")).hasAttribute("aria-current", "true");
    }

    @Test(description = "The session's cookies cannot be read by the page's script, and go with a link opened from mail (findings row 695)", testName = "3f0be4f0-72d7-47ce-909b-97dd9809e4f6",
            priority = 7, groups = "UC-002")
    public void theSessionsCookiesCannotBeReadByThePagesScriptAndGoWithALinkOpenedFromMail() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        final @NotNull String readable = String.valueOf(page.evaluate("document.cookie"));
        assertFalse(readable.contains("redix_access") || readable.contains("redix_refresh"), readable);
        final @NotNull List<Cookie> session = page.context().cookies().stream().filter(cookie -> cookie.name.startsWith("redix_access")
                || cookie.name.startsWith("redix_refresh")).toList();
        assertEquals(session.size(), 2);
        for (final @NotNull Cookie cookie : session) {
            assertTrue(cookie.httpOnly && cookie.secure && cookie.sameSite == SameSiteAttribute.LAX, cookie.name);
        }
    }

    @Test(description = "A reload keeps the person signed in", testName = "5d0402a3-c2ad-44ab-9c8c-ef216a5e8bd1", priority = 8, groups = "UC-002")
    public void aReloadKeepsThePersonSignedIn() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        page.reload();
        assertThat(element("web.sideMenu")).isVisible();
        assertThat(element("web.account.name")).hasText(Words.of("ar", "web.myAccount"));
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
        assertThat(element("signIn.login")).hasCount(0);
        assertThat(element("web.shell")).not().hasClass(Pattern.compile("\\barriving\\b"));
    }

    @Test(description = "Signing in opens Home in front, the tabs left open staying behind it", testName = "804f99c6-25ba-4f8e-81c3-41b687686131", priority = 9, groups = "UC-002")
    public void signingInOpensHomeInFrontTheTabsLeftOpenStayingBehindIt() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Web.signIn(person);
        Web.openAccount("web.myHistory");
        assertThat(element("web.tab.myHistory")).hasAttribute("aria-selected", "true");
        Web.openAccount("myAccount.signOut");
        Web.signIn(person);
        assertThat(element("web.tab.home")).hasAttribute("aria-selected", "true");
        assertThat(element("web.tab.myHistory")).hasAttribute("aria-selected", "false");
    }

    @Test(description = "A person signs in with their email in any letters", testName = "dab5a962-4f81-4ce5-bcb2-1e00e41f21ba", priority = 10, groups = "UC-002")
    public void aPersonSignsInWithTheirEmailInAnyLetters() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        element("signIn.code").fill(Web.codeAskedFor(person.email().toUpperCase(), person.email()));
        element("signIn.submit").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }

    @Test(description = "The sign-in offers Google under «أو» where the instance is set up for it", testName = "70b38815-b80b-4d68-af74-dc8726786702", priority = 11, groups = "UC-002")
    public void theSignInOffersGoogleUnderOrWhereTheInstanceIsSetUpForIt() {
        Web.page();
        assertThat(element("signIn.or")).hasText(Words.of("ar", "signIn.or"));
        assertThat(element("signIn.google.label")).hasText(Words.of("ar", "signIn.google"));
        assertThat(element("signIn.google")).hasAttribute("href", "/google/start");
        assertTrue(element("signIn.google").boundingBox().y > element("signIn.sendCode").boundingBox().y, "Google's button sits under «أرسل رمز الدخول»");
        final @NotNull APIResponse started = Web.current().request().get("/google/start", RequestOptions.create().setMaxRedirects(0));
        assertEquals(started.status(), 303);
        assertTrue(started.headers().get("location").startsWith(Google.ADDRESS + "/o/oauth2/v2/auth?"), started.headers().get("location"));
    }

    @Test(description = "A return from Google the browser did not begin says it did not finish", testName = "e6f31627-d74d-4c02-8473-b30ddaf0764e", priority = 12, groups = "UC-002")
    public void aReturnFromGoogleTheBrowserDidNotBeginSaysItDidNotFinish() {
        Web.page();
        Web.current().navigate("/google/callback?code=some-code&state=some-state");
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.googleFailed"));
        assertThat(element("web.sideMenu")).hasCount(0);
    }

    @Test(description = "A Google account opens the shell for the account holding its email", testName = "757ac93d-7f83-4926-85a9-1ea8243f3bfc", priority = 13, groups = "UC-002")
    public void aGoogleAccountOpensTheShellForTheAccountHoldingItsEmail() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Google.chooses(person.email());
        element("signIn.google").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }

    @Test(description = "A mobile signs in, its code sent to the email of its account", testName = "7e78a909-8a37-49c0-ae11-84673ca4e60c", priority = 14, groups = "UC-002")
    public void aMobileSignsInItsCodeSentToTheEmailOfItsAccount() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        final @NotNull String code = Web.codeAskedFor(person.mobile(), person.email());
        assertThat(element("signIn.codeSent")).hasText(Words.of("ar", "signIn.codeSentForMobile"));
        element("signIn.code").fill(code);
        element("signIn.submit").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }

    @Test(description = "A mobile nobody holds is answered as any other and its code opens nothing", testName = "9da65acc-5f4a-4a48-9ed7-7c33d7a5cfb4", priority = 15, groups = "UC-002")
    public void aMobileNobodyHoldsIsAnsweredAsAnyOtherAndItsCodeOpensNothing() {
        Web.page();
        element("signIn.login").fill("05" + People.tag());
        element("signIn.sendCode").click();
        assertThat(element("signIn.codeSent")).hasText(Words.of("ar", "signIn.codeSentForMobile"));
        element("signIn.code").fill("1234");
        element("signIn.submit").click();
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.codeWrong"));
        assertThat(element("web.sideMenu")).hasCount(0);
    }

    @Test(description = "What is neither an email nor a mobile is refused with the apps words", testName = "fd9b532a-f3a5-4fef-b994-0e0ea43b734e", priority = 16, groups = "UC-002")
    public void whatIsNeitherAnEmailNorAMobileIsRefusedWithTheAppsWords() {
        Web.page();
        element("signIn.login").fill("manager");
        element("signIn.sendCode").click();
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.invalidLogin"));
        assertThat(element("signIn.login")).hasValue("manager");
        assertThat(element("signIn.code")).hasCount(0);
    }

    @Test(description = "Back from the code keeps the email typed", testName = "7bac79cd-193a-402f-a0f6-43cf363ef0b8", priority = 17, groups = "UC-002")
    public void backFromTheCodeKeepsTheEmailTyped() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Web.codeAskedFor(person.email(), person.email());
        element("signIn.back").click();
        assertThat(element("signIn.login")).hasValue(person.email());
        assertThat(element("signIn.code")).hasCount(0);
    }

    @Test(description = "The code form counts its 2 minutes down, then says the code has expired and grays Sign in", testName = "5aaf47a7-224f-494d-ae35-d21e31c12523", priority = 18, groups = "UC-002")
    public void theCodeFormCountsItsTwoMinutesDownThenSaysTheCodeHasExpiredAndGraysSignIn() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        page.clock().install();
        Web.codeAskedFor(person.email(), person.email());
        expectAFreshCodesMinutes();
        page.clock().fastForward("02:00");
        assertThat(element("signIn.codeTimer")).hasText(Words.of("ar", "signIn.codeExpired"));
        assertThat(element("signIn.submit")).isDisabled();
        element("signIn.anotherCode").click();
        expectAFreshCodesMinutes();
        assertThat(element("signIn.submit")).isEnabled();
    }

    /** The code form's timer line says its code expires in about 2 minutes: 2:00 or a few seconds under. */
    private static void expectAFreshCodesMinutes() {
        assertThat(element("signIn.codeTimer")).containsText(Words.of("ar", "signIn.codeExpiresIn").replace(" {0}", ""));
        assertThat(element("signIn.codeTimer")).hasText(Pattern.compile("(2:00|1:5\\d)$"));
    }

    @Test(description = "The sign-in code takes four digits and nothing else", testName = "74830929-021e-4e59-a6e0-ef777e9b69c2", priority = 19, groups = "UC-002")
    public void theSignInCodeTakesFourDigitsAndNothingElse() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Web.codeAskedFor(person.email(), person.email());
        for (final @NotNull String refused : List.of("", "123", "12a4")) {
            element("signIn.code").fill(refused);
            assertTrue(Web.refuses("signIn.code"), "\"" + refused + "\"");
        }
        assertThat(element("signIn.code")).hasAttribute("maxlength", "4");
        element("signIn.code").fill("1234");
        assertFalse(Web.refuses("signIn.code"), "four digits");
    }

    @Test(description = "The sign-in email is required and holds the APIs longest email", testName = "327bc2d7-d233-43cc-8fc3-eeaef798dbc9", priority = 20, groups = "UC-002")
    public void theSignInEmailIsRequiredAndHoldsTheApisLongestEmail() {
        Web.page();
        assertThat(element("signIn.login")).hasAttribute("maxlength", Limits.of("emailMaxLength"));
        assertTrue(Web.refuses("signIn.login"), "nothing typed");
        element("signIn.login").fill("person@redix.test");
        assertFalse(Web.refuses("signIn.login"), "an email");
    }

    @Test(description = "An email nobody has becomes an account when its code is typed", testName = "a282f44b-0cc4-4bfa-a365-35b593dbfc55", priority = 21, groups = "UC-002")
    public void anEmailNobodyHasBecomesAnAccountWhenItsCodeIsTyped() {
        Web.page();
        Web.signIn("new" + People.tag() + "@redix.test");
        assertThat(element("projects.title")).isVisible();
        assertThat(Web.current().locator("[id^='projects.card.']")).hasCount(0);
        element("web.project").click();
        assertThat(element("projects.new")).isVisible();
    }

    @Test(description = "One line under Send code says signing in agrees to the terms and the privacy policy each a link to its page in a tab of its own", testName = "a7186c1e-f072-48ee-ac2e-1d7d6f3048b7", priority = 22, groups = "UC-002")
    public void oneLineUnderSendCodeSaysSigningInAgreesToTheTermsAndThePrivacyPolicyEachALinkToItsPageInATabOfItsOwn() {
        final @NotNull Page page = Web.page();
        assertThat(element("signIn.agreement")).isVisible();
        for (final @NotNull String part : List.of("terms", "privacy")) {
            assertThat(element("legal." + part)).hasText(Words.of("ar", "legal." + part));
            assertThat(element("legal." + part)).hasAttribute("href", "/" + part);
            assertThat(element("legal." + part)).hasAttribute("target", "_blank");
            assertEquals(page.request().get(Web.URL + "/" + part).status(), 200);
        }
    }

    @Test(description = "The sign-in says there is no connection when its request never reaches the server, the email kept", testName = "ae47dbd4-607b-4da2-8a36-3dfe2fc2f233",
            priority = 23, groups = "UC-002")
    public void theSignInSaysThereIsNoConnectionWhenItsRequestNeverReachesTheServerTheEmailKept() {
        final @NotNull Page page = Web.page();
        page.route("**/sign-in", Route::abort);
        element("signIn.login").fill("person@redix.test");
        element("signIn.sendCode").click();
        assertThat(element("signIn.message")).hasText(Words.of("ar", "signIn.noConnection"));
        assertThat(element("signIn.login")).hasValue("person@redix.test");
        assertThat(element("signIn.code")).hasCount(0);
    }

    @Test(description = "The browser keeps one install id for every sign-in", testName = "e6bd2106-712f-4d52-b619-529c5c7f6e30", priority = 24, groups = "UC-002")
    public void theBrowserKeepsOneInstallIdForEverySignIn() {
        final @NotNull Person person = People.inAProject();
        Web.page();
        Web.signIn(person);
        final @NotNull String install = Web.cookie("redix_install");
        assertFalse(install.isEmpty(), "the first sign-in keeps an install id");
        Web.openAccount("myAccount.signOut");
        Web.signIn(person);
        assertEquals(Web.cookie("redix_install"), install);
    }

    @Test(description = "A mobile typed in Arabic digits signs in", testName = "189f0976-e309-41ff-b914-4c6eafe7328c", priority = 25, groups = "UC-002")
    public void aMobileTypedInArabicDigitsSignsIn() {
        final @NotNull Person person = People.inAProject();
        final @NotNull String arabicMobile = person.mobile().chars()
                .mapToObj(letter -> String.valueOf(Character.isDigit(letter) ? (char) ('٠' + letter - '0') : (char) letter)).collect(Collectors.joining());
        Web.page();
        element("signIn.code").fill(Web.codeAskedFor(arabicMobile, person.email()));
        element("signIn.submit").click();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
    }

    @Test(description = "An access cookie gone with time is renewed from the session, the person still signed in", testName = "4d81daa4-ce79-4e96-9466-368ad767288a",
            priority = 26, groups = "UC-002")
    public void anAccessCookieGoneWithTimeIsRenewedFromTheSessionThePersonStillSignedIn() {
        final @NotNull Person person = People.inAProject();
        final @NotNull Page page = Web.page();
        Web.signIn(person);
        final @NotNull String refresh = Web.cookie("redix_refresh");
        page.context().clearCookies(new BrowserContext.ClearCookiesOptions().setName("redix_access"));
        page.reload();
        assertThat(element("web.accountMenu.name")).hasText(person.displayName());
        assertThat(element("signIn.login")).hasCount(0);
        assertFalse(Web.cookie("redix_access").isEmpty(), "a new access cookie");
        assertNotEquals(Web.cookie("redix_refresh"), refresh);
    }
}
