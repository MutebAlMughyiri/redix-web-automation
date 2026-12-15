// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;

/** The line under the web's sign-in naming the stores REDIX's app is meant for (redix-api #162, UC-002), on dev, whose run names a made-up Google Play listing and leaves the App Store and AppGallery empty. */
public class AppInTheStoresTest {
    /** The Google Play listing dev's run names (redix-api ci/dev-server.sh, .night/dev/dev-api.ps1). */
    private static final @NotNull String GOOGLE_PLAY = "https://play.google.com/store/apps/details?id=redix.made.up";

    @Test(description = "The sign-in names the App Store, Google Play and AppGallery, and a store whose listing is set opens it in a new tab", testName = "651e3f14-5522-4b84-adfd-802ce1d56f89",
            priority = 1, groups = "UC-002")
    public void theSignInNamesTheThreeStoresAndASetLinkOpensItsStore() {
        Web.page("en");
        assertThat(element("signIn.stores")).hasText(Words.of("en", "signIn.stores") + " App Store · Google Play · AppGallery");
        final @NotNull Locator googlePlay = element("stores.googlePlay");
        assertEquals(googlePlay.evaluate("store => store.tagName"), "A");
        assertThat(googlePlay).hasAttribute("href", GOOGLE_PLAY);
        assertThat(googlePlay).hasAttribute("target", "_blank");
        assertThat(googlePlay).hasAttribute("rel", "noopener");
    }

    @Test(description = "A store with no listing stands gray, no link, saying REDIX is not in it yet; its name is the store's own, also in Arabic", testName = "8af5b0ea-1df5-4939-80be-76c095c17e4f",
            priority = 2, groups = "UC-002")
    public void aStoreWithNoLinkStandsGrayAndSaysWhy() {
        Web.page();
        for (final @NotNull String store : List.of("appStore", "appGallery")) {
            final @NotNull Locator name = element("stores." + store);
            assertEquals(name.evaluate("store => store.tagName"), "SPAN", store);
            assertThat(name).hasAttribute("aria-disabled", "true");
            assertThat(name).hasAttribute("title", Words.of("ar", "stores.notYet"));
            assertThat(name).hasClass("parked");
        }
        assertThat(element("stores.appStore")).hasText("App Store");
        assertThat(element("stores.appGallery")).hasText("AppGallery");
    }

    @Test(description = "On a window 360 pixels wide the stores' line wraps inside the card and the page does not scroll sideways", testName = "20c56ca0-160c-465f-8417-bdbb44d63f9a",
            priority = 3, groups = "UC-002")
    public void onANarrowWindowTheLineWrapsAndThePageDoesNotScroll() {
        final @NotNull Page page = Web.page("en");
        page.setViewportSize(360, 700);
        assertThat(element("signIn.stores")).isVisible();
        assertThat(element("stores.appGallery")).isInViewport();
        assertEquals(page.evaluate("() => document.documentElement.scrollWidth <= window.innerWidth"), true, "the page scrolls sideways");
    }
}
