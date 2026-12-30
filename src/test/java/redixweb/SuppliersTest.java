// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import redix.support.Limits;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;
import java.util.UUID;
import java.util.Set;
import java.util.HashSet;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertEquals;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Suppliers and a supplier in the details panel (redix-api #170, UC-017), on a new manager's project made through the API. */
public class SuppliersTest {
    /** The row of the supplier named name. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String name) {
        return page.locator("[id^='suppliers.row.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    @Test(description = "Suppliers lists the general cash supplier, and New supplier adds one with its VAT number", testName = "9fef25bd-7fbe-43b0-bcb4-6b05932c2173", priority = 1, groups = "UC-017")
    public void suppliersListsTheGeneralCashSupplierAndNewSupplierAddsOneWithItsVatNumber() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "suppliers");
        assertThat(row(page, "مورد نقدي عام")).isVisible();
        element("suppliers.add").click();
        element("suppliers.supplierName").fill("Supplier B");
        element("suppliers.vatNumber").fill("300123");
        element("supplier.save").click();
        assertThat(element("supplier.title")).hasText("Supplier B");
        assertThat(row(page, "Supplier B")).containsText("300123");
    }

    @Test(description = "A supplier disabled from its panel stays in Suppliers, said disabled, and Enable brings it back", testName = "c103f30c-fc58-44bc-b8b7-8643b9791acc", priority = 2, groups = "UC-017")
    public void aSupplierDisabledFromItsPanelStaysInSuppliersSaidDisabledAndEnableBringsItBack() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addSupplier(kept, "Cement Co");
        final @NotNull Page page = Web.on(kept, "suppliers");
        row(page, "Cement Co").click();
        assertThat(element("supplier.title")).hasText("Cement Co");
        panelAction("supplier", "suppliers.disable").click();
        assertThat(row(page, "Cement Co")).containsText(Words.of("ar", "suppliers.disabled"));
        panelAction("supplier", "suppliers.enable").click();
        assertThat(panelAction("supplier", "suppliers.disable")).isVisible();
    }

    @Test(description = "A supplier's name is required and holds the API's longest name", testName = "b72d23c5-1e20-48ab-8d82-16c51aec3857", priority = 3, groups = "UC-017")
    public void aSuppliersNameIsRequiredAndHoldsTheApisLongestName() {
        Web.on(Ledger.withNoEntries(), "suppliers");
        element("suppliers.add").click();
        assertThat(element("suppliers.supplierName")).hasAttribute("maxlength", Limits.of("nameMaxLength"));
        assertTrue(Web.refuses("suppliers.supplierName"), "an empty name");
        element("supplier.save").click();
        assertThat(element("suppliers.supplierName")).isVisible();
        element("suppliers.supplierName").fill("Supplier B");
        assertFalse(Web.refuses("suppliers.supplierName"), "a name");
    }

    @Test(description = "A VAT number takes only digits up to the API's length", testName = "933cbd81-ee9b-40a5-98ef-272703db3214", priority = 4, groups = "UC-017")
    public void aVatNumberTakesOnlyDigitsUpToTheApisLength() {
        Web.on(Ledger.withNoEntries(), "suppliers");
        element("suppliers.add").click();
        assertThat(element("suppliers.vatNumber")).hasAttribute("maxlength", Limits.of("vatNumberMaxLength"));
        element("suppliers.supplierName").fill("Supplier B");
        element("suppliers.vatNumber").fill("30012A");
        assertTrue(Web.refuses("suppliers.vatNumber"), "a letter in the number");
        element("supplier.save").click();
        assertThat(element("suppliers.vatNumber")).isVisible();
        element("suppliers.vatNumber").fill("٣٠٠١٢٣");
        assertFalse(Web.refuses("suppliers.vatNumber"), "Arabic digits");
    }

    @Test(description = "A supplier's mobile takes digits after one plus at most up to the API's length", testName = "c48d2f1e-0377-415a-bb91-65a82b9be4da", priority = 5, groups = "UC-017")
    public void aSuppliersMobileTakesDigitsAfterOnePlusAtMostUpToTheApisLength() {
        Web.on(Ledger.withNoEntries(), "suppliers");
        element("suppliers.add").click();
        assertThat(element("suppliers.mobile")).hasAttribute("maxlength", Limits.of("mobileMaxLength"));
        element("suppliers.mobile").fill("05-123");
        assertTrue(Web.refuses("suppliers.mobile"), "a dash in the mobile");
        element("suppliers.mobile").fill("+966500000000");
        assertFalse(Web.refuses("suppliers.mobile"), "a plus and digits");
    }

    @Test(description = "Edit changes a supplier's name from its panel, and a name left blank is refused with its words", testName = "6b25f75d-eff9-4db9-9333-1fe7e9665c90", priority = 6,
            groups = "UC-017")
    public void editChangesASuppliersNameFromItsPanelAndANameLeftBlankIsRefusedWithItsWords() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addSupplier(kept, "Cement Co");
        final @NotNull Page page = Web.on(kept, "suppliers");
        row(page, "Cement Co").click();
        panelAction("supplier", "suppliers.edit").click();
        assertThat(element("suppliers.supplierName")).hasValue("Cement Co");
        element("suppliers.supplierName").fill("Cement Company");
        element("supplier.save").click();
        assertThat(element("supplier.title")).hasText("Cement Company");
        final @NotNull String supplier = row(page, "Cement Company").getAttribute("id").substring("suppliers.row.".length());
        final @NotNull String refused = page.request().post(Web.URL + "/supplier/" + supplier + "/edit", RequestOptions.create().setForm(FormData.create().set("name", "")))
                .text();
        assertTrue(refused.contains(Words.of("ar", "suppliers.invalidName")), refused);
        assertThat(row(Web.on(kept, "suppliers"), "Cement Company")).isVisible();
    }

    @Test(description = "A supplier added by someone who may not approve suppliers is said waiting for approval", testName = "b9e17e45-0762-47af-b8ab-b5506449f707", priority = 7, groups = "UC-017")
    public void aSupplierAddedBySomeoneWhoMayNotApproveSuppliersIsSaidWaitingForApproval() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, People.in(kept, "addSupplier"), "suppliers");
        element("suppliers.add").click();
        element("suppliers.supplierName").fill("Steel Co");
        element("supplier.save").click();
        assertThat(row(page, "Steel Co")).containsText(Words.of("ar", "suppliers.pendingApproval"));
    }

    @Test(description = "A supplier the project does not hold, an action there is none of, New supplier without its permission and an action without its permission are refused by their addresses",
            testName = "798704d0-1d41-4347-9c04-1633845fb7c7", priority = 8, groups = "UC-017")
    public void aSupplierTheProjectDoesNotHoldAnUnknownActionNewSupplierWithoutItsPermissionAndAnActionWithoutItsPermissionAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addSupplier(kept, "Cement Co");
        final @NotNull Page managers = Web.on(kept, "suppliers");
        final @NotNull String supplier = row(managers, "Cement Co").getAttribute("id").substring("suppliers.row.".length());
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        assertEquals(managers.request().get(Web.URL + "/details/supplier/" + elsewhere).status(), 404);
        assertEquals(managers.request().post(Web.URL + "/supplier/" + elsewhere + "/disable").status(), 404);
        assertEquals(managers.request().post(Web.URL + "/supplier/" + supplier + "/archive").status(), 404);
        final @NotNull Page member = Web.on(kept, People.in(kept), "suppliers");
        assertEquals(member.request().get(Web.URL + "/details/supplier/new").status(), 404);
        assertEquals(member.request().post(Web.URL + "/supplier/" + supplier + "/disable").status(), 403);
        assertThat(row(Web.on(kept, "suppliers"), "Cement Co")).not().containsText(Words.of("ar", "suppliers.disabled"));
    }

    @Test(description = "Findings row 694: a supplier added by someone who may add but not see suppliers carries no list beside the answer", testName = "1421f192-77a6-431d-a686-2561f525567f", priority = 9,
            groups = "UC-017")
    public void aSupplierAddedBySomeoneWhoMayAddButNotSeeSuppliersCarriesNoListBesideTheAnswer() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page adder = Web.atHome(kept, People.bare(kept, "addSupplier"));
        final @NotNull String added = adder.request().post(Web.URL + "/supplier", RequestOptions.create().setForm(FormData.create().set("name", "Steel Co"))).text();
        assertTrue(added.contains("Steel Co") && !added.contains("id=\"web.content\""), added);

        final @NotNull Page seer = Web.atHome(kept, People.in(kept, "addSupplier"));
        final @NotNull String shown = seer.request().post(Web.URL + "/supplier", RequestOptions.create().setForm(FormData.create().set("name", "Cement Co"))).text();
        assertTrue(shown.contains("id=\"web.content\""), shown);
    }

    @Test(description = "Scrolling to the end of Suppliers adds the suppliers after the last one shown, and the mark goes once none is left",
            testName = "ab495dcd-1567-40a8-879e-0e17221f49cf", priority = 10, groups = "UC-017")
    public void scrollingToTheEndOfSuppliersAddsTheSuppliersAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Set<String> names = new HashSet<>(Set.of("مورد نقدي عام"));
        for (int number = 1; number <= People.NUMBER_OF_ROWS; number++) {
            Ledger.addSupplier(kept, "Supplier " + number);
            names.add("Supplier " + number);
        }
        final @NotNull Page page = Web.on(kept, "suppliers");
        Web.inAShortWindow();
        assertThat(page.locator("tr[id^='suppliers.row.']")).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("suppliers");
        assertThat(page.locator("tr[id^='suppliers.row.']")).hasCount(names.size());
        assertEquals(Set.copyOf(page.locator("[id^='suppliers.name.']").allInnerTexts()), names);
        assertThat(element("suppliers.next")).hasCount(0);
    }
}
