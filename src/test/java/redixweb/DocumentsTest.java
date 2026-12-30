// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import static org.testng.Assert.assertTrue;
import redix.support.Limits;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import java.util.UUID;
import redix.support.People;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.stream.IntStream;
import java.util.List;
import redix.support.Api;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.testng.Assert.assertFalse;
import static redix.support.Web.element;
import static redix.support.Web.panelAction;
import static io.restassured.RestAssured.given;

/** The web's Documents (redix-api #175 D3, UC-064), on a new manager's project made through the API. */
public class DocumentsTest {
    /** A picture of one pixel, as a PNG. */
    private static final byte @NotNull [] PICTURE = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==");

    /** A PDF of one empty page. */
    private static final byte @NotNull [] PDF = ("%PDF-1.4\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj 2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj "
            + "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 200 200]>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF").getBytes(StandardCharsets.US_ASCII);

    /** Keeps the picture called fileName through Add document, named name in group; its panel says it was saved. */
    private static void addDocument(final @NotNull String name, final @NotNull String group, final @NotNull String fileName) {
        element("documents.add").click();
        element("documentForm.name").fill(name);
        element("documentForm.group").fill(group);
        element("documentForm.file").setInputFiles(new FilePayload(fileName, "image/png", PICTURE));
        element("documentForm.save").click();
        assertThat(element("document.notice")).hasText(Words.of("ar", "documents.saved"));
    }

