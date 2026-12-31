// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;
import org.testng.Assert;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.stream.IntStream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static redix.support.Web.element;
import static org.testng.Assert.assertEquals;

/** The web's Reports, a side's item reports and an item's report (redix-api #171, UC-053, UC-050), on a new manager's project made through the API. */
public class ReportsTest {
    @Test(description = "Issue report 1, asked first, lists report 1 and offers report 2", testName = "e9ba8cbe-e48c-47c3-b882-7efbb1123c01", priority = 1, groups = "UC-053")
    public void issueReport1AskedFirstListsReport1AndOffersReport2() {
        Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        assertThat(element("reports.noneIssued")).hasText(Words.of("ar", "reports.noneIssued"));
        element("reports.issue").click();
        assertThat(element("reports.askQuestion")).isVisible();
        element("reports.issueConfirm").click();
        assertThat(element("reports.notice")).hasText(Words.of("ar", "reports.issued"));
        assertThat(element("reports.periodic.1")).isVisible();
        assertThat(element("reports.issue")).containsText("2");
    }

    @Test(description = "An item holding one table opens on it at once, and the way back names neither its lone category nor the table", testName = "7b9e8311-1644-4299-867d-4f9a0eff8d47",
            priority = 2, groups = "UC-050")
    public void anItemOfOneTableOpensOnItAndTheWayBackNamesNeitherCategoryNorTable() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        openExcavation(page);
        assertThat(page.locator("tr[id^='itemReport.row.']").filter(new Locator.FilterOptions().setHasText("Payment 1")).first()).isVisible();
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(0);
        assertThat(element("itemReport.path.category")).hasCount(0);
        assertThat(element("itemReport.path.here")).hasCount(0);
        assertThat(page.locator("span[id='itemReport.path.item']")).hasText("Excavation");
    }

    @Test(description = "Expenses, from the side menu, folds its categories open onto their items; an item of several tables lists them under its category, and a table opens alone with its payments",
            testName = "806982f0-58f0-492f-9ce8-3084fa7e4e9a", priority = 11, groups = "UC-050")
    public void anItemOfSeveralTablesListsThemAndATableOpensAloneUnderItsCategory() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Ledger.addContractToExcavation(kept, "Finishing", 500);
        Ledger.addSheetToWorks(kept, "Concrete");
        final @NotNull Page page = Web.on(kept, "reports");
        openExcavation(page);
        assertThat(element("web.tab.itemReport.title")).hasText("Excavation");
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(2);
        assertThat(element("itemReport.path.category")).hasText("Works");
        page.locator("tr[id^='itemReport.table.']").first().click();
        assertThat(element("itemReport.path.item")).hasText("Excavation");
        assertThat(element("itemReport.path.here")).hasText("Excavation");
        assertThat(page.locator("tr[id^='itemReport.row.']").filter(new Locator.FilterOptions().setHasText("Payment 1")).first()).isVisible();
        element("itemReport.path.item").click();
        assertThat(page.locator("tr[id^='itemReport.table.']")).hasCount(2);
    }

    /** Expenses, opened from the side menu with its total, Works folded open, and Excavation's report. */
    private static void openExcavation(final @NotNull Page page) {
        Web.openItem("expenses");
        assertThat(element("itemReports.total")).hasText("100.00 \u20C1");
        final @NotNull Locator excavation = page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first();
        assertThat(excavation).isHidden();
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        excavation.click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "Report 1, once issued, opens with its expenses against the previous report", testName = "fcace67f-7155-4843-b16e-3f459e2a804a", priority = 3, groups = "UC-053")
    public void report1OnceIssuedOpensWithItsExpensesAgainstThePreviousReport() {
        Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).containsText("1");
        assertThat(element("periodicReport.difference")).hasText("100.00");
    }

    @Test(description = "Report 1 hands its PDF and its Excel", testName = "d14c3940-84ef-4331-9b97-9e8ebaf0d228", priority = 4, groups = "UC-054")
    public void report1HandsItsPdfAndItsExcel() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).isVisible();
        final @NotNull Download pdf = page.waitForDownload(() -> element("periodicReport.file.pdf").click());
        Assert.assertEquals(pdf.suggestedFilename(), "report-1.pdf");
        final @NotNull Download excel = page.waitForDownload(() -> element("periodicReport.file.excel").click());
        Assert.assertEquals(excel.suggestedFilename(), "report-1.xlsx");
    }

    @Test(description = "A report's PDF link stays busy, its ring turning, until the file the API makes has arrived", testName = "3c0718b7-6de0-4303-9433-a27f88a37116", priority = 27, groups = "UC-054")
    public void aReportsPdfLinkStaysBusyUntilItsFileHasArrived() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        final @NotNull Locator link = element("periodicReport.file.pdf");
        link.evaluate("link => new MutationObserver(() => { if (link.getAttribute('aria-busy') === 'true') link.dataset.wasBusy = 'yes' })"
                + ".observe(link, {attributes: true, attributeFilter: ['aria-busy']})");
        Assert.assertEquals(page.waitForDownload(link::click).suggestedFilename(), "report-1.pdf");
        assertThat(link).hasAttribute("data-was-busy", "yes");
        assertThat(link).not().hasAttribute("aria-busy", "true");
    }

    @Test(description = "A report's PDF refused after the page was drawn says why in the status bar, and its link is no longer busy", testName = "fd85e566-9166-4d71-a9ab-25004dbb6b97", priority = 28,
            groups = "UC-054")
    public void aReportsPdfRefusedAfterThePageWasDrawnSaysWhyAndItsLinkIsNoLongerBusy() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull People.Person person = People.in(kept, "seeReports", "generateReports", "downloadReports");
        Web.on(kept, person, "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).isVisible();
        People.take(kept, person, "downloadReports");
        element("periodicReport.file.pdf").click();
        assertThat(element("web.failure")).hasText(Words.of("ar", "web.forbidden"));
        assertThat(element("periodicReport.file.pdf")).not().hasAttribute("aria-busy", "true");
    }

    @Test(description = "Back on Expenses from an item's report, Expenses stays in front", testName = "117c7313-7171-4156-8402-64aee15b3f9e", priority = 5, groups = "UC-050")
    public void backOnExpensesFromAnItemsReportExpensesStaysInFront() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        Web.openItem("expenses");
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
        element("web.tab.expenses.title").click();
        assertThat(element("itemReports.total")).hasText("100.00 \u20C1");
        Web.idle();
        assertThat(element("web.tab.expenses")).hasAttribute("aria-selected", "true");
        assertThat(element("itemReport.title")).not().isAttached();
    }

    @Test(description = "An item's report, after a reload and Expenses, still shows its item", testName = "c24ba704-3b4d-4460-af7f-50e080db5bc0", priority = 6, groups = "UC-050")
    public void anItemsReportAfterAReloadAndExpensesStillShowsItsItem() {
        final @NotNull Page page = Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        Web.openItem("expenses");
        page.locator("[id^='itemReports.category.'][id$='.body']").filter(new Locator.FilterOptions().setHasText("Works")).click();
        page.locator("[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first().click();
        assertThat(element("itemReport.title")).hasText("Excavation");
        page.reload();
        assertThat(element("itemReport.title")).hasText("Excavation");
        element("web.tab.expenses.title").click();
        assertThat(element("itemReports.total")).isVisible();
        element("web.tab.itemReport.title").click();
        assertThat(element("itemReport.title")).hasText("Excavation");
    }

    @Test(description = "Reports, Issue and a report's files each ask their own permission, gray with its reason without it",
            testName = "3bf0bf72-3fee-46de-97c3-b0d3b6f5bfdb", priority = 7, groups = "UC-053")
    public void reportsIssueAndAReportsFilesEachAskTheirOwnPermissionGrayWithItsReasonWithoutIt() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, People.in(kept, "seeReports"), "reports");
        assertThat(element("reports.issue")).isDisabled();
        assertThat(element("reports.issue")).hasAttribute("title", Words.needs("generateReports"));
        Web.on(kept, People.in(kept, "seeReports", "generateReports"), "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.file.pdf")).isDisabled();
        assertThat(element("periodicReport.file.pdf")).hasAttribute("title", Words.needs("downloadReports"));
        final @NotNull Page page = Web.on(kept, People.in(kept, "seeReports", "downloadReports"), "reports");
        element("reports.periodic.1").click();
        Assert.assertEquals(page.waitForDownload(() -> element("periodicReport.file.pdf").click()).suggestedFilename(), "report-1.pdf");
        Web.atHome(kept, People.in(kept));
        assertThat(element("web.item.reports")).hasAttribute("aria-disabled", "true");
        assertThat(element("web.item.reports")).hasAttribute("title", Words.needs("seeReports"));
    }

    @Test(description = "A person who no longer sees a table still reads the periodic report whole", testName = "b0dd6b97-bc9f-44e2-9c13-5e666d9f41ae", priority = 8, groups = "UC-053")
    public void aPersonWhoNoLongerSeesATableStillReadsThePeriodicReportWhole() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        Web.on(kept, "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        assertThat(element("reports.periodic.1")).isVisible();
        final @NotNull People.Person person = People.in(kept, "seeReports");
        People.untick(kept, person, Ledger.excavationTable(kept));
        Web.on(kept, person, "reports");
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.title")).containsText("1");
        assertThat(element("periodicReport.difference")).hasText("100.00");
    }

    @Test(description = "An item reports row says its value in a money column the item prints written as money", testName = "a49f15f2-6dd4-4ee9-a12d-4727015d8c1b", priority = 9, groups = "UC-053")
    public void anItemReportsRowSaysItsValueInAMoneyColumnTheItemPrintsWrittenAsMoney() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String key = Ledger.withColumn(kept, "Unit cost", "money", false);
        final @NotNull String column = Ledger.columns(kept).getString("find { it.key == '" + key + "' }.id");
        given(Api.as(token)).body(Map.of("name", "Unit cost", "showInReports", true)).put(path + "/columns/" + column).then().statusCode(200);
        final @NotNull String entry = Ledger.sendableDraftWith(kept, Map.of(key, "1234.5"));
        given(Api.as(token)).post(path + "/entries/" + entry + "/submit").then().statusCode(200);
        given(Api.as(token)).body(Map.of("entryIds", List.of(entry))).post(path + "/entries/approve").then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "reports");
        openExcavation(page);
        assertThat(page.locator("th[id^='itemReport.rows.']").filter(new Locator.FilterOptions().setHasText("Unit cost"))).hasCount(1);
        assertThat(page.locator("td[id^='itemReport.row." + entry + ".']").filter(new Locator.FilterOptions().setHasText("1,234.50"))).hasCount(1);
    }

    @Test(description = "An item report's row says its value in a date column as the app writes a day", testName = "86e73e3b-0fc0-41f2-a56b-29458667585b", priority = 9,
            groups = "UC-053")
    public void anItemReportsRowSaysItsValueInADateColumnAsTheAppWritesADay() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String key = Ledger.withColumn(kept, "Handover day", "date", false);
        final @NotNull String column = Ledger.columns(kept).getString("find { it.key == '" + key + "' }.id");
        given(Api.as(token)).body(Map.of("name", "Handover day", "showInReports", true)).put(path + "/columns/" + column).then().statusCode(200);
        final @NotNull String entry = Ledger.sendableDraftWith(kept, Map.of(key, "2026-01-31"));
        given(Api.as(token)).post(path + "/entries/" + entry + "/submit").then().statusCode(200);
        given(Api.as(token)).body(Map.of("entryIds", List.of(entry))).post(path + "/entries/approve").then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "reports");
        openExcavation(page);
        final @NotNull Locator row = page.locator("td[id^='itemReport.row." + entry + ".']");
        assertThat(row.filter(new Locator.FilterOptions().setHasText("31.01.2026"))).hasCount(1);
        assertThat(row.filter(new Locator.FilterOptions().setHasText("2026-01-31"))).hasCount(0);
    }

    @Test(description = "A receipt's link in an item report's workbook opens its file without signing in, and a changed or unknown link is not found",
            testName = "326c89bf-3f82-4ea6-86ee-ea54d5c9dec0", priority = 10, groups = "UC-050")
    public void aReceiptsLinkInAnItemReportsWorkbookOpensItsFileWithoutSigningInAndAChangedOrUnknownLinkIsNotFound() throws Exception {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String invoice = given(Api.as(token)).contentType("multipart/form-data").multiPart("file", "invoice.pdf", "%PDF-1.4 invoice".getBytes(StandardCharsets.UTF_8),
                "application/pdf").post(path + "/attachments").then().statusCode(201).extract().path("id");
        given(Api.as(token)).body(Map.of("attachmentId", invoice)).post(path + "/entries/" + kept.entryIds().get(0) + "/invoice").then().statusCode(200);
        final @NotNull Page page = Web.on(kept, "reports");
        openExcavation(page);
        final @NotNull Download workbook = page.waitForDownload(() -> element("itemReport.file.excel").click());
        final @NotNull List<String> links = new ArrayList<>();
        try (final ZipFile book = new ZipFile(workbook.path().toFile())) {
            for (final @NotNull ZipEntry part : Collections.list(book.entries())) {
                if (part.getName().startsWith("xl/worksheets/_rels/")) {
                    final @NotNull String relationships = new String(book.getInputStream(part).readAllBytes(), StandardCharsets.UTF_8);
                    Pattern.compile("Target=\"([^\"]*/files/[^\"]*)\"").matcher(relationships).results().forEach(found -> links.add(found.group(1)));
                }
            }
        }
        Assert.assertEquals(links.size(), 1, "the receipt links in the workbook");
        final @NotNull String link = links.getFirst();
        final @NotNull String signed = link.substring(link.indexOf("/files/") + "/files/".length());
        final @NotNull Page nobody = Web.page();
        final @NotNull APIResponse receipt = nobody.request().get(link);
        Assert.assertEquals(receipt.status(), 200);
        Assert.assertEquals(receipt.text(), "%PDF-1.4 invoice");
        final @NotNull String changed = (signed.charAt(0) == 'A' ? "B" : "A") + signed.substring(1);
        Assert.assertEquals(nobody.request().get(Web.URL + "/files/" + changed).status(), 404);
        Assert.assertEquals(nobody.request().get(Web.URL + "/files/nothing").status(), 404);
    }

    @Test(description = "A report file of a kind, a format or a report there is none of is not found, and none outside a project", testName = "3aa80218-09ba-4552-ba73-6b22a400194f", priority = 12, groups = "UC-053")
    public void aReportFileOfAKindAFormatOrAReportThereIsNoneOfIsNotFoundAndNoneOutsideAProject() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull Page page = Web.atHome(kept);
        final @NotNull String item = Ledger.excavation(kept);
        for (final @NotNull String path : List.of("/report-file/sheet/" + item + "/pdf", "/report-file/item/" + item + "/docx",
                "/report-file/item/" + UUID.randomUUID() + "/pdf", "/report-file/periodic/1/pdf")) {
            Assert.assertEquals(page.request().get(Web.URL + path).status(), 404, path);
        }
        Assert.assertEquals(page.request().get(Web.URL + "/report-file/item/" + item + "/pdf").status(), 200);
        final @NotNull Page outsider = Web.page();
        Web.signIn(People.newcomer());
        Assert.assertEquals(outsider.request().get(Web.URL + "/report-file/item/" + item + "/pdf").status(), 404);
    }

    @Test(description = "The item reports' search keeps an item holding the text, and hides a category none holds", testName = "65c97603-4204-4296-b14b-5748f2764ad7", priority = 13, groups = "UC-050")
    public void theItemReportsSearchKeepsAnItemHoldingTheTextAndHidesACategoryNoneHolds() {
        final @NotNull Page page = Web.atHome(Ledger.withEntries(List.of(100), List.of()));
        Web.openItem("expenses");
        Web.openSearch("itemReports");
        element("itemReports.search").fill("Exca");
        assertThat(page.locator("tr[id^='itemReports.item.']").filter(new Locator.FilterOptions().setHasText("Excavation")).first()).isVisible();
        element("itemReports.search").fill("No such item");
        assertThat(page.locator("tbody[id^='itemReports.category.']")).hasCount(0);
    }

    @Test(description = "A periodic report lists the net cost, the profit, the capital and the distributions under the revenue with no partners' heading, and what waits on each side",
            testName = "e8903923-3b6a-45dd-8ae2-bf6df6cda28c", priority = 14, groups = "UC-053")
    public void aPeriodicReportListsTheCapitalAndTheDistributionsUnderTheRevenueAndWhatWaitsOnEachSide() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of(50));
        final @NotNull String partner = Ledger.addCapital(kept, "Partner A").getFirst();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String account = given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.type == 'bank' }.id");
        final @NotNull List<String> ids = new ArrayList<>();
        for (final int amount : List.of(900, 300)) {
            final @NotNull String id = UUID.randomUUID().toString();
            given(Api.as(token)).body(Map.of("id", id, "itemId", Ledger.builtIn(kept, "capitalItemId"), "tableId", partner, "date", LocalDate.now().minusDays(1).toString(),
                    "amount", amount, "movement", "plus", "accountId", account, "description", "Capital", "submit", true)).post(path + "/entries").then().statusCode(201);
            ids.add(id);
        }
        given(Api.as(token)).body(Map.of("entryIds", List.of(ids.get(0)))).post(path + "/entries/approve").then().statusCode(200);
        Web.on(kept, "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        assertThat(element("periodicReport.section.partners.title")).hasCount(0);
        assertThat(element("periodicReport.line.revenue.netCost")).hasText("100.00");
        assertThat(element("periodicReport.line.revenue.sales")).hasText("0.00");
        assertThat(element("periodicReport.line.revenue.netProfit")).hasText("(100.00)");
        assertThat(element("periodicReport.line.revenue.profitPercent")).hasText("-100.0000000000%");
        assertThat(element("periodicReport.line.partners.capital")).hasText("900.00");
        assertThat(element("periodicReport.line.partners.distributions")).hasText("0.00");
        assertThat(element("periodicReport.line.revenue.total")).hasText("0.00");
        assertThat(element("periodicReport.surplus")).hasText("800.00");
        assertThat(element("periodicReport.line.surplus.pendingExpenses.label")).hasText(Words.of("ar", "reports.pendingExpenses") + " (1)");
        assertThat(element("periodicReport.line.surplus.pendingExpenses")).hasText("50.00");
        assertThat(element("periodicReport.line.surplus.pendingPartners.label")).hasText(Words.of("ar", "reports.pendingPartnersEquity") + " (1)");
        assertThat(element("periodicReport.line.surplus.pendingPartners")).hasText("300.00");
        assertThat(element("periodicReport.line.surplus.pendingRevenue")).hasCount(0);
    }

    @Test(description = "Issue says the difference the latest count found and its day", testName = "8a561949-ffde-4f07-84d8-c9e7d9cb910d", priority = 15, groups = "UC-053")
    public void issueSaysTheDifferenceTheLatestCountFoundAndItsDay() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String bank = given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.name == 'Bank' }.id");
        given(Api.as(token)).body(Map.of("balances", List.of(Map.of("accountId", bank, "actualBalance", 150)))).post(path + "/reconciliations").then().statusCode(200);
        Web.on(kept, "reports");
        element("reports.issue").click();
        final @NotNull String saved = LocalDate.now(ZoneId.of("Asia/Riyadh")).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        assertThat(element("reports.askBalances")).containsText(saved);
        assertThat(element("reports.askBalances")).containsText("250.00");
    }

    @Test(description = "A periodic report shows each account as the approved entries say, their total, and the difference the latest count found on its day", testName = "3b1f44ea-dba4-498f-9523-693559202119",
            priority = 17, groups = "UC-053")
    public void aPeriodicReportShowsEachAccountAsTheApprovedEntriesSayTheirTotalAndTheDifferenceTheLatestCountFoundOnItsDay() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(100), List.of());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String bank = given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.name == 'Bank' }.id");
        given(Api.as(token)).body(Map.of("balances", List.of(Map.of("accountId", bank, "actualBalance", 150)))).post(path + "/reconciliations").then().statusCode(200);
        Web.on(kept, "reports");
        element("reports.issue").click();
        element("reports.issueConfirm").click();
        element("reports.periodic.1").click();
        final @NotNull String saved = LocalDate.now(ZoneId.of("Asia/Riyadh")).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        assertThat(element("periodicReport.line.accounts.0")).hasText("(100.00)");
        assertThat(element("periodicReport.line.accounts.total.label")).hasText(Words.of("ar", "reports.accountsTotal"));
        assertThat(element("periodicReport.line.accounts.total")).hasText("(100.00)");
        assertThat(element("periodicReport.line.surplus.reconciliation.label")).hasText(Words.of("ar", "reconciliations.difference") + " (" + saved + ")");
        assertThat(element("periodicReport.line.surplus.reconciliation")).hasText("250.00");
    }

    @Test(description = "Issue says no balances were saved yet while none were", testName = "c2e68ab1-feb4-40b7-9702-f72d50ae2309", priority = 16, groups = "UC-053")
    public void issueSaysNoBalancesWereSavedYetWhileNoneWere() {
        Web.on(Ledger.withEntries(List.of(100), List.of()), "reports");
        element("reports.issue").click();
        assertThat(element("reports.askBalances")).hasText(Words.of("ar", "reconciliations.never"));
    }
    /** The value Add entry's table list gives the first table of the first item kept's manager may enter into on side, as GET entry-tables answers. */
    private static @NotNull String firstTableOn(final @NotNull Ledger.Kept kept, final @NotNull String side) {
        final @NotNull String item = "collectMany { it.items }.find { it.side == '" + side + "' }.";
        final @NotNull JsonPath offered = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entry-tables")
                .then().statusCode(200).extract().jsonPath();
        return offered.getString(item + "id") + ":" + offered.getString(item + "tables[0].id");
    }

    /** Opens «رأس المال» from the side menu, once its title shows. */
    private static void openCapital() {
        Web.openItem("capital");
        assertThat(element("itemReport.title")).hasText("رأس المال");
    }

    @Test(description = "The capital's page has one Add entry at its top, none in its rows, opening on the first partner's table, its list the partners' tables alone",
            testName = "5a7aa652-5250-4d00-a4e8-d7f2cb8f9494", priority = 17, groups = "UC-050")
    public void theCapitalsPageHasOneAddEntryAtItsTopListingThePartnersTablesAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> tables = Ledger.addCapital(kept, "Partner A", "Partner B");
        final @NotNull String capital = Ledger.builtIn(kept, "capitalItemId");
        final @NotNull Page page = Web.atHome(kept);
        openCapital();
        assertThat(page.locator("tr[id^='itemReport.table.'] button")).hasCount(0);
        element("itemReport.addEntry").click();
        assertThat(element("addEntry.title")).isVisible();
        assertThat(element("addEntry.table")).hasValue(capital + ":" + tables.getFirst());
        assertThat(page.locator("[id='addEntry.table'] option[value='" + capital + ":" + tables.getLast() + "']")).hasCount(1);
        assertThat(page.locator("[id='addEntry.table'] option")).hasCount(2);
    }

    @Test(description = "A partner's own page opens Add entry on that partner's table alone", testName = "ad5df7b5-6117-426e-bbae-f06ad9758aee", priority = 18,
            groups = "UC-050")
    public void aPartnersOwnPageOpensAddEntryOnThatPartnersTableAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> tables = Ledger.addCapital(kept, "Partner A", "Partner B");
        tables.forEach(table -> Ledger.putIn(kept, table, 100));
        final @NotNull Page page = Web.atHome(kept);
        openCapital();
        element("itemReport.table." + tables.getLast()).click();
        assertThat(element("itemReport.title")).hasText("Partner B");
        element("itemReport.addEntry").click();
        final @NotNull String capital = Ledger.builtIn(kept, "capitalItemId");
        assertThat(element("addEntry.table")).hasValue(capital + ":" + tables.getLast());
        assertThat(page.locator("[id='addEntry.table'] option")).hasCount(1);
    }

    @Test(description = "Without recordPartnersEquity the capital's Add entry stands gray with the permission it needs, while the expenses' opens",
            testName = "62bdfc36-b3ba-4330-9127-f38c415e20ef", priority = 19, groups = "UC-050")
    public void withoutRecordPartnersEquityTheCapitalsAddEntryStandsGrayWhileTheExpensesOpens() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addCapital(kept, "Partner A");
        Web.atHome(kept, People.in(kept, "seePartnersEquity", "seeItemReports", "seeExpenses", "recordEntries"));
        openCapital();
        assertThat(element("itemReport.addEntry")).isDisabled();
        assertThat(element("itemReport.addEntry")).hasAttribute("title", Words.needs("recordPartnersEquity"));
        Web.openItem("expenses");
        assertThat(element("itemReports.addEntry")).isEnabled();
    }

    @Test(description = "The expenses' Add entry opens on the first expense table its caller may enter into, its list the expense tables alone",
            testName = "b6115153-b9b0-4754-886e-ff4f1ef47ded", priority = 20, groups = "UC-050")
    public void theExpensesAddEntryOpensOnTheFirstExpenseTableListingExpenseTablesAlone() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String capitalTable = Ledger.addCapital(kept, "Partner A").getFirst();
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("expenses");
        element("itemReports.addEntry").click();
        assertThat(element("addEntry.table")).hasValue(firstTableOn(kept, "expenses"));
        assertThat(page.locator("[id='addEntry.table'] option[value$=':" + capitalTable + "']")).hasCount(0);
    }

    @Test(description = "The home's Add entry still lists every table, the capital's beside the expenses'", testName = "d59d0172-f4ac-4a07-8fdd-43ad8224f70d", priority = 23,
            groups = "UC-050")
    public void theHomesAddEntryStillListsEveryTable() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String capitalTable = Ledger.addCapital(kept, "Partner A").getFirst();
        final @NotNull Page page = Web.atHome(kept);
        element("home.addEntry." + kept.projectId()).click();
        assertThat(element("addEntry.title")).isVisible();
        assertThat(page.locator("[id='addEntry.table'] option[value$=':" + capitalTable + "']")).hasCount(1);
        assertThat(page.locator("[id='addEntry.table'] option[value='" + firstTableOn(kept, "expenses") + "']")).hasCount(1);
    }

    @Test(description = "In a finished project every report page's Add entry stands gray saying the project is finished", testName = "66070ae7-5f10-4f96-b19d-f5703eca2628",
            priority = 21, groups = "UC-050")
    public void inAFinishedProjectEveryReportPagesAddEntryStandsGray() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addCapital(kept, "Partner A");
        Ledger.close(kept);
        Web.atHome(kept);
        openCapital();
        assertThat(element("itemReport.addEntry")).isDisabled();
        assertThat(element("itemReport.addEntry")).hasAttribute("title", Words.of("ar", "projects.projectFinished"));
        Web.openItem("expenses");
        assertThat(element("itemReports.addEntry")).isDisabled();
        assertThat(element("itemReports.addEntry")).hasAttribute("title", Words.of("ar", "projects.projectFinished"));
    }

    @Test(description = "With the first partner's table unticked for them, a person's Add entry on the capital opens on the second", testName = "2ea01499-b8b9-4aad-bd62-9255f1f13013",
            priority = 22, groups = "UC-050")
    public void withTheFirstPartnersTableUntickedAddEntryOnTheCapitalOpensOnTheSecond() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull List<String> tables = Ledger.addCapital(kept, "Partner A", "Partner B");
        final @NotNull People.Person person = People.in(kept, "seePartnersEquity", "seeItemReports", "recordPartnersEquity");
        People.untick(kept, person, tables.getFirst());
        Web.atHome(kept, person);
        openCapital();
        element("itemReport.addEntry").click();
        assertThat(element("addEntry.table")).hasValue(Ledger.builtIn(kept, "capitalItemId") + ":" + tables.getLast());
    }

    @Test(description = "«المبيعات» in the side menu stands gray without seeRevenue, and with it opens its report, whose Add entry lists its tables", testName = "6fdccbab-0016-4a6e-bc87-46716cf7e658",
            priority = 24, groups = "UC-050")
    public void salesInTheSideMenuStandsGrayWithoutSeeRevenueAndWithItOpensItsReport() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String villa = Ledger.addSalesTable(kept, "Villa 1");
        Web.atHome(kept, People.in(kept, "seeItemReports"));
        assertThat(element("web.item.sales")).hasAttribute("aria-disabled", "true");
        assertThat(element("web.item.sales")).hasAttribute("title", Words.needs("seeRevenue"));
        final @NotNull Page page = Web.atHome(kept);
        Web.openItem("sales");
        assertThat(element("itemReport.title")).hasText(Words.of("ar", "items.sales"));
        element("itemReport.addEntry").click();
        assertThat(page.locator("[id='addEntry.table'] option[value$=':" + villa + "']")).hasCount(1);
    }

    @Test(description = "The revenue's Add entry leaves out «المبيعات»'s tables, which have their own page: with them the only revenue tables, it stands gray",
            testName = "a97abacb-20d5-4f58-bfd3-668117e3237d", priority = 25, groups = "UC-050")
    public void theRevenuesAddEntryLeavesOutTheSalesTables() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        Ledger.addSalesTable(kept, "Villa 1");
        Web.atHome(kept);
        Web.openItem("revenue");
        assertThat(element("itemReports.addEntry")).isDisabled();
    }

    @Test(description = "Scrolling to the end of the periodic reports adds the reports after the last one shown, and the mark goes once none is left",
            testName = "02862c54-4823-4ef7-bd31-d60c074c88d1", priority = 26, groups = "UC-053")
    public void scrollingToTheEndOfThePeriodicReportsAddsTheReportsAfterTheLastOneShownAndTheMarkGoesOnceNoneIsLeft() {
        final @NotNull Ledger.Kept kept = Ledger.withNoEntries();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull List<String> numbers = IntStream.rangeClosed(1, People.NUMBER_OF_ROWS + 1).mapToObj(number -> "reports.periodic." + number).toList();
        for (int number = 1; number <= numbers.size(); number++) {
            given(Api.as(token)).queryParam("number", number).post("/projects/" + kept.projectId() + "/periodic-reports").then().statusCode(200);
        }
        final @NotNull Page page = Web.on(kept, "reports");
        Web.inAShortWindow();
        final @NotNull Locator rows = page.locator("tr[id^='reports.periodic.']");
        assertThat(rows).hasCount(People.NUMBER_OF_ROWS);
        Web.scrollToTheNextPageOf("reports");
        assertEquals(rows.evaluateAll("rows => rows.map(row => row.id)"), numbers.reversed());
        assertThat(element("reports.next")).hasCount(0);
    }
}
