// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.ColorScheme;
import com.microsoft.playwright.options.WaitForSelectorState;
import com.microsoft.playwright.Playwright;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * The REDIX web every case opens (redix-api #161): its address, one Chrome for each thread the run's classes share out (the owner, 31 Dec 2026),
 * and a fresh page per case holding no cookie of another's.
 * Elements are found by their id, which getByTestId reads here: the app's key names where the app has the same element (signIn.login), the
 * web's own otherwise (web.fold).
 */
public final class Web {
    /** The web's address: REDIX_WEB_URL, or the Dev server's web on this machine, never qa. */
    public static final @NotNull String URL = System.getenv().getOrDefault("REDIX_WEB_URL", "http://127.0.0.1:5020");

    /** The theme every case's browser asks for, REDIX_WEB_THEME, light or dark: the web follows it until Settings chooses one, so the suite runs in both (redix-api #158). */
    private static final @NotNull ColorScheme THEME = ColorScheme.valueOf(System.getenv().getOrDefault("REDIX_WEB_THEME", "light").toUpperCase(Locale.ROOT));

    /** The window a case opens, a laptop's: wide enough for the side menu, the content and a panel. */
    public static final int WIDTH = 1366, HEIGHT = 700;

    /** A phone's screen and its Chrome's User-Agent, which says "Mobile" as every phone browser's does (redix-api #176 R4). */
    private static final int PHONE_WIDTH = 412, PHONE_HEIGHT = 915;
    private static final @NotNull String PHONE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    /** Every thread's Chrome, which the run's end closes. */
    private static final @NotNull List<Chrome> EVERY = new CopyOnWriteArrayList<>();

    /** The running thread's own Chrome: Playwright for Java drives a browser only from the thread that started it, so classes run side by side each drive their own. */
    private static final @NotNull ThreadLocal<Chrome> OWN = ThreadLocal.withInitial(() -> {
        final @NotNull Chrome chrome = new Chrome();
        EVERY.add(chrome);
        return chrome;
    });

    /** A thread's Chrome and the page its running case opened. */
    private static final class Chrome {
        private final @NotNull Playwright playwright = Playwright.create(new Playwright.CreateOptions().setEnv(driverEnvironment()));
        private final @NotNull Browser browser = launched(playwright);
        private @NotNull BrowserContext context = browser.newContext();
        private @NotNull Page page = context.newPage();
    }

    private Web() {
    }

    /** A fresh page on the web, in Arabic as the browser asks, at the web's first page. */
    public static @NotNull Page page() {
        return page("ar");
    }

    /** A fresh page on the web, the browser asking for language, "ar" or "en", at the web's first page. */
    public static @NotNull Page page(final @NotNull String language) {
        return opened(new Browser.NewContextOptions().setBaseURL(URL).setLocale(language).setViewportSize(WIDTH, HEIGHT));
    }

    /** A fresh page on the web as a phone's Chrome opens it, in Arabic, at the web's first page: a phone's User-Agent, screen and touch (redix-api #176 R10). */
    public static @NotNull Page phone() {
        return opened(new Browser.NewContextOptions().setBaseURL(URL).setLocale("ar").setViewportSize(PHONE_WIDTH, PHONE_HEIGHT).setIsMobile(true)
                .setHasTouch(true).setUserAgent(PHONE_USER_AGENT));
    }

    private static @NotNull Page opened(final @NotNull Browser.NewContextOptions options) {
        final @NotNull Chrome own = OWN.get();
        own.context.close();
        own.context = own.browser.newContext(options.setColorScheme(THEME));
        own.page = own.context.newPage();
        own.page.navigate("/");
        return own.page;
    }

    /** The page the running case opened. */
    public static @NotNull Page current() {
        return OWN.get().page;
    }

    /** The value of the cookie called name the running case's browser keeps, one its page's script cannot read too; "" when it keeps none. */
    public static @NotNull String cookie(final @NotNull String name) {
        return OWN.get().context.cookies().stream().filter(kept -> kept.name.equals(name)).map(kept -> kept.value).findFirst().orElse("");
    }

    /** The element of the running case's page whose id is id. */
    public static @NotNull Locator element(final @NotNull String id) {
        return current().getByTestId(id);
    }

    /** The words of name as a pattern matching them alone: the browser runs a locator's pattern and knows no \Q...\E, so each sign is escaped. */
    public static @NotNull String literal(final @NotNull String name) {
        return name.replaceAll("[\\\\^$.|?*+()\\[\\]{}]", "\\\\$0");
    }

    /**
     * Whether the browser itself refuses the value of the field whose id is id: it breaks the field's own rule, its maxlength, required, pattern,
     * min or max, so the form holding it is not sent (redix-api #107 D8). Each such rule is the API's, so the person learns it before the API answers.
     */
    public static boolean refuses(final @NotNull String id) {
        return !(Boolean) element(id).evaluate("field => field.checkValidity()");
    }

    /** Signs person in through the sign-in form, as signIn does their email. */
    public static void signIn(final @NotNull People.Person person) {
        signIn(person.email());
    }

    /** Signs email in through the sign-in form, with the code mailed to it, and waits for the shell's side menu to open to its width. */
    public static void signIn(final @NotNull String email) {
        element("signIn.code").fill(codeAskedFor(email, email));
        element("signIn.submit").click();
        assertThat(element("web.sideMenu")).isVisible();
        sideMenuSettled(false);
        Report.step("Sign in as " + email);
    }

    /**
     * Asks for the code of login through the sign-in form, and answers the one mailed to email, once the code's field waits for it with the focus:
     * the focus is checked after the API's answer is drawn, which on a busy server comes later than the check would wait (findings row 676).
     */
    public static @NotNull String codeAskedFor(final @NotNull String login, final @NotNull String email) {
        final @NotNull String last = Emails.last();
        element("signIn.login").fill(login);
        current().waitForResponse(answer -> answer.url().endsWith("/sign-in"), () -> element("signIn.sendCode").click());
        idle();
        assertThat(element("signIn.code")).isFocused();
        return Emails.codeIn(Emails.next(email, last));
    }

    /** The home of kept's project, signed in as person on a fresh page in language. */
    private static @NotNull Page atHome(final @NotNull Ledger.Kept kept, final @NotNull People.Person person, final @NotNull String language) {
        final @NotNull Page page = page(language);
        signIn(person);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Report.step("At the project's home, in " + language);
        return page;
    }

    /** The home of kept's project, signed in as its manager, in language. */
    public static @NotNull Page atHome(final @NotNull Ledger.Kept kept, final @NotNull String language) {
        return atHome(kept, kept.manager(), language);
    }

    /** The home of kept's project, signed in as its manager. */
    public static @NotNull Page atHome(final @NotNull Ledger.Kept kept) {
        return atHome(kept, "ar");
    }

    /** The home of kept's project, signed in as person on a fresh page. */
    public static @NotNull Page atHome(final @NotNull Ledger.Kept kept, final @NotNull People.Person person) {
        return atHome(kept, person, "ar");
    }

    /** The page of kept's project the side menu's item opens, signed in as its manager, once its title, item's own, shows. */
    public static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull String item) {
        final @NotNull Page page = atHome(kept);
        openItem(item);
        assertThat(element(item + ".title")).isVisible();
        return page;
    }

    /** The page of kept's project the side menu's item opens, signed in as person on a fresh page, once its title, item's own, shows. */
    public static @NotNull Page on(final @NotNull Ledger.Kept kept, final @NotNull People.Person person, final @NotNull String item) {
        final @NotNull Page page = atHome(kept, person);
        openItem(item);
        assertThat(element(item + ".title")).isVisible();
        return page;
    }

    /**
     * Opens the side menu's item called name, opening More first when the item is folded under it and More is closed (redix-api findings row 307).
     */
    public static void openItem(final @NotNull String name) {
        final @NotNull Locator more = element("web.more");
        if (more.getByTestId("web.item." + name).count() > 0 && more.getAttribute("open") == null) {
            element("web.more.toggle").click();
        }
        element("web.item." + name).click();
        Report.step("Open " + name);
    }

    /**
     * The action whose id is id in the ⋮ menu of the details panel whose ids start with panel, once the panel holding it is drawn, the menu opened
     * first when it is closed: a record's actions stand in its panel head's menu, none under its details (the owner, 24 Nov 2026).
     */
    public static @NotNull Locator panelAction(final @NotNull String panel, final @NotNull String id) {
        idle();
        final @NotNull Locator action = element(id);
        action.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED));
        if (!action.isVisible()) {
            element(panel + ".actions").click();
        }
        Report.step("Find " + id + " in the menu of " + panel);
        return action;
    }

    /** Waits until htmx has no request, swap or settle under way on the page in front, so the next step acts on what an answer drew and not on the
     *  rows it is about to replace: an answer that has arrived may not be on the page yet. */
    public static void idle() {
        current().waitForFunction("() => !document.querySelector('.htmx-request, .htmx-swapping, .htmx-settling')");
    }

    /** Draws the page in front again in a window shorter than a page of rows, so the mark under its list is out of view until the case scrolls to it. */
    public static void inAShortWindow() {
        current().setViewportSize(WIDTH, 400);
        current().reload();
        idle();
    }

    /** Scrolls to the mark under list, which asks its next page as it comes into view, and waits until that page is under the rows (redix-api #235 R5). */
    public static void scrollToTheNextPageOf(final @NotNull String list) {
        idle();
        current().waitForResponse(answer -> answer.url().contains("/next/" + list + "?"), () -> element(list + ".next").scrollIntoViewIfNeeded());
        idle();
        Report.step("Scroll to the end of " + list);
    }

    /** Opens the search of the page whose ids start with page, folded until asked for, and waits for its field (redix-api #180). */
    public static void openSearch(final @NotNull String page) {
        element(page + ".searchToggle").click();
        assertThat(element(page + ".search")).isFocused();
        Report.step("Open the search of " + page);
    }

    /** Opens My account in the status bar and hovers Settings, so its list stands open beside the menu (redix-api findings row 321). */
    public static void openSettings() {
        element("web.account").click();
        element("web.sharedSettings").hover();
        assertThat(element("web.settingsMenu")).isVisible();
        Report.step("Open Settings");
    }

    /** Opens My account in the status bar and chooses the item whose id is id: My history or Sign out (redix-api findings row 306). */
    public static void openAccount(final @NotNull String id) {
        element("web.account").click();
        element(id).click();
        Report.step("Choose " + id + " in My account");
    }

    /**
     * Waits until the side menu has finished moving: folded to nothing, or open to the width the shell holds. The shell moves it over 260 ms, on
     * signing in, folding and unfolding, so a case measuring it waits for the move to end.
     */
    public static void sideMenuSettled(final boolean folded) {
        current().waitForFunction("folded => { const width = document.getElementById('web.sideMenu').getBoundingClientRect().width;"
                + " return folded ? width <= 1 : Math.round(width) === parseInt(document.getElementById('web.shell').style.getPropertyValue('--side-w')) }", folded);
    }

    /** Closes the running case's page and its cookies. */
    static void close() {
        OWN.get().context.close();
    }

    /** Closes every thread's browser at the run's end, once no case is running. */
    static void quit() {
        for (final @NotNull Chrome chrome : EVERY) {
            chrome.browser.close();
            chrome.playwright.close();
        }
    }

    private static @NotNull Browser launched(final @NotNull Playwright playwright) {
        playwright.selectors().setTestIdAttribute("id");
        return playwright.chromium().launch(new BrowserType.LaunchOptions().setChannel("chrome")
                .setHeadless(!"false".equals(System.getenv().getOrDefault("REDIX_HEADLESS", "true"))));
    }

    /** The driver's environment: this process's, with no browser of Playwright's own to download, since the run drives the installed Chrome. */
    private static @NotNull Map<String, String> driverEnvironment() {
        final @NotNull Map<String, String> environment = new HashMap<>(System.getenv());
        environment.put("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1");
        return environment;
    }
}
