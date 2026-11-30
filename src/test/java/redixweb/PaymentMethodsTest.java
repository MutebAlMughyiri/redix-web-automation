// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Payment methods (redix-api #174, UC-014), on a new manager's project made through the API. */
public class PaymentMethodsTest {
    /** Payment methods of kept's project, signed in as its manager. */
    private static @NotNull Page onPaymentMethods(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        Web.openItem("paymentMethods");
        assertThat(element("paymentMethods.title")).isVisible();
        return page;
    }

    /** Adds the method named name through New payment method, paying from every active account; its panel shows it. */
    private static void newMethod(final @NotNull String name) {
        element("paymentMethods.add").click();
        element("paymentMethod.name").fill(name);
        element("paymentMethod.save").click();
        assertThat(element("paymentMethod.title")).hasText(name);
    }

    /** The row of the method named name. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='paymentMethods.row.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    @Test(description = "New payment method, Rename, Disable and Enable, as the app's dialog and menu", testName = "6d3f9b2a-7e1c-4a8d-b5f4-0c2e8a6d9b13", priority = 1)
    public void newPaymentMethodRenameDisableAndEnableAsTheAppsDialogAndMenu() {
        final @NotNull Page page = onPaymentMethods(Ledger.withEntries(List.of(), List.of()));
        newMethod("Transfer");
        assertThat(element("paymentMethod.paysFrom")).containsText(Words.of("ar", "paymentMethods.paysFrom"));
        panelAction("paymentMethod", "paymentMethods.rename").click();
        element("paymentMethod.name").fill("Bank transfer");
        element("paymentMethod.save").click();
        assertThat(element("paymentMethod.title")).hasText("Bank transfer");
        panelAction("paymentMethod", "paymentMethods.disable").click();
        assertThat(element("paymentMethod.disabled")).hasText(Words.of("ar", "paymentMethods.disabled"));
        assertThat(row(page, "Bank transfer")).containsText(Words.of("ar", "paymentMethods.disabled"));
        panelAction("paymentMethod", "paymentMethods.enable").click();
        assertThat(panelAction("paymentMethod", "paymentMethods.disable")).isVisible();
    }

    @Test(description = "A payment method's Delete is asked first, and one an expense used is refused", testName = "a1c7e4f9-3b6d-4c2a-8e5b-9f0d2a7c4e68", priority = 2)
    public void aPaymentMethodsDeleteIsAskedFirstAndOneAnExpenseUsedIsRefused() {
        final @NotNull Page page = onPaymentMethods(Ledger.withEntries(List.of(100), List.of()));
        final @NotNull Locator used = page.locator("tr[id^='paymentMethods.row.']").first();
        newMethod("Cheque");
        row(page, "Cheque").click();
        assertThat(element("paymentMethod.title")).hasText("Cheque");
        panelAction("paymentMethod", "paymentMethods.delete").click();
        assertThat(element("paymentMethod.deleteQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("paymentMethod.deleteConfirm").click();
        assertThat(row(page, "Cheque")).isHidden();
        used.click();
        panelAction("paymentMethod", "paymentMethods.delete").click();
        element("paymentMethod.deleteConfirm").click();
        assertThat(element("paymentMethod.refusal")).hasText(Words.of("ar", "paymentMethods.paymentMethodUsed"));
    }

    @Test(description = "A payment method's name is required and holds the API's longest name", testName = "dec36daf-4140-4a16-8bf0-1476d856a44f", priority = 3)
    public void aPaymentMethodsNameIsRequiredAndHoldsTheApisLongestName() {
        onPaymentMethods(Ledger.withEntries(List.of(), List.of()));
        element("paymentMethods.add").click();
        assertThat(element("paymentMethod.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("paymentMethod.name"), "an empty name");
        element("paymentMethod.name").fill("Transfer");
        assertFalse(Web.refuses("paymentMethod.name"), "a name");
    }

    @Test(description = "A payment method left paying from no account is refused with its words", testName = "5d5e765f-87b4-4abf-872b-6ad9c2567be8", priority = 4)
    public void aPaymentMethodLeftPayingFromNoAccountIsRefusedWithItsWords() {
        final @NotNull Page page = onPaymentMethods(Ledger.withEntries(List.of(), List.of()));
        newMethod("Transfer");
        panelAction("paymentMethod", "paymentMethods.rename").click();
        final @NotNull Locator ticks = page.locator("[id^='paymentMethods.accountTick.'][id$='.input']");
        assertThat(ticks).hasCount(1);
        for (final @NotNull Locator tick : ticks.all()) {
            tick.uncheck();
        }
        element("paymentMethod.save").click();
        assertThat(element("paymentMethod.refusal")).hasText(Words.of("ar", "paymentMethods.paysFromNothing"));
    }

    @Test(description = "A payment method's accounts are the project's own and no other", testName = "b3b4218e-e29a-4bd3-87e5-08a0d4518de0", priority = 5)
    public void aPaymentMethodsAccountsAreTheProjectsOwnAndNoOther() {
        final @NotNull Page page = onPaymentMethods(Ledger.withEntries(List.of(), List.of()));
        newMethod("Transfer");
        panelAction("paymentMethod", "paymentMethods.rename").click();
        assertThat(page.locator("[id^='paymentMethods.accountTick.'][id$='.input']")).hasCount(1);
    }
}
