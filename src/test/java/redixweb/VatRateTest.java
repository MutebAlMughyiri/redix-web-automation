// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Admin;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** Settings' VAT rate on the web (redix-api #198): one rate per server, changed by whoever holds ChangeVatRate, each change a line under its field. */
public class VatRateTest {
    /** The rate every other test reads, which each test that changes it puts back (#198 R10). */
    private static final @NotNull String FIFTEEN = "15";

    /** The rate as Settings writes it under VAT rate: 15%. */
    private static @NotNull String percent(final @NotNull String rate) {
        return Words.of("ar", "vatRate.percent").replace("{0}", rate);
    }

    /** Sends rate as the VAT rate from page, past the browser's own check of the field (#198 R6). */
    private static @NotNull APIResponse send(final @NotNull Page page, final @NotNull String rate) {
        return page.request().post(Web.URL + "/vat-rate", RequestOptions.create().setForm(FormData.create().set("rate", rate)));
    }

    /** Opens Settings' VAT rate in the details panel. */
    private static void openVatRate() {
        Web.openSettings();
        element("sharedSettings.vatRate").click();
        assertThat(element("vatRate.rate")).isVisible();
    }

    @Test(description = "Whoever holds ChangeVatRate changes the rate in Settings, and its line under the field says from and to; the same rate again adds none",
            testName = "af90d636-4f67-4fd2-9dbd-50dd3f0b61ee", priority = 1, groups = "UC-070")
    public void whoeverHoldsChangeVatRateChangesTheRateAndItsLineSaysFromAndTo() {
        final @NotNull Page page = Web.page();
        Web.signIn(Admin.email());
        try {
            Web.openSettings();
            assertThat(element("sharedSettings.vatRate.subtitle")).hasText(percent(FIFTEEN));
            element("sharedSettings.vatRate").click();
            assertThat(element("vatRate.rate")).hasValue(FIFTEEN);
            assertThat(element("vatRate.rate.hint")).hasText(Words.of("ar", "vatRate.explain"));
            final int lines = element("vatRate.changes").locator("li").count();
            element("vatRate.rate").fill("16");
            element("vatRate.save").click();
            assertThat(element("vatRate.changes").locator("li")).hasCount(lines + 1);
            assertThat(element("vatRate.changes").locator("li").first()).containsText(Words.of("ar", "history.fromTo").replace("{0}", FIFTEEN).replace("{1}", "16"));
            assertThat(element("vatRate.rate")).hasValue("16");
            assertThat(element("sharedSettings.vatRate.subtitle")).hasText(percent("16"));
            element("vatRate.save").click();
            Web.idle();
            assertThat(element("vatRate.changes").locator("li")).hasCount(lines + 1);
        } finally {
            assertEquals(send(page, FIFTEEN).status(), 200);
        }
    }

    @Test(description = "A rate over 100, with three decimals, or no number is refused with its words, and the rate stays", testName = "4f488d93-9335-4047-a056-f350d3c2887c", priority = 2, groups = "UC-070")
    public void aRateOver100OrWithThreeDecimalsIsRefusedAndTheRateStays() {
        final @NotNull Page page = Web.page();
        Web.signIn(Admin.email());
        try {
            openVatRate();
            element("vatRate.rate").fill("150");
            element("vatRate.save").click();
            assertThat(element("vatRate.refusal")).hasText(Words.of("ar", "vatRate.invalidVatRate"));
            assertThat(element("vatRate.rate")).hasValue("150");
            element("vatRate.rate").fill("15.555");
            assertTrue(Web.refuses("vatRate.rate"));
            for (final @NotNull String typed : new String[] {"15.555", "abc", "-1"}) {
                assertTrue(send(page, typed).text().contains(Words.of("ar", "vatRate.invalidVatRate")), typed);
            }
            Web.page();
            Web.signIn(Admin.email());
            Web.openSettings();
            assertThat(element("sharedSettings.vatRate.subtitle")).hasText(percent(FIFTEEN));
        } finally {
            assertEquals(send(Web.current(), FIFTEEN).status(), 200);
        }
    }

    @Test(description = "Without ChangeVatRate the rate and its changes show, the field and Save gray saying which permission they need, and a rate sent is refused",
            testName = "3d6a1b87-6103-4155-abfa-7fa23c599e37", priority = 3, groups = "UC-070")
    public void withoutChangeVatRateTheRateAndItsChangesShowAndSaveIsGray() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.vatRate.subtitle")).hasText(percent(FIFTEEN));
        element("sharedSettings.vatRate").click();
        assertThat(element("vatRate.rate")).hasValue(FIFTEEN);
        assertThat(element("vatRate.rate")).isDisabled();
        assertThat(element("vatRate.save")).isDisabled();
        assertThat(element("vatRate.save")).hasAttribute("title", Words.needs("changeVatRate"));
        assertThat(element("vatRate.changes.label")).isVisible();
        assertTrue(send(page, "16").text().contains(Words.of("ar", "vatRate.refused")));
        Web.page();
        Web.signIn(kept.manager());
        Web.openSettings();
        assertThat(element("sharedSettings.vatRate.subtitle")).hasText(percent(FIFTEEN));
    }
}
