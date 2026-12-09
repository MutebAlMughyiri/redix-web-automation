// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FilePayload;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.People;
import java.util.Map;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static redix.support.Web.element;

/** The web's Load file, Archive and Retrieve (redix-api #175 D3, UC-071, UC-073), on a new manager's project made through the API. */
public class ProjectFilesTest {
    /** The home of kept's project, signed in as its manager. */
    private static @NotNull Page onHome(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager());
        element("projects.card." + kept.projectId()).click();
        assertThat(element("home.title")).isVisible();
        return page;
    }

    /** Presses action, one of the project's files in More info: exportTables, importFile, archive or retrieve (the owner, 8 Dec 2026). */
    private static void fromMoreInfo(final @NotNull String action) {
        Web.openItem("projectInfo");
        element("projectInfo." + action).click();
    }

    /** A project file of no entries holding part, such as "categories":[…]. */
    private static @NotNull FilePayload projectFile(final @NotNull String part) {
        final @NotNull String file = "{\"format\":\"redix.project\",\"version\":5,\"project\":\"Project\"" + (part.isEmpty() ? "" : "," + part) + "}";
        return new FilePayload("project.json", "application/json", file.getBytes(StandardCharsets.UTF_8));
    }

    @Test(description = "Import a file lists every row it was refused for, and says when there is nothing to add", testName = "9a4c2e7b-1f5d-4b8a-a3e6-5d0c8b2f7e14", priority = 1)
    public void importAFileListsEveryRowItWasRefusedForAndSaysWhenThereIsNothingToAdd() {
        onHome(Ledger.withEntries(List.of(), List.of()));
        fromMoreInfo("importFile");
        assertThat(element("loadFile.what")).hasText(Words.of("ar", "projects.loadFileWhat"));
        element("loadFile.file").setInputFiles(projectFile("\"accounts\":[{\"name\":\"No such account\",\"type\":\"cashCustody\",\"actualBalance\":10}]"));
        assertThat(element("loadFile.refusal")).hasText(Words.of("ar", "projects.loadFile.rowsRefused"));
        assertThat(element("loadFile.reason.0")).hasText(Words.of("ar", "projects.loadFile.accountNotInProject").replace("{0}", "No such account"));
        assertThat(element("loadFile.confirm")).hasCount(0);
        element("loadFile.file").setInputFiles(projectFile(""));
        assertThat(element("loadFile.question")).hasText(Words.of("ar", "projects.importNothing"));
        assertThat(element("loadFile.refusal")).hasCount(0);
    }

    @Test(description = "Archive hands the project's file over, and Retrieve previews it, then retrieves it", testName = "e6b1d8f3-4a2c-4e9b-8d7f-1c5a9e3b6d20",
            priority = 2)
    public void archiveHandsTheProjectsFileOverAndRetrievePreviewsItThenRetrievesIt() throws Exception {
        final @NotNull Page page = onHome(Ledger.withEntries(List.of(100), List.of()));
        final @NotNull Download archive = page.waitForDownload(() -> fromMoreInfo("archive"));
        Assert.assertTrue(archive.suggestedFilename().endsWith(".json"), archive.suggestedFilename());
        final @NotNull Path kept = Files.createTempFile("archive", ".json");
        archive.saveAs(kept);
        fromMoreInfo("retrieve");
        element("retrieve.file").setInputFiles(kept);
        assertThat(element("retrieve.takenBy")).isVisible();
        assertThat(element("retrieve.part.entries")).containsText(Words.of("ar", "projects.retrieve.part.entries"));
        element("retrieve.confirm").click();
        assertThat(element("retrieve.done")).containsText(": 1");
    }

    @Test(description = "Load file takes a JSON file and refuses one that is no project file with its words", testName = "a62cdad2-a3d1-4b74-9523-d7284ae41a5e", priority = 3)
    public void loadFileTakesAJsonFileAndRefusesOneThatIsNoProjectFileWithItsWords() {
        onHome(Ledger.withEntries(List.of(), List.of()));
        fromMoreInfo("importFile");
        assertThat(element("loadFile.file")).hasAttribute("accept", ".json");
        element("loadFile.file").setInputFiles(new FilePayload("other.json", "application/json", "{\"format\":\"other\"}".getBytes(StandardCharsets.UTF_8)));
        assertThat(element("loadFile.refusal")).hasText(Words.of("ar", "projects.loadFile.notAProjectFile"));
    }

    @Test(description = "Retrieve takes a JSON file and refuses one that is no archive with its words", testName = "1d71187a-bec6-4be5-b004-958e37077a2f", priority = 4)
    public void retrieveTakesAJsonFileAndRefusesOneThatIsNoArchiveWithItsWords() {
        onHome(Ledger.withEntries(List.of(), List.of()));
        fromMoreInfo("retrieve");
        assertThat(element("retrieve.file")).hasAttribute("accept", ".json");
        element("retrieve.file").setInputFiles(projectFile(""));
        assertThat(element("retrieve.refusal")).hasText(Words.of("ar", "projects.retrieve.notAnArchive"));
    }

    @Test(description = "A file is imported once its preview is confirmed, and adds nothing the second time", testName = "4db7803d-95a2-4950-a4c1-ee20174a57d3", priority = 5)
    public void aFileIsImportedOnceItsPreviewIsConfirmedAndAddsNothingTheSecondTime() {
        final @NotNull Page page = onHome(Ledger.withEntries(List.of(), List.of()));
        final @NotNull FilePayload file = projectFile("\"categories\":[{\"name\":\"Finishing\",\"isRevenue\":false,\"items\":[]}]");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(file);
        assertThat(element("loadFile.question")).containsText(Words.of("ar", "projects.importPart.categories").replace("{0}", "1"));
        Web.openItem("items");
        assertThat(page.locator("[id='items.table.expenses']")).not().containsText("Finishing");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(file);
        element("loadFile.confirm").click();
        assertThat(element("loadFile.done")).containsText(Words.of("ar", "projects.importPart.categories").replace("{0}", "1"));
        Web.openItem("items");
        assertThat(page.locator("[id='items.table.expenses']")).containsText("Finishing");
    }

    @Test(description = "Export tables hands over a file another project imports", testName = "b83c7f6f-55fb-4d79-bf47-fd01aabaf72e", priority = 6)
    public void exportTablesHandsOverAFileAnotherProjectImports() throws Exception {
        final @NotNull Ledger.Kept from = Ledger.withEntries(List.of(100), List.of());
        given(Api.as(People.token(from.manager()))).body(Map.of("name", "Finishing", "isRevenue", false)).post("/projects/" + from.projectId() + "/categories").then()
                .statusCode(201);
        final @NotNull Page page = onHome(from);
        final @NotNull Download exported = page.waitForDownload(() -> fromMoreInfo("exportTables"));
        Assert.assertTrue(exported.suggestedFilename().endsWith(".json"), exported.suggestedFilename());
        final @NotNull Path kept = Files.createTempFile("tables", ".json");
        exported.saveAs(kept);
        Assert.assertFalse(Files.readString(kept, StandardCharsets.UTF_8).contains("Payment 1"), "the tables file holds an entry");
        final @NotNull Page other = onHome(Ledger.withEntries(List.of(), List.of()));
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(kept);
        element("loadFile.confirm").click();
        assertThat(element("loadFile.done")).containsText(Words.of("ar", "projects.importPart.categories").replace("{0}", "1"));
        Web.openItem("items");
        assertThat(other.locator("[id='items.table.expenses']")).containsText("Finishing");
    }

    @Test(description = "A file that breaks a rule of the structure is refused with its words", testName = "cc93712f-0fd8-4947-9b97-a8b28e0f0a19", priority = 7)
    public void aFileThatBreaksARuleOfTheStructureIsRefusedWithItsWords() {
        onHome(Ledger.withEntries(List.of(), List.of()));
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(projectFile("\"categories\":[{\"name\":\"Finishing\",\"isRevenue\":false,\"items\":[{\"name\":\"Villa sales\",\"side\":\"revenue\",\"tables\":[]}]}]"));
        assertThat(element("loadFile.place.0")).containsText("Villa sales");
        assertThat(element("loadFile.reason.0")).hasText(Words.of("ar", "categories.itemOfOtherSide"));
    }

    @Test(description = "More info offers the project's files to whoever handles them, Import and Retrieve gray once it is finished, and the side menu lists none",
            testName = "584f1cea-6316-43ee-b4e1-551c77631b40", priority = 8)
    public void moreInfoOffersTheProjectsFilesToWhoeverHandlesThemImportAndRetrieveGrayOnceItIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull People.Person member = People.in(kept);
        onHome(kept);
        for (final @NotNull String action : List.of("exportTables", "loadFile", "archive", "retrieve")) {
            assertThat(element("web.item." + action)).hasCount(0);
        }
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.importFile")).isEnabled();
        assertThat(element("projectInfo.retrieve")).isEnabled();
        Ledger.close(kept);
        onHome(kept);
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.exportTables")).isVisible();
        assertThat(element("projectInfo.archive")).isVisible();
        assertThat(element("projectInfo.importFile")).isDisabled();
        assertThat(element("projectInfo.retrieve")).isDisabled();
        Web.page();
        Web.signIn(member);
        element("projects.card." + kept.projectId()).click();
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.title")).isVisible();
        for (final @NotNull String action : List.of("exportTables", "importFile", "archive", "retrieve")) {
            assertThat(element("projectInfo." + action)).isDisabled();
        }
    }
}
