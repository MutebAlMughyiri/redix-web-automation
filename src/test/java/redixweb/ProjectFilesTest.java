// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Request;
import com.microsoft.playwright.options.FilePayload;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.People;
import redix.support.Ledger;
import redix.support.Web;
import redix.support.Words;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static redix.support.Web.element;

/** The web's Load file, Archive and Retrieve (redix-api #175 D3, UC-071, UC-073), on a new manager's project made through the API. */
public class ProjectFilesTest {
    /** Presses action, one of the project's files in More info: exportTables, importFile, archive or retrieve (the owner, 8 Dec 2026). */
    private static void fromMoreInfo(final @NotNull String action) {
        Web.openItem("projectInfo");
        element("projectInfo." + action).click();
    }

    /** A project file of no entries holding part, such as "categories":[…]. */
    private static @NotNull FilePayload projectFile(final @NotNull String part) {
        final @NotNull String file = "{\"format\":\"redix.project\",\"version\":6,\"project\":\"Project\"" + (part.isEmpty() ? "" : "," + part) + "}";
        return new FilePayload("project.json", "application/json", file.getBytes(StandardCharsets.UTF_8));
    }

    @Test(description = "Import a file lists every row it was refused for, and says when there is nothing to add", testName = "9a4c2e7b-1f5d-4b8a-a3e6-5d0c8b2f7e14", priority = 1, groups = "UC-071")
    public void importAFileListsEveryRowItWasRefusedForAndSaysWhenThereIsNothingToAdd() {
        Web.atHome(Ledger.withNoEntries());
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

    @Test(description = "Archive hands the project's file over, and Retrieve previews it, then retrieves it, the history saying when it was taken",
            testName = "e6b1d8f3-4a2c-4e9b-8d7f-1c5a9e3b6d20", priority = 2, groups = {"UC-073", "UC-069"})
    public void archiveHandsTheProjectsFileOverAndRetrievePreviewsItThenRetrievesItTheHistorySayingWhenItWasTaken() throws Exception {
        final @NotNull Page page = Web.atHome(Ledger.withEntries(List.of(100), List.of()));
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
        element("web.item.projectHistory").click();
        assertThat(page.locator("[id^='projectHistory.what.'].retrieved")).containsText(Pattern.compile("\\d{2}\\.\\d{2}\\.\\d{4} \\d{2}:\\d{2}"));
    }

    @Test(description = "Load file takes a JSON file or a workbook and refuses one that is no project file with its words", testName = "a62cdad2-a3d1-4b74-9523-d7284ae41a5e", priority = 3, groups = "UC-071")
    public void loadFileTakesAJsonFileOrAWorkbookAndRefusesOneThatIsNoProjectFileWithItsWords() {
        Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("importFile");
        assertThat(element("loadFile.file")).hasAttribute("accept", ".json,.xlsx");
        element("loadFile.file").setInputFiles(new FilePayload("other.json", "application/json", "{\"format\":\"other\"}".getBytes(StandardCharsets.UTF_8)));
        assertThat(element("loadFile.refusal")).hasText(Words.of("ar", "projects.loadFile.notAProjectFile"));
    }

    @Test(description = "Retrieve takes a JSON file and refuses one that is no archive with its words", testName = "1d71187a-bec6-4be5-b004-958e37077a2f", priority = 4, groups = "UC-071")
    public void retrieveTakesAJsonFileAndRefusesOneThatIsNoArchiveWithItsWords() {
        Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("retrieve");
        assertThat(element("retrieve.file")).hasAttribute("accept", ".json");
        element("retrieve.file").setInputFiles(projectFile(""));
        assertThat(element("retrieve.refusal")).hasText(Words.of("ar", "projects.retrieve.notAnArchive"));
    }

    @Test(description = "A file is imported once its preview is confirmed, and adds nothing the second time", testName = "4db7803d-95a2-4950-a4c1-ee20174a57d3", priority = 5, groups = "UC-071")
    public void aFileIsImportedOnceItsPreviewIsConfirmedAndAddsNothingTheSecondTime() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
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

    @Test(description = "Export tables hands the workbook and import reads it back adding nothing", testName = "b83c7f6f-55fb-4d79-bf47-fd01aabaf72e", priority = 6, groups = "UC-071")
    public void exportTablesHandsTheWorkbookAndImportReadsItBackAddingNothing() throws Exception {
        final @NotNull Ledger.Kept from = Ledger.withEntries(List.of(100), List.of());
        given(Api.as(People.token(from.manager()))).body(Map.of("name", "Finishing", "side", "expenses")).post("/projects/" + from.projectId() + "/categories").then()
                .statusCode(201);
        final @NotNull Page page = Web.atHome(from);
        final @NotNull Download exported = page.waitForDownload(() -> fromMoreInfo("exportTables"));
        Assert.assertTrue(exported.suggestedFilename().endsWith(".xlsx"), exported.suggestedFilename());
        final @NotNull Path kept = Files.createTempFile("tables", ".xlsx");
        exported.saveAs(kept);
        try (final XSSFWorkbook book = new XSSFWorkbook(Files.newInputStream(kept))) {
            Assert.assertNotNull(book.getSheet(Words.of("ar", "projectWorkbook.sheet.items")), "the workbook has no «البنود»");
        }
        final @NotNull Page other = Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(kept);
        element("loadFile.confirm").click();
        assertThat(element("loadFile.done")).containsText(Words.of("ar", "projects.importPart.categories").replace("{0}", "1"));
        Web.openItem("items");
        assertThat(other.locator("[id='items.table.expenses']")).containsText("Finishing");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(kept);
        assertThat(element("loadFile.question")).hasText(Words.of("ar", "projects.importNothing"));
    }

    /** A project workbook whose «البنود» names two tables of an item, Tiles and Paint, each on a sheet the workbook lacks. */
    private static @NotNull FilePayload workbookLackingItsTablesSheets() throws IOException {
        try (final XSSFWorkbook book = new XSSFWorkbook(); final ByteArrayOutputStream written = new ByteArrayOutputStream()) {
            final @NotNull Sheet items = book.createSheet(Words.of("ar", "projectWorkbook.sheet.items"));
            final @NotNull List<String> headers = List.of("category", "isRevenue", "categoryDisabled", "item", "side", "itemDisabled", "table", "kind",
                    "contractAmount", "capitalTable", "column", "isRequired", "sheet");
            final @NotNull Row heading = items.createRow(0);
            for (int column = 0; column < headers.size(); column++) {
                heading.createCell(column).setCellValue(Words.of("ar", "projectWorkbook." + headers.get(column)));
            }
            for (final @NotNull String table : List.of("Tiles", "Paint")) {
                final @NotNull Row row = items.createRow(items.getPhysicalNumberOfRows());
                row.createCell(headers.indexOf("category")).setCellValue("Finishing");
                row.createCell(headers.indexOf("item")).setCellValue("Floors");
                row.createCell(headers.indexOf("side")).setCellValue(Words.of("ar", "categories.sideExpenses"));
                row.createCell(headers.indexOf("table")).setCellValue(table);
                row.createCell(headers.indexOf("kind")).setCellValue(Words.of("ar", "tables.kindTable"));
                row.createCell(headers.indexOf("sheet")).setCellValue(table);
            }
            book.write(written);
            return new FilePayload("project.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", written.toByteArray());
        }
    }

    @Test(description = "Import a workbook lists every refused row with its place", testName = "35ee1677-acf7-4eb0-9b66-abee544c682d", priority = 10, groups = "UC-071")
    public void importAWorkbookListsEveryRefusedRowWithItsPlace() throws IOException {
        Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(workbookLackingItsTablesSheets());
        assertThat(element("loadFile.refusal")).hasText(Words.of("ar", "projects.loadFile.rowsRefused"));
        final @NotNull List<String> tables = List.of("Tiles", "Paint");
        for (int at = 0; at < tables.size(); at++) {
            assertThat(element("loadFile.place." + at)).hasText("Finishing · Floors · " + tables.get(at));
            assertThat(element("loadFile.reason." + at)).hasText(Words.of("ar", "projects.loadFile.sheetMissing").replace("{0}", tables.get(at)));
        }
        assertThat(element("loadFile.confirm")).hasCount(0);
    }

    @Test(description = "A file that breaks a rule of the structure is refused with its words", testName = "cc93712f-0fd8-4947-9b97-a8b28e0f0a19", priority = 7, groups = "UC-071")
    public void aFileThatBreaksARuleOfTheStructureIsRefusedWithItsWords() {
        Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(projectFile("\"categories\":[{\"name\":\"Finishing\",\"isRevenue\":false,\"items\":[{\"name\":\"Villa sales\",\"side\":\"revenue\",\"tables\":[]}]}]"));
        assertThat(element("loadFile.place.0")).containsText("Villa sales");
        assertThat(element("loadFile.reason.0")).hasText(Words.of("ar", "categories.itemOfOtherSide"));
    }

    @Test(description = "More info offers the project's files to whoever handles them, Import and Retrieve gray once it is finished, and the side menu lists none",
            testName = "584f1cea-6316-43ee-b4e1-551c77631b40", priority = 8, groups = "UC-071")
    public void moreInfoOffersTheProjectsFilesToWhoeverHandlesThemImportAndRetrieveGrayOnceItIsFinished() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull People.Person member = People.in(kept);
        Web.atHome(kept);
        for (final @NotNull String action : List.of("exportTables", "loadFile", "archive", "retrieve")) {
            assertThat(element("web.item." + action)).hasCount(0);
        }
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.importFile")).isEnabled();
        assertThat(element("projectInfo.retrieve")).isEnabled();
        Ledger.close(kept);
        Web.atHome(kept);
        Web.openItem("projectInfo");
        assertThat(element("projectInfo.exportTables")).isVisible();
        assertThat(element("projectInfo.archive")).isVisible();
        assertThat(element("projectInfo.importFile")).isDisabled();
        assertThat(element("projectInfo.retrieve")).isDisabled();
        Web.on(kept, member, "projectInfo");
        for (final @NotNull String action : List.of("exportTables", "importFile", "archive", "retrieve")) {
            assertThat(element("projectInfo." + action)).isDisabled();
        }
    }

