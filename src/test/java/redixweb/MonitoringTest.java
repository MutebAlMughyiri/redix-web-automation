// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Admin;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;

/** Shared settings › Monitoring on the web (redix-api #151): the server's Grafana, opened in a tab of its own by whoever holds SeeMonitoring. */
public class MonitoringTest {
    /** The Grafana the link opens where the instance names none, as the PC's dev and CI do: the machine's own (#151 D11). */
    private static final @NotNull String GRAFANA = "https://localhost:3000";

    @Test(description = "The admin opens Monitoring from Shared settings in a tab of its own", testName = "26f2cc1f-a0ab-4ea2-b445-7cf23e7dfe00", priority = 1, groups = "monitoring")
    public void theAdminOpensMonitoringInATabOfItsOwn() {
        Web.page();
        Web.signIn(Admin.email());
        Web.openSettings();
        final @NotNull Locator monitoring = element("sharedSettings.monitoring");
        assertEquals(monitoring.evaluate("link => link.tagName"), "A");
        assertThat(monitoring).hasText(Words.of("ar", "sharedSettings.monitoring"));
        assertThat(monitoring).hasAttribute("href", GRAFANA);
        assertThat(monitoring).hasAttribute("target", "_blank");
        assertThat(monitoring).hasAttribute("rel", "noopener");
    }

    @Test(description = "A member without SeeMonitoring sees Monitoring gray, saying which permission it needs", testName = "ec9392d6-5c57-4412-aab2-10f722743fba", priority = 2, groups = "monitoring")
    public void aMemberWithoutSeeMonitoringSeesItGrayWithItsReason() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        final @NotNull Locator monitoring = element("sharedSettings.monitoring");
        assertEquals(monitoring.evaluate("name => name.tagName"), "SPAN");
        assertThat(monitoring).hasText(Words.of("ar", "sharedSettings.monitoring"));
        assertThat(monitoring).hasAttribute("aria-disabled", "true");
        assertThat(monitoring).hasAttribute("title", Words.needs("seeMonitoring"));
    }
}
