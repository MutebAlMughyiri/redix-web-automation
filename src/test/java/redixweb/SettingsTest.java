// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import java.util.List;
import java.util.regex.Pattern;
import redix.support.Emails;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;

/** The web's Settings (redix-api #175), for a new manager whose project was made through the API. */
public class SettingsTest {
    /**
     * The WCAG contrast of the text of the element whose id is id against the first background behind it that is not transparent: from 1, the same
     * colour, to 21, black on white.
     */
    private static double contrastOf(final @NotNull String id) {
        final double text = luminanceOf((String) element(id).evaluate("text => getComputedStyle(text).color"));
        final double behind = luminanceOf((String) element(id).evaluate("""
                text => {
                    let behind = text;
                    while (getComputedStyle(behind).backgroundColor === 'rgba(0, 0, 0, 0)') behind = behind.parentElement;
                    return getComputedStyle(behind).backgroundColor;
                }"""));
        return (Math.max(text, behind) + 0.05) / (Math.min(text, behind) + 0.05);
    }

    /** The relative luminance of a computed colour, rgb(r, g, b), as WCAG 2 defines it. */
    private static double luminanceOf(final @NotNull String colour) {
        final @NotNull double[] channels = Pattern.compile("[\\d.]+").matcher(colour).results().limit(3).mapToDouble(number -> Double.parseDouble(number.group()) / 255)
                .map(channel -> channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4)).toArray();
        return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
    }

    @Test(description = "Settings keeps the appearance chosen", testName = "2d9f6b1e-8a3c-4f5d-b7e2-6c4a0e8d1f95", priority = 1, groups = "Settings")
    public void settingsKeepsTheAppearanceChosen() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.theme.system")).hasAttribute("aria-current", "true");
        element("sharedSettings.theme.dark").click();
        assertThat(page.locator("html")).hasAttribute("data-theme", "dark");
        Web.openSettings();
        assertThat(element("sharedSettings.theme.dark")).hasAttribute("aria-current", "true");
        element("sharedSettings.theme.system").click();
        assertThat(page.locator("html")).not().hasAttribute("data-theme", "dark");
    }

    @Test(description = "My email asks for the code sent to the new email, and a wrong code is refused with the app's words", testName = "8b4e1d7a-2c9f-4a6e-b3d5-7f0c2a9e6b48",
            priority = 2, groups = "UC-010")
    public void myEmailAsksForTheCodeSentToTheNewEmailAndAWrongCodeIsRefusedWithTheAppsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        element("sharedSettings.changeEmail").click();
        assertThat(element("myEmail.email")).isFocused();
        final @NotNull String address = "new-" + kept.manager().email();
        final @NotNull String last = Emails.last();
        element("myEmail.email").fill(address);
        element("myEmail.send").click();
        assertThat(element("myEmail.sentTo")).containsText(address);
        assertThat(element("myEmail.code")).isFocused();
        element("myEmail.code").fill(Emails.wrongCode(Emails.codeIn(Emails.next(address, last))));
        element("myEmail.save").click();
        assertThat(element("myEmail.refusal")).hasText(Words.of("ar", "signIn.codeWrong"));
    }

    @Test(description = "My email's code counts its 2 minutes down, then says the code has expired and grays Save", testName = "b367b4be-cd64-4fa4-be5f-07c6d215008d",
            priority = 3, groups = "UC-010")
    public void myEmailsCodeCountsItsTwoMinutesDownThenSaysTheCodeHasExpiredAndGraysSave() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        page.clock().install();
        Web.signIn(kept.manager());
        Web.openSettings();
        element("sharedSettings.changeEmail").click();
        final @NotNull String address = "new-" + kept.manager().email();
        final @NotNull String last = Emails.last();
        element("myEmail.email").fill(address);
        element("myEmail.send").click();
        assertThat(element("myEmail.codeTimer")).containsText(Words.of("ar", "signIn.codeExpiresIn").replace(" {0}", ""));
        assertThat(element("myEmail.codeTimer")).hasText(Pattern.compile("(2:00|1:5\\d)$"));
        element("myEmail.code").fill(Emails.wrongCode(Emails.codeIn(Emails.next(address, last))));
        element("myEmail.save").click();
        assertThat(element("myEmail.refusal")).hasText(Words.of("ar", "signIn.codeWrong"));
        assertThat(element("myEmail.code")).hasValue(Pattern.compile("\\d+"));
        page.clock().fastForward("02:00");
        assertThat(element("myEmail.codeTimer")).hasText(Words.of("ar", "signIn.codeExpired"));
        assertThat(element("myEmail.save")).isDisabled();
    }

    @Test(description = "My email takes an address and holds the API's longest email", testName = "a517dd82-701e-4149-89e3-294793d11c94", priority = 4, groups = "UC-010")
    public void myEmailTakesAnAddressAndHoldsTheApisLongestEmail() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        element("sharedSettings.changeEmail").click();
        assertThat(element("myEmail.email")).hasAttribute("maxlength", Limits.of("emailMaxLength"));
        assertTrue(Web.refuses("myEmail.email"), "no email");
        element("myEmail.email").fill("not an address");
        assertTrue(Web.refuses("myEmail.email"), "no address");
        element("myEmail.email").fill("owner@redix.test");
        assertFalse(Web.refuses("myEmail.email"), "an address");
    }

    @Test(description = "My name and mobile are kept, shown at once in My account", testName = "36a14aab-1e3f-46b5-a727-56ad8d89c39d", priority = 5, groups = "Settings")
    public void myNameAndMobileAreKeptShownAtOnceInMyAccount() {
        final @NotNull People.Person person = People.inAProject();
        final @NotNull String tag = People.tag();
        Web.page();
        Web.signIn(person);
        Web.openSettings();
        assertThat(element("sharedSettings.myDetails.subtitle")).containsText(person.displayName());
        element("sharedSettings.changeDetails").click();
        assertThat(element("myDetails.name")).hasValue(person.displayName());
        assertThat(element("myDetails.mobile")).hasValue(People.kept(person.mobile()));
        element("myDetails.name").fill("Renamed " + tag);
        element("myDetails.mobile").fill("05" + tag);
        element("myDetails.save").click();
        assertThat(element("sharedSettings.myDetails.subtitle")).containsText(People.kept("05" + tag));
        assertThat(element("web.accountMenu.name")).hasText("Renamed " + tag);
    }

    @Test(description = "Number of rows shows ten for a new person, keeps the number typed, and fifty for a larger one", testName = "18198537-ed9b-4424-85ad-af902cbe6371",
            priority = 12, groups = "UC-010")
    public void numberOfRowsShowsTenForANewPersonKeepsTheNumberTypedAndFiftyForALargerOne() {
        Web.page();
        Web.signIn(People.inAProject());
        Web.openSettings();
        assertThat(element("sharedSettings.numberOfRows.subtitle")).hasText(String.valueOf(People.NUMBER_OF_ROWS));
        element("sharedSettings.numberOfRows").click();
        assertThat(element("numberOfRows.field")).hasValue(String.valueOf(People.NUMBER_OF_ROWS));
        element("numberOfRows.field").fill("25");
        element("numberOfRows.save").click();
        assertThat(element("sharedSettings.numberOfRows.subtitle")).hasText("25");
        Web.openSettings();
        element("sharedSettings.numberOfRows").click();
        element("numberOfRows.field").fill("80");
        element("numberOfRows.save").click();
        assertThat(element("sharedSettings.numberOfRows.subtitle")).hasText("50");
    }

    @Test(description = "Number of rows refuses what is no whole number above zero, in the browser and again on the server", testName = "a073bafe-d808-42a5-ab8f-451d6056b706",
            priority = 13, groups = "UC-010")
    public void numberOfRowsRefusesWhatIsNoWholeNumberAboveZeroInTheBrowserAndAgainOnTheServer() {
        final @NotNull Page page = Web.page();
        Web.signIn(People.inAProject());
        Web.openSettings();
        element("sharedSettings.numberOfRows").click();
        for (final @NotNull String typed : List.of("0", "-3", "2.5", "")) {
            element("numberOfRows.field").fill(typed);
            assertTrue(Web.refuses("numberOfRows.field"), typed);
        }
        element("numberOfRows.field").fill("12");
        assertFalse(Web.refuses("numberOfRows.field"));
        for (final @NotNull String sent : List.of("0", "-3", "many")) {
            final @NotNull APIResponse answer = page.request().post(Web.URL + "/number-of-rows", RequestOptions.create().setForm(FormData.create().set("numberOfRows", sent)));
            assertEquals(answer.status(), 200, sent);
            assertTrue(answer.text().contains(Words.of("ar", "users.invalidNumberOfRows")), sent);
        }
        Web.openSettings();
        assertThat(element("sharedSettings.numberOfRows.subtitle")).hasText(String.valueOf(People.NUMBER_OF_ROWS));
    }

    @Test(description = "My name holds the API's longest name and my mobile takes digits alone", testName = "6441b0ee-8d01-4211-a5dc-a8c9b9d0558b", priority = 6, groups = "Settings")
    public void myNameHoldsTheApisLongestNameAndMyMobileTakesDigitsAlone() {
        Web.page();
        Web.signIn(People.inAProject());
        Web.openSettings();
        element("sharedSettings.changeDetails").click();
        assertThat(element("myDetails.name")).hasAttribute("maxlength", Limits.of("personNameMaxLength"));
        assertThat(element("myDetails.mobile")).hasAttribute("maxlength", Limits.of("mobileMaxLength"));
        element("myDetails.mobile").fill("05-123");
        assertTrue(Web.refuses("myDetails.mobile"), "a dash");
        element("myDetails.mobile").fill("+966500000000");
        assertFalse(Web.refuses("myDetails.mobile"), "a plus and digits");
    }

    @Test(description = "A mobile another account holds is refused with its words", testName = "8c78ec46-34ec-4ab2-96a0-5cabffe705b8", priority = 7, groups = "Settings")
    public void aMobileAnotherAccountHoldsIsRefusedWithItsWords() {
        final @NotNull People.Person taken = People.inAProject();
        Web.page();
        Web.signIn(People.inAProject());
        Web.openSettings();
        element("sharedSettings.changeDetails").click();
        element("myDetails.mobile").fill(taken.mobile());
        element("myDetails.save").click();
        assertThat(element("myDetails.refusal")).hasText(Words.of("ar", "users.mobileTaken"));
    }

    @Test(description = "Registered projects stands gray in Settings for a project's manager, saying it needs approving projects", testName = "45c10aea-6678-462c-a85f-0c8741316304", priority = 8, groups = "Settings")
    public void registeredProjectsStandsGrayInSettingsForAProjectsManagerSayingItNeedsApprovingProjects() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.registered")).isDisabled();
        assertThat(element("sharedSettings.registered")).hasAttribute("title", Words.needs("approveProjects"));
    }

    @Test(description = "My email refuses an email another account holds with its words, and sends no code", testName = "e6b282c9-857e-4992-b504-165295a59583", priority = 9, groups = "UC-010")
    public void myEmailRefusesAnEmailAnotherAccountHoldsWithItsWordsAndSendsNoCode() {
        final @NotNull People.Person taken = People.inAProject();
        Web.page();
        Web.signIn(People.inAProject());
        Web.openSettings();
        element("sharedSettings.changeEmail").click();
        element("myEmail.email").fill(taken.email());
        element("myEmail.send").click();
        assertThat(element("myEmail.refusal")).hasText(Words.of("ar", "users.emailTaken"));
        assertThat(element("myEmail.email")).hasValue(taken.email());
        assertThat(element("myEmail.code")).hasCount(0);
    }

    @Test(description = "Gray text stands at 4.5 to 1 or more against what is behind it, in the light theme and the dark", testName = "30c64b04-83c6-44df-9b29-776355a31e0f",
            priority = 10, groups = "UC-010")
    public void grayTextStandsAtFourAndAHalfToOneOrMoreAgainstWhatIsBehindItInTheLightThemeAndTheDark() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        element("sharedSettings.theme.light").click();
        assertThat(page.locator("html")).hasAttribute("data-theme", "light");
        Web.openSettings();
        final double light = contrastOf("sharedSettings.registered");
        element("sharedSettings.theme.dark").click();
        assertThat(page.locator("html")).hasAttribute("data-theme", "dark");
        Web.openSettings();
        final double dark = contrastOf("sharedSettings.registered");
        element("sharedSettings.theme.system").click();

        assertTrue(light >= 4.5, "the light theme's gray text stands at " + light + " to 1");
        assertTrue(dark >= 4.5, "the dark theme's gray text stands at " + dark + " to 1");
    }

    @Test(description = "My email changed with the code sent is kept, and Settings shows it", testName = "3928b158-d110-46ed-a2dc-0654c3d2af6d", priority = 11, groups = "UC-010")
    public void myEmailChangedWithTheCodeSentIsKeptAndSettingsShowsIt() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        element("sharedSettings.changeEmail").click();
        final @NotNull String address = "new-" + kept.manager().email();
        final @NotNull String last = Emails.last();
        element("myEmail.email").fill(address);
        element("myEmail.send").click();
        element("myEmail.code").fill(Emails.codeIn(Emails.next(address, last)));
        element("myEmail.save").click();
        assertThat(element("sharedSettings.myEmail.subtitle")).hasText(address);
    }
}