    /** The row of the document named name. */
    private static @NotNull Locator row(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='documents.document.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    @Test(description = "Add document keeps a picture under its name and group, shows it, and hands its file over", testName = "3f8a1d6c-9b2e-4c7a-a5d1-6e0b4f8c2a93",
            priority = 1, groups = "UC-064")
    public void addDocumentKeepsAPictureUnderItsNameAndGroupShowsItAndHandsItsFileOver() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        assertThat(element("documents.empty")).hasText(Words.of("ar", "documents.none"));
        addDocument("Ground floor plan", "Plans", "plan.png");
        assertThat(element("document.title")).hasText("Ground floor plan");
        assertThat(element("document.picture")).isVisible();
        assertThat(page.locator("th[id^='documents.groupHeading.']")).hasText("Plans");
        assertThat(row(page, "Ground floor plan")).containsText("plan.png");
        final @NotNull Download file = page.waitForDownload(() -> panelAction("document", "document.download").click());
        Assert.assertEquals(file.suggestedFilename(), "plan.png");
    }

    @Test(description = "Remove is asked first, and Add document without a file is stopped by the browser, the name kept", testName = "c4e7b2a9-5d1f-4e8b-9a3c-7b6d0f2e5c18",
            priority = 2, groups = "UC-064")
    public void removeIsAskedFirstAndAddDocumentWithoutAFileSaysToChooseOne() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        element("documents.add").click();
        element("documentForm.name").fill("Permit");
        element("documentForm.save").click();
        assertFalse((Boolean) element("documentForm.file").evaluate("field => field.validity.valid"), "the browser asks the file first");
        assertThat(element("documentForm.refusal")).hasCount(0);
        assertThat(element("documentForm.name")).hasValue("Permit");
        element("documentForm.file").setInputFiles(new FilePayload("permit.png", "image/png", PICTURE));
        element("documentForm.save").click();
        assertThat(element("document.notice")).hasText(Words.of("ar", "documents.saved"));
        panelAction("document", "document.remove").click();
        assertThat(element("document.removeQuestion")).hasText(Words.of("ar", "swipe.question"));
        element("document.removeConfirm").click();
        assertThat(row(page, "Permit")).isHidden();
        assertThat(element("documents.empty")).isVisible();
    }

    @Test(description = "A PDF document shows in a small frame in its panel, and its file is handed over", testName = "186cb968-ae7f-4813-8417-c294a7e4f269",
            priority = 3, groups = "UC-064")
    public void aPdfDocumentShowsInASmallFrameInItsPanelAndItsFileIsHandedOver() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        element("documents.add").click();
        element("documentForm.name").fill("Contractor's contract");
        element("documentForm.file").setInputFiles(new FilePayload("contract.pdf", "application/pdf", PDF));
        element("documentForm.save").click();
        assertThat(element("document.notice")).hasText(Words.of("ar", "documents.saved"));
        assertThat(element("document.pdf")).isVisible();
        assertThat(element("document.pdf")).hasAttribute("title", "Contractor's contract");
        assertThat(element("document.picture")).hasCount(0);
        final @NotNull Download file = page.waitForDownload(() -> panelAction("document", "document.download").click());
        Assert.assertEquals(file.suggestedFilename(), "contract.pdf");
    }

    /** The details panel's width on screen, in whole pixels. */
    private static int detailsWidth() {
        return ((Number) element("web.details").evaluate("panel => Math.round(panel.getBoundingClientRect().width)")).intValue();
    }

    /**
     * Drags the details panel's line by pixels toward the content, to the right in Arabic: a positive number widens the panel. It waits for the
     * View menu to keep the width, so drags one after another are kept in their order over a slow network too.
     */
    private static void dragTheDetailsLine(final @NotNull Page page, final int pixels) {
        final @NotNull BoundingBox line = element("web.detailsLine").boundingBox();
        final double x = line.x + line.width / 2, y = line.y + 200;
        page.waitForResponse(saved -> saved.url().endsWith("/view"), () -> {
            page.mouse().move(x, y);
            page.mouse().down();
            page.mouse().move(x + pixels, y, new Mouse.MoveOptions().setSteps(8));
            page.mouse().up();
        });
    }

    @Test(description = "The details panel's line drags it wider and narrower within its limits, and a reload keeps its width",
            testName = "3f3e58ef-68d0-4f54-b198-c6447b8cc404", priority = 4, groups = "UC-064")
    public void theDetailsPanelsLineDragsItWiderAndNarrowerWithinItsLimitsAndAReloadKeepsItsWidth() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        addDocument("Ground floor plan", "Plans", "plan.png");
        final int before = detailsWidth();
        dragTheDetailsLine(page, 100);
        Assert.assertTrue(Math.abs(detailsWidth() - (before + 100)) <= 4, "100 pixels toward the content widen it by 100: " + detailsWidth());
        dragTheDetailsLine(page, 2000);
        Assert.assertEquals(detailsWidth(), 560, "no wider than 560");
        dragTheDetailsLine(page, -2000);
        Assert.assertEquals(detailsWidth(), 240, "no narrower than 240");
        dragTheDetailsLine(page, 60);
        final int width = detailsWidth();
        page.reload();
        row(page, "Ground floor plan").click();
        assertThat(element("document.title")).hasText("Ground floor plan");
        Assert.assertTrue(Math.abs(detailsWidth() - width) <= 1, "the width is kept: " + detailsWidth() + " for " + width);
    }

    @Test(description = "A document's name is required and holds the API's longest name", testName = "a6a59358-5494-4b72-8976-591fcd272562", priority = 5, groups = "UC-064")
    public void aDocumentsNameIsRequiredAndHoldsTheApisLongestName() {
        Web.on(Ledger.withNoEntries(), "documents");
        element("documents.add").click();
        assertThat(element("documentForm.name")).hasAttribute("maxlength", Limits.of("documentNameMaxLength"));
        assertTrue(Web.refuses("documentForm.name"), "an empty name");
        element("documentForm.name").fill("Ground floor plan");
        assertFalse(Web.refuses("documentForm.name"), "a name");
    }

    @Test(description = "A document's group holds the API's longest group", testName = "7d46f827-6c03-45fe-a284-6f0aa4e84e74", priority = 6, groups = "UC-064")
    public void aDocumentsGroupHoldsTheApisLongestGroup() {
        Web.on(Ledger.withNoEntries(), "documents");
        element("documents.add").click();
        assertThat(element("documentForm.group")).hasAttribute("maxlength", Limits.of("documentGroupMaxLength"));
        assertFalse(Web.refuses("documentForm.group"), "no group");
    }

    @Test(description = "A file over the API's largest is refused with its words and nothing is kept", testName = "baed9686-4b82-4b35-84c2-ab14bdedeabc", priority = 7, groups = "UC-064")
    public void aFileOverTheApisLargestIsRefusedWithItsWordsAndNothingIsKept() {
        Web.on(Ledger.withNoEntries(), "documents");
        element("documents.add").click();
        element("documentForm.name").fill("Too large");
        element("documentForm.file").setInputFiles(new FilePayload("large.pdf", "application/pdf", new byte[Integer.parseInt(Limits.of("fileLimitBytes")) + 1]));
        element("documentForm.save").click();
        assertThat(element("documentForm.refusal")).hasText(Words.of("ar", "documents.fileTooLarge"));
        assertThat(element("documents.empty")).hasText(Words.of("ar", "documents.none"));
    }

    @Test(description = "Add document offers each group the documents are in once", testName = "c13ea8a9-e47c-44e7-918a-8af9bf9123c2", priority = 8, groups = "UC-064")
    public void addDocumentOffersEachGroupTheDocumentsAreInOnce() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        addDocument("Ground floor plan", "Plans", "ground.png");
        addDocument("First floor plan", "Plans", "first.png");
        addDocument("Permit", "", "permit.png");
        element("documents.add").click();
        assertThat(page.locator("[id^='documentForm.groupOption.']")).hasCount(1);
        assertThat(element("documentForm.groupOption.0")).hasAttribute("value", "Plans");
    }

    @Test(description = "A document form sent without a file is answered with its form saying a file is required", testName = "66547695-50fa-4247-a2af-aca8193bc950", priority = 9, groups = "UC-064")
    public void aDocumentFormSentWithoutAFileIsAnsweredWithItsFormSayingAFileIsRequired() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        final @NotNull String answer = page.request().post(Web.URL + "/document/new/add", RequestOptions.create().setMultipart(FormData.create().set("name", "Permit"))).text();
        assertTrue(answer.contains(Words.of("ar", "documents.fileRequired")), "the form says a file is required");
        page.reload();
        assertThat(element("documents.empty")).isVisible();
    }

    @Test(description = "Adding or removing a document without its permission, one the project does not hold, and any document outside a project are refused by their addresses",
            testName = "8b5a2070-329e-4990-b543-18f682c52b55", priority = 10, groups = "UC-064")
    public void addingOrRemovingADocumentWithoutItsPermissionOneTheProjectDoesNotHoldAndAnyDocumentOutsideAProjectAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page managers = Web.on(kept, "documents");
        addDocument("Permit", "", "permit.png");
        final @NotNull String permit = row(managers, "Permit").getAttribute("id").substring("documents.document.".length());
        final @NotNull String elsewhere = UUID.randomUUID().toString();
        final @NotNull RequestOptions file = RequestOptions.create().setMultipart(FormData.create().set("name", "Deed").set("file", new FilePayload("deed.png", "image/png", PICTURE)));
        Assert.assertEquals(managers.request().get(Web.URL + "/details/document/" + elsewhere).status(), 404);
        Assert.assertEquals(managers.request().post(Web.URL + "/document/" + elsewhere + "/remove").status(), 404);
        final @NotNull Page reader = Web.on(kept, People.bare(kept, "seeDocuments"), "documents");
        Assert.assertEquals(reader.request().get(Web.URL + "/details/document/new").status(), 404);
        Assert.assertEquals(reader.request().post(Web.URL + "/document/new/add", file).status(), 403);
        Assert.assertEquals(reader.request().post(Web.URL + "/document/" + permit + "/remove").status(), 403);
        final @NotNull Page outside = Web.page();
        Web.signIn(People.newcomer());
        Assert.assertEquals(outside.request().post(Web.URL + "/document/new/add", file).status(), 404);
        Assert.assertEquals(outside.request().post(Web.URL + "/document/" + permit + "/remove").status(), 404);
        Assert.assertEquals(outside.request().get(Web.URL + "/attachment/" + permit).status(), 404);
        assertThat(row(Web.on(kept, "documents"), "Permit")).isVisible();
    }

    @Test(description = "A finished project's document is not removed, saying the project is finished", testName = "ee9bd322-5e32-4dc7-8939-8f9ec8f6021f", priority = 11, groups = "UC-064")
    public void aFinishedProjectsDocumentIsNotRemovedSayingTheProjectIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page page = Web.on(kept, "documents");
        addDocument("Ground floor plan", "Plans", "plan.png");
        final @NotNull String id = row(page, "Ground floor plan").getAttribute("id").substring("documents.document.".length());
        Ledger.close(kept);
        Assert.assertTrue(page.request().post(Web.URL + "/document/" + id + "/remove").text().contains(Words.of("ar", "projects.projectFinished")));
        Web.openItem("documents");
        assertThat(row(page, "Ground floor plan")).hasCount(1);
    }

    @Test(description = "Scrolling to the end of Documents adds the documents after the last one shown under the same group's heading, and the mark goes once none is left",
            testName = "e92743ad-3017-42fd-9f9f-4e2b403a485a", priority = 12, groups = "UC-064")
    public void scrollingToTheEndOfDocumentsAddsTheDocumentsAfterTheLastOneShownUnderTheSameGroupsHeadingAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull List<String> names = IntStream.rangeClosed(1, People.NUMBER_OF_ROWS + 1).mapToObj(number -> "Plan " + number).toList();
        for (final @NotNull String name : names) {
            given(Api.as(token)).contentType("multipart/form-data").multiPart("name", name).multiPart("group", "Plans").multiPart("file", "plan.png", PICTURE, "image/png")
                    .post("/projects/" + kept.projectId() + "/documents").then().statusCode(200);
        }
        final @NotNull Page page = Web.on(kept, "documents");
        Web.inAShortWindow();
        assertThat(page.locator("tr[id^='documents.document.']")).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("documents");
        Assert.assertEquals(page.locator("[id^='documents.name.']").allInnerTexts(), names.reversed());
        assertThat(page.locator("th[id^='documents.groupHeading.']")).hasText("Plans");
        assertThat(element("documents.next")).hasCount(0);
    }

    @Test(description = "redix-api #232, the one rule for gzip both ways: a PDF over 1 KB, compressed already, is sent as it is and kept", testName = "d81f7c72-2514-43ca-8f37-20917a2cb9f1",
            priority = 13, groups = "UC-064")
    public void aPdfOver1KbIsSentAsItIsAndKept() {
        final @NotNull Page page = Web.on(Ledger.withNoEntries(), "documents");
        final byte @NotNull [] pdf = (new String(PDF, StandardCharsets.US_ASCII) + "\n%" + "0".repeat(2048) + "\n").getBytes(StandardCharsets.US_ASCII);
        element("documents.add").click();
        element("documentForm.name").fill("Contractor's contract");
        element("documentForm.file").setInputFiles(new FilePayload("contract.pdf", "application/pdf", pdf));
        final @NotNull Request sent = page.waitForRequest(Web.URL + "/document/new/add", () -> element("documentForm.save").click());
        assertThat(element("document.notice")).hasText(Words.of("ar", "documents.saved"));
        Assert.assertNull(sent.headerValue("content-encoding"), "sent as it is");
    }
}
