// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import static io.restassured.RestAssured.given;
import java.util.Map;
import redix.support.Api;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SelectOption;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static redix.support.Ledger.entriesOf;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;

/** The web's Change of an entry and its actions in the details panel (redix-api #166, UC-033), on a new manager's project of entries made through the API. */
public class ChangeEntryTest {
    @Test(description = "Change fills the form with a waiting entry, and saving changes its amount", testName = "642a5dde-a0f4-4855-8ca9-a75a979363c3", priority = 8, groups = "UC-033")
    public void changeFillsTheFormWithAWaitingEntryAndSavingChangesItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.title")).hasText(Words.of("ar", "entries.edit"));
        assertThat(element("addEntry.amount")).hasValue("300");
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("350.00");
    }

    @Test(description = "Change saved twice from one form saves both times, the form carrying the entry's new last change after each save (the owner, 28 Dec 2026)",
            testName = "01ae3ddc-334b-4ddd-b457-28bff4421e89", priority = 8, groups = "UC-033")
    public void changeSavedTwiceFromOneFormSavesBothTimes() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.change").click();
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        element("addEntry.amount").fill("375");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("375.00");
    }

    @Test(description = "Change saved from a form opened before the entry changed since says so and changes nothing (the owner, 28 Dec 2026)",
            testName = "124087d9-44f5-4b6b-bd89-8733c1a26e2b", priority = 8, groups = "UC-033")
    public void changeSavedFromAFormOpenedBeforeTheEntryChangedSinceSaysSoAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(300));
        final @NotNull String entryId = kept.entryIds().get(0);
        Web.on(kept, "entries");
        element("entries.row." + entryId).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.amount")).hasValue("300");
        Ledger.changeAmount(kept, entryId, 320);
        element("addEntry.amount").fill("350");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.entryChangedSince"));
        Assert.assertEquals(Ledger.entryOf(kept, entryId).getDouble("entry.amount"), 320.0);
    }

    @Test(description = "Change keeps the entry's supplier, though it is not among the twenty suppliers Add entry offers", testName = "723605a9-a7aa-4464-8fdf-9c47e73313d0", priority = 32, groups = "UC-033")
    public void changeKeepsTheEntrysSupplierThoughItIsNotAmongTheTwentySuppliersAddEntryOffers() {
        final @NotNull List<String> names = new ArrayList<>();
        for (int k = 1; k <= 20; k++) {
            names.add(String.format("Alpha %02d", k));
        }
        names.add("Zulu Co");
        final @NotNull Ledger.Kept kept = Ledger.withEntriesNaming(names);
        final @NotNull String zulu = kept.entryIds().get(20);
        Web.on(kept, "entries");
        element("entries.row." + zulu).click();
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.supplier").locator("option[selected]")).hasText("Zulu Co");
        element("addEntry.amount").fill("150");
        element("addEntry.send").click();
        assertThat(element("addEntry.message")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.amount")).hasText("150.00");
        assertThat(element("entry.supplier")).hasText("Zulu Co");
    }

    @Test(description = "Edit description changes an approved entrys description alone and the entry stays approved", testName = "febaf7f6-0927-4360-b156-7e4f226f6f48", priority = 101, groups = "UC-033")
    public void editDescriptionChangesAnApprovedEntrysDescriptionAloneAndTheEntryStaysApproved() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.describe").click();
        element("entry.describeText").fill("Second batch");
        element("entry.describeSave").click();
        assertThat(element("entry.description")).hasText("Second batch");
        assertThat(element("entry.status.chip")).hasText(Words.of("ar", "entries.approved"));
        assertThat(element("entry.describeForm")).hasCount(0);
    }

    @Test(description = "Without describe entries Edit description stands gray saying it needs that permission", testName = "1e461505-159d-418f-b9a3-3fd253c0cfe5", priority = 102, groups = "UC-033")
    public void withoutDescribeEntriesEditDescriptionStandsGraySayingItNeedsThatPermission() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "manageAnyEntry"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.describe")).isDisabled();
        assertThat(panelAction("entry", "entry.describe")).hasAttribute("title", Words.needs("describeEntries"));
    }

    @Test(description = "Another persons entry asks manage any entry beside describe entries before Edit description works", testName = "b178277f-8d8e-430e-acab-5ea91ed373e1", priority = 103, groups = "UC-033")
    public void anotherPersonsEntryAsksManageAnyEntryBesideDescribeEntriesBeforeEditDescriptionWorks() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "describeEntries"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.describe")).isDisabled();
        assertThat(panelAction("entry", "entry.describe")).hasAttribute("title", Words.of("ar", "expenses.notYourEntry"));
    }

    @Test(description = "A rejected entry says why in its panel and its Change reads Fix and opens the form with its amount", testName = "abf3f41b-83d1-4c15-812b-f14c234e0742", priority = 104, groups = "UC-033")
    public void aRejectedEntrySaysWhyInItsPanelAndItsChangeReadsFixAndOpensTheFormWithItsAmount() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(250));
        final @NotNull String entry = kept.entryIds().get(0);
        given(Api.as(People.token(kept.manager()))).body(Map.of("reason", "Wrong amount")).post("/projects/" + kept.projectId() + "/entries/" + entry + "/reject").then().statusCode(200);
        Web.on(kept, "entries");
        element("entries.row." + entry).click();
        assertThat(element("entry.reason")).hasText("Wrong amount");
        assertThat(panelAction("entry", "entry.change")).hasText(Words.of("ar", "entries.fix"));
        panelAction("entry", "entry.change").click();
        assertThat(element("addEntry.amount")).hasValue("250");
    }

    @Test(description = "An approved entrys Change stays gray saying the entry is approved", testName = "a1d72453-4d74-4c41-bdbb-b90f33f9187b", priority = 105, groups = "UC-033")
    public void anApprovedEntrysChangeStaysGraySayingTheEntryIsApproved() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.change")).isDisabled();
        assertThat(panelAction("entry", "entry.change")).hasAttribute("title", Words.of("ar", "expenses.entryApproved"));
    }

    @Test(description = "A draft is sent from its panel and then waits for approval", testName = "dfd1e0dd-b64a-41a5-ab2e-a742ab727a23", priority = 106, groups = "UC-033")
    public void aDraftIsSentFromItsPanelAndThenWaitsForApproval() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.sendableDraftWith(kept, Map.of());
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        panelAction("entry", "entry.send").click();
        assertThat(element("entry.notice")).hasText(Words.of("ar", "expenses.sent"));
        assertThat(element("entry.status.chip")).hasText(Words.of("ar", "entries.pendingApproval"));
    }

    @Test(description = "Remove asks first and Cancel keeps the draft while Remove takes it out of the list", testName = "11d87653-5590-4bf6-92a9-00ac7240d9e4", priority = 107, groups = "UC-033")
    public void removeAsksFirstAndCancelKeepsTheDraftWhileRemoveTakesItOutOfTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.draftWith(kept, Map.of());
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        panelAction("entry", "entry.remove").click();
        assertThat(element("entry.askQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("entry.removeCancel").click();
        assertThat(element("entry.askQuestion")).hasCount(0);
        assertThat(element("entries.row." + draft)).isVisible();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.title")).hasText(Words.of("ar", "swipe.removed"));
        assertThat(element("entries.row." + draft)).hasCount(0);
    }

    @Test(description = "In a finished project a drafts actions stay gray saying the project is finished", testName = "650fdfed-868c-4c9d-91ff-cd88c5e37e57", priority = 108, groups = "UC-033")
    public void inAFinishedProjectADraftsActionsStayGraySayingTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String draft = Ledger.sendableDraftWith(kept, Map.of());
        Ledger.close(kept);
        Web.on(kept, "entries");
        element("entries.row." + draft).click();
        for (final @NotNull String action : List.of("entry.send", "entry.describe", "entry.remove", "entry.change")) {
            assertThat(panelAction("entry", action)).isDisabled();
            assertThat(panelAction("entry", action)).hasAttribute("title", Words.of("ar", "projects.projectFinished"));
        }
    }

    @Test(description = "Quick add stands gray for whoever may not add suppliers saying so", testName = "23e049aa-4d11-4135-99c2-72bbb7c71c09", priority = 109, groups = "UC-033")
    public void quickAddStandsGrayForWhoeverMayNotAddSuppliersSayingSo() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept, "recordEntries"), "entries");
        element("entries.new").click();
        element("addEntry.table").selectOption(new SelectOption().setLabel("Excavation"));
        Web.idle();
        assertThat(element("addEntry.quickAddOpen")).isDisabled();
        assertThat(element("addEntry.quickAddOpen")).hasAttribute("title", Words.needs("addSupplier"));
    }

    @Test(description = "Another one's entry has Remove gray saying it is not theirs", testName = "c95b1d4c-3d36-4984-a54f-d1e9cd4e653d", priority = 129, groups = "UC-033")
    public void anotherOnesEntryHasRemoveGraySayingItIsNotTheirs() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        Web.on(kept, People.in(kept, "deleteEntries"), "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(panelAction("entry", "entry.remove")).isDisabled();
        assertThat(panelAction("entry", "entry.remove")).hasAttribute("title", Words.of("ar", "expenses.notYourEntry"));
    }

    @Test(description = "A member taking away another one's entry by its address is told it is not theirs", testName = "3a1d6436-7a95-4497-958c-9aa6f7db817f", priority = 130, groups = "UC-033")
    public void aMemberTakingAwayAnotherOnesEntryByItsAddressIsToldItIsNotTheirs() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of(100));
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        final @NotNull String entry = kept.entryIds().get(0);
        assertTrue(member.request().post(Web.URL + "/entry/" + entry + "/remove").text().contains(Words.of("ar", "entries.notYours")));
        Assert.assertEquals(entriesOf(kept), 1);
    }

    @Test(description = "An approved entry's form sent again is refused as approved and changes nothing", testName = "6d72a9ca-740b-49a4-b06c-f6230cad8a4e", priority = 133, groups = "UC-033")
    public void anApprovedEntrysFormSentAgainIsRefusedAsApprovedAndChangesNothing() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(300), List.of());
        final @NotNull Page page = Web.on(kept, "entries");
        final @NotNull FormData typed = FormData.create().set("table", Ledger.excavation(kept) + ":" + Ledger.excavationTable(kept)).set("date", Ledger.daysOf(kept).today().toString())
                .set("movement", "plus").set("amount", "100").set("description", "Changed").set("submit", "send")
                .set("lastChange", String.valueOf(Ledger.entryOf(kept, kept.entryIds().get(0)).getLong("lastChange") - 1));
        final @NotNull String refused = page.request().post(Web.URL + "/entry/" + kept.entryIds().get(0), RequestOptions.create().setMultipart(typed)).text();
        assertTrue(refused.contains(Words.of("ar", "expenses.entryApproved")), refused);
        element("entries.row." + kept.entryIds().get(0)).click();
        assertThat(element("entry.amount")).hasText("300.00");
    }

    @Test(description = "An approved entry removed offers Undo which brings it back to its place in the list", testName = "f4f6b187-8b4b-4e43-b0d4-e7fcad36f3d4", priority = 135, groups = "UC-033")
    public void anApprovedEntryRemovedOffersUndoWhichBringsItBackToItsPlaceInTheList() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100, 200), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Ledger.give(kept, "restoreEntries");
        final @NotNull String removed = kept.entryIds().get(1);
        Web.on(kept, "entries");
        element("entries.row." + removed).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.title")).hasText(Words.of("ar", "swipe.removed"));
        assertThat(element("entries.row." + removed)).isHidden();
        assertThat(element("entry.undo")).hasText(Words.of("ar", "common.undo"));
        element("entry.undo").click();
        assertThat(element("entries.row." + removed)).isVisible();
        assertThat(element("entry.undo")).hasCount(0);
        Assert.assertEquals(entriesOf(kept), 2);
    }

    @Test(description = "Undo after removing an approved entry is gone six seconds later", testName = "15073820-dddc-4069-91fb-aa9563b58f84", priority = 136, groups = "UC-033")
    public void undoAfterRemovingAnApprovedEntryIsGoneSixSecondsLater() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Ledger.give(kept, "restoreEntries");
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.undo")).isVisible();
        assertThat(element("entry.undo")).isHidden(new LocatorAssertions.IsHiddenOptions().setTimeout(8000));
    }

    @Test(description = "Undo stays gray saying the permission it needs for whoever may remove an approved entry but not restore it", testName = "7343bb06-e1e6-4674-9fd0-9ee29ec23f46", priority = 137, groups = "UC-033")
    public void undoStaysGraySayingThePermissionItNeedsForWhoeverMayRemoveAnApprovedEntryButNotRestoreIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.give(kept, "removeApprovedEntries");
        Web.on(kept, "entries");
        element("entries.row." + kept.entryIds().get(0)).click();
        panelAction("entry", "entry.remove").click();
        element("entry.removeConfirm").click();
        assertThat(element("entry.undo")).isDisabled();
        assertThat(element("entry.undo")).hasAttribute("title", Words.needs("restoreEntries"));
        Assert.assertEquals(entriesOf(kept), 0);
    }
}