    @Test(description = "Each of the project's files follows its own permission: export and import work for whoever holds them, archive and retrieve stay gray saying what they need", testName = "78587b8a-2e4b-459a-bcb0-ba6eb5e47724", priority = 9, groups = "UC-071")
    public void eachOfTheProjectsFilesFollowsItsOwnPermission() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Web.on(kept, People.in(kept, "exportProjectFile", "importProjectFile"), "projectInfo");
        assertThat(element("projectInfo.exportTables")).hasAttribute("download", "");
        assertThat(element("projectInfo.importFile")).isEnabled();
        assertThat(element("projectInfo.archive")).isDisabled();
        assertThat(element("projectInfo.archive")).hasAttribute("title", Words.needs("archiveProject"));
        assertThat(element("projectInfo.retrieve")).isDisabled();
        assertThat(element("projectInfo.retrieve")).hasAttribute("title", Words.needs("retrieveProject"));
    }

    @Test(description = "A file holding an entry row brings the entry in and says how many entries in how many tables", testName = "febb381c-d340-450a-9a58-fe035167f538", priority = 11,
            groups = "UC-071")
    public void aFileHoldingAnEntryRowBringsTheEntryInAndSaysHowManyEntriesInHowManyTables() {
        Web.atHome(Ledger.withNoEntries());
        final @NotNull String day = LocalDate.now().minusDays(1).toString();
        final @NotNull FilePayload file = projectFile("\"columns\":[{\"name\":\"التكلفة\",\"holds\":\"entryAmount\",\"showInReports\":true}],"
                + "\"categories\":[{\"name\":\"\",\"isRevenue\":false,\"items\":[{\"name\":\"الحراسة\",\"side\":\"expenses\",\"tables\":[{\"name\":\"الحراسة\","
                + "\"columns\":[{\"name\":\"التكلفة\"}],\"rows\":[{\"التاريخ\":\"" + day + "\",\"الوصف\":\"Night guard\",\"الحساب\":\"Bank\",\"التكلفة\":75}]}]}]}]");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(file);
        element("loadFile.confirm").click();
        assertThat(element("loadFile.done")).containsText(Words.of("ar", "projects.loadFileDoneNoReport").replace("{0}", "1").replace("{1}", "1"));
    }

    @Test(description = "Import and Retrieve with no file, another step, without their permissions or signed out, and the tables and archive without theirs, are refused by their addresses",
            testName = "70cc81fc-6782-4e43-9afb-b0d8909f2477", priority = 12, groups = "UC-071")
    public void importAndRetrieveWithNoFileAnotherStepWithoutTheirPermissionsOrSignedOutAndTheTablesAndArchiveWithoutTheirsAreRefusedByTheirAddresses() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull Page managers = Web.atHome(kept);
        Assert.assertTrue(managers.request().post(Web.URL + "/load-file/preview").text().contains(Words.of("ar", "documents.fileRequired")), "import with no file");
        Assert.assertTrue(managers.request().post(Web.URL + "/retrieve/preview").text().contains(Words.of("ar", "documents.fileRequired")), "retrieve with no file");
        Assert.assertEquals(managers.request().post(Web.URL + "/load-file/other").status(), 404);
        final @NotNull Page member = Web.atHome(kept, People.in(kept));
        Assert.assertEquals(member.request().post(Web.URL + "/load-file/preview").status(), 403);
        Assert.assertEquals(member.request().get(Web.URL + "/project-file/tables").status(), 404);
        Assert.assertEquals(member.request().get(Web.URL + "/project-file/archive").status(), 404);
        final @NotNull Page signedOut = Web.page();
        Assert.assertTrue(signedOut.request().post(Web.URL + "/load-file/preview").text().contains("signIn.login"), "signed out");
    }

    @Test(description = "A refused entry row is placed by its number in its table", testName = "18738e42-d704-4419-a44a-38778c6a716a", priority = 12, groups = "UC-071")
    public void aRefusedEntryRowIsPlacedByItsNumberInItsTable() {
        Web.atHome(Ledger.withNoEntries());
        final @NotNull String day = LocalDate.now().minusDays(1).toString();
        final @NotNull FilePayload file = projectFile("\"columns\":[{\"name\":\"التكلفة\",\"holds\":\"entryAmount\",\"showInReports\":true}],"
                + "\"categories\":[{\"name\":\"\",\"isRevenue\":false,\"items\":[{\"name\":\"الحراسة\",\"side\":\"expenses\",\"tables\":[{\"name\":\"الحراسة\","
                + "\"columns\":[{\"name\":\"التكلفة\"}],\"rows\":[{\"التاريخ\":\"" + day + "\",\"الوصف\":\"Night guard\",\"الحساب\":\"Bank\",\"التكلفة\":75},"
                + "{\"التاريخ\":\"" + day + "\",\"الوصف\":\"Day guard\",\"الحساب\":\"Nowhere\",\"التكلفة\":60}]}]}]}]");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(file);
        assertThat(element("loadFile.place.0")).hasText("الحراسة · الحراسة · #2");
    }

    @Test(description = "A file naming its periodic report says its number once loaded", testName = "e695ac58-0893-4d6b-a6d8-a1031242713a", priority = 13, groups = "UC-071")
    public void aFileNamingItsPeriodicReportSaysItsNumberOnceLoaded() {
        Web.atHome(Ledger.withNoEntries());
        final @NotNull String day = LocalDate.now().minusDays(1).toString();
        final @NotNull FilePayload file = projectFile("\"report\":{\"number\":3,\"date\":\"" + day + "\",\"time\":\"10:00\"}," + "\"columns\":[{\"name\":\"التكلفة\",\"holds\":\"entryAmount\",\"showInReports\":true}],"
                + "\"categories\":[{\"name\":\"\",\"isRevenue\":false,\"items\":[{\"name\":\"الحراسة\",\"side\":\"expenses\",\"tables\":[{\"name\":\"الحراسة\","
                + "\"columns\":[{\"name\":\"التكلفة\"}],\"rows\":[{\"التاريخ\":\"" + day + "\",\"الوصف\":\"Night guard\",\"الحساب\":\"Bank\",\"التكلفة\":75}]}]}]}]");
        fromMoreInfo("importFile");
        element("loadFile.file").setInputFiles(file);
        element("loadFile.confirm").click();
        assertThat(element("loadFile.done")).containsText(Words.of("ar", "projects.loadFileDone").replace("{0}", "1").replace("{1}", "1").replace("{2}", "3"));
    }

    @Test(description = "Archive and Retrieve stand gray saying they need every table once a table is unticked for the person", testName = "967fbe84-daed-4ab3-a436-bad71a31852f", priority = 14,
            groups = "UC-073")
    public void archiveAndRetrieveStandGraySayingTheyNeedEveryTableOnceATableIsUntickedForThePerson() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull People.Person person = People.in(kept, "archiveProject", "retrieveProject");
        Web.on(kept, person, "projectInfo");
        assertThat(element("projectInfo.retrieve")).isEnabled();
        People.untick(kept, person, Ledger.excavationTable(kept));
        final @NotNull Page page = Web.on(kept, person, "projectInfo");
        for (final @NotNull String button : List.of("projectInfo.archive", "projectInfo.retrieve")) {
            assertThat(element(button)).isDisabled();
            assertThat(element(button)).hasAttribute("title", Words.of("ar", "permissions.needsEveryTable"));
        }
        Assert.assertEquals(page.request().get(Web.URL + "/project-file/archive").status(), 404);
    }

    @Test(description = "redix-api #232, the one rule for gzip both ways: a project file whose upload is over 1 KB is sent gzipped, previewed and imported as before",
            testName = "70b0bcef-4089-4e50-b13f-d2af680e3c82", priority = 15, groups = "UC-071")
    public void aProjectFileOver1KbIsSentGzippedAndImportsAsBefore() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        final @NotNull String categories = IntStream.rangeClosed(1, 40).mapToObj(number -> "{\"name\":\"Category " + number + "\",\"isRevenue\":false,\"items\":[]}")
                .collect(Collectors.joining(","));
        final @NotNull FilePayload file = projectFile("\"categories\":[" + categories + "]");
        final @NotNull String added = Words.of("ar", "projects.importPart.categories").replace("{0}", "40");
        fromMoreInfo("importFile");
        final @NotNull Request preview = page.waitForRequest(Web.URL + "/load-file/preview", () -> element("loadFile.file").setInputFiles(file));
        assertThat(element("loadFile.question")).containsText(added);
        final @NotNull Request imported = page.waitForRequest(Web.URL + "/load-file/import", () -> element("loadFile.confirm").click());
        assertThat(element("loadFile.done")).containsText(added);
        Assert.assertEquals(preview.headerValue("content-encoding"), "gzip", "the preview");
        Assert.assertEquals(imported.headerValue("content-encoding"), "gzip", "the import");
    }

    @Test(description = "redix-api #232, the one rule for gzip both ways: an upload of 1 KB or less, a small project file, is sent as it is and previewed as before",
            testName = "bbc0759d-dc60-4cc2-b007-d6488cadf4d3", priority = 16, groups = "UC-071")
    public void anUploadOf1KbOrLessIsSentAsItIs() {
        final @NotNull Page page = Web.atHome(Ledger.withNoEntries());
        fromMoreInfo("importFile");
        final @NotNull Request preview = page.waitForRequest(Web.URL + "/load-file/preview", () -> element("loadFile.file").setInputFiles(projectFile("")));
        assertThat(element("loadFile.question")).hasText(Words.of("ar", "projects.importNothing"));
        Assert.assertNull(preview.headerValue("content-encoding"), "sent as it is");
    }
}
