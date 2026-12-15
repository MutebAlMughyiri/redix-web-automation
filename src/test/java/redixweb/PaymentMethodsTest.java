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
import java.util.UUID;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Payment methods (redix-api #174, UC-014), on a new manager's project made through the API. */
public class PaymentMethodsTest {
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

    @Test(description = "New payment method, Rename, Disable and Enable, as the app's dialog and menu", testName = "6d3f9b2a-7e1c-4a8d-b5f4-0c2e8a6d9b13", priority = 1, groups = "UC-014")
    public void newPaymentMethodRenameDisableAndEnableAsTheAppsDialogAndMenu() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "paymentMethods");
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

    @Test(description = "A payment method's Delete is asked first, and one an expense used is refused", testName = "a1c7e4f9-3b6d-4c2a-8e5b-9f0d2a7c4e68", priority = 2, groups = "UC-014")
    public void aPaymentMethodsDeleteIsAskedFirstAndOneAnExpenseUsedIsRefused() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "paymentMethods");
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

    @Test(description = "A payment method's name is required and holds the API's longest name", testName = "dec36daf-4140-4a16-8bf0-1476d856a44f", priority = 3, groups = "UC-012")
    public void aPaymentMethodsNameIsRequiredAndHoldsTheApisLongestName() {
        Web.on(Ledger.withNoEntries(), "paymentMethods");
        element("paymentMethods.add").click();
        assertThat(element("paymentMethod.name")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("paymentMethod.name"), "an empty name");
        element("paymentMethod.name").fill("Transfer");
        assertFalse(Web.refuses("paymentMethod.name"), "a name");
    }

    @Test(description = "A payment method left paying from no account is refused with its words", testName = "5d5e765f-87b4-4abf-872b-6ad9c2567be8", priority = 4, groups = "UC-012")
    public void aPaymentMethodLeftPayingFromNoAccountIsRefusedWithItsWords() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "paymentMethods");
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

    @Test(description = "A payment method's accounts are the project's own and no other", testName = "b3b4218e-e29a-4bd3-87e5-08a0d4518de0", priority = 5, groups = "UC-012")
    public void aPaymentMethodsAccountsAreTheProjectsOwnAndNoOther() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "paymentMethods");
        newMethod("Transfer");
        panelAction("paymentMethod", "paymentMethods.rename").click();
        assertThat(page.locator("[id^='paymentMethods.accountTick.'][id$='.input']")).hasCount(1);
    }

    @Test(description = "A payment method the project does not hold, an action there is none of, and New payment method without its permission are refused by their addresses",
            testName = "b37c7779-8f0b-4627-b31d-b2103a034d11", priority = 6, groups = "UC-012")
    public void aPaymentMethodTheProjectDoesNotHoldAnActionThereIsNoneOfAndNewPaymentMethodWithoutItsPermissionAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull Page managers = Web.on(kept, "paymentMethods");
        assertEquals(managers.request().get(Web.URL + "/details/payment-method/" + elsewhere).status(), 404);
        assertEquals(managers.request().post(Web.URL + "/payment-method/" + elsewhere + "/disable").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/payment-method/new/rename").status(), 404);
        final @NotNull Page reader = Web.on(kept, People.in(kept, "seePaymentMethods"), "paymentMethods");
        assertEquals(reader.request().get(Web.URL + "/details/payment-method/new").status(), 404);
        assertEquals(reader.request().post(Web.URL + "/payment-method/new/add").status(), 403);
    }
}
