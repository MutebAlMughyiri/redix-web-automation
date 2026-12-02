// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redixweb;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;
import org.testng.annotations.Test;
import redix.support.Api;
import redix.support.Ledger;
import redix.support.People;
import redix.support.Web;
import redix.support.Words;

import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;
import static redix.support.Web.element;

/** The web's Templates (redix-api #111, UC-074): a person's private copies of a structure, on Shared settings, for new managers made through the API. */
public class TemplatesTest {
    /** The default template, everyone's (access.DefaultTemplate). */
    private static final @NotNull String DEFAULT = "f11ea9ed-0623-ebf7-abff-3f4e8714248a";

    /** Signs kept's manager in and opens Shared settings > Templates. */
    private static @NotNull Page onTemplates(final @NotNull Ledger.Kept kept) {
        final @NotNull Page page = Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        Web.openSettings();
        element("sharedSettings.templates").click();
        assertThat(element("templates.title")).isVisible();
        return page;
    }

    /** A template named name, made for kept's manager through the API: its id. */
    private static @NotNull String templateOf(final @NotNull Ledger.Kept kept, final @NotNull String name) {
        return given(Api.as(People.token(kept.manager()))).body(Map.of("name", name)).post("/templates").then().statusCode(201).extract().path("id");
    }

    /** Types name into New template and saves it. */
    private static void newTemplate(final @NotNull String name) {
        element("templates.add").click();
        element("templates.field").fill(name);
        element("templates.formSave").click();
    }

    /** The listed names that read name. */
    private static @NotNull Locator named(final @NotNull Page page, final @NotNull String name) {
        return page.locator("[id^='templates.name.']").filter(new Locator.FilterOptions().setHasText(name));
    }

    @Test(description = "Templates lists the default for everyone, then the person's own", testName = "22113f61-0980-48f5-8f01-e8597432342a", priority = 1)
    public void templatesListsTheDefaultForEveryoneThenThePersonsOwn() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String own = templateOf(kept, "Template A");
        final @NotNull Page page = onTemplates(kept);
        assertThat(page.locator("[id^='templates.row.']").first()).hasId("templates.row." + DEFAULT);
        assertThat(element("templates.name." + DEFAULT)).hasText(Words.of("ar", "templates.default"));
        assertThat(element("templates.counts." + DEFAULT)).isVisible();
        assertThat(element("templates.name." + own)).containsText("Template A");
        assertThat(element("templates.empty")).hasCount(0);
    }

    @Test(description = "New template starts as a copy of the default", testName = "06970cf2-5adb-48f0-acbd-a87d98a0da51", priority = 2)
    public void newTemplateStartsAsACopyOfTheDefault() {
        final @NotNull Page page = onTemplates(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("templates.empty")).hasText(Words.of("ar", "templates.empty"));
        element("templates.add").click();
        element("templates.field").fill("");
        assertTrue(Web.refuses("templates.field"), "a blank name");
        element("templates.field").fill("Template B");
        element("templates.formSave").click();
        assertThat(named(page, "Template B")).hasCount(1);
        assertThat(element("templates.empty")).hasCount(0);
        assertThat(page.locator("[id^='templates.counts.']").last()).hasText(element("templates.counts." + DEFAULT).textContent());
    }

    @Test(description = "A person's two templates cannot share a name", testName = "780ffadd-8194-4fe1-a804-b0c78e4b2ab4", priority = 3)
    public void aPersonsTwoTemplatesCannotShareAName() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        templateOf(kept, "Template C");
        final @NotNull Page page = onTemplates(kept);
        newTemplate("Template C");
        assertThat(element("templates.formRefusal")).hasText(Words.of("ar", "templates.templateNameTaken"));
        assertThat(named(page, "Template C")).hasCount(1);
    }

    @Test(description = "Rename changes the template's name", testName = "3e9c14c3-de53-462b-a543-8bfd22e5ac32", priority = 4)
    public void renameChangesTheTemplatesName() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String id = templateOf(kept, "Template D");
        onTemplates(kept);
        element("templates.rename." + id).click();
        assertThat(element("templates.field")).hasValue("Template D");
        element("templates.field").fill("Template E");
        element("templates.formSave").click();
        assertThat(element("templates.name." + id)).containsText("Template E");
    }

    @Test(description = "Delete asks first, then removes the template", testName = "96c89351-9bc1-435f-8322-98a20d6bc9ec", priority = 5)
    public void deleteAsksFirstThenRemovesTheTemplate() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String id = templateOf(kept, "Template F");
        onTemplates(kept);
        element("templates.delete." + id).click();
        assertThat(element("templates.question")).containsText("Template F");
        assertThat(element("templates.row." + id)).isVisible();
        element("templates.formSave").click();
        assertThat(element("templates.row." + id)).hasCount(0);
    }

    @Test(description = "A template opens in the shell with its structure only", testName = "73b76b22-1f4d-4148-97cf-5531176ed06c", priority = 6)
    public void aTemplateOpensInTheShellWithItsStructureOnly() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        final @NotNull String id = templateOf(kept, "Template G");
        onTemplates(kept);
        element("templates.name." + id).click();
        assertThat(element("categories.title")).isVisible();
        assertThat(element("web.item.categories")).isVisible();
        assertThat(element("web.item.entries")).hasCount(0);
        assertThat(element("web.item.reports")).hasCount(0);
    }

    @Test(description = "More info saves the project as a template", testName = "6ba2cae3-945d-409c-8f8d-4a938b3e2501", priority = 7)
    public void moreInfoSavesTheProjectAsATemplate() {
        final @NotNull Ledger.Kept kept = Ledger.withEntries(List.of(), List.of());
        Web.page();
        Web.signIn(kept.manager().username(), People.PASSWORD);
        element("projects.card." + kept.projectId()).click();
        Web.openItem("projectInfo");
        element("projectInfo.saveAsTemplate").click();
        assertThat(element("projectInfo.saveAsTemplateHint")).hasText(Words.of("ar", "templates.saveAsHint"));
        element("projectInfo.field").fill("Template H");
        element("projectInfo.formSave").click();
        assertThat(element("projectInfo.notice")).containsText("Template H");
        final @NotNull List<String> names = given(Api.as(People.token(kept.manager()))).get("/templates").then().statusCode(200).extract().jsonPath().getList("name");
        assertTrue(names.contains("Template H"), "the templates: " + names);
    }

    @Test(description = "Another person's templates are neither listed nor opened", testName = "9748892f-a28e-486c-980e-690beb58f835", priority = 8)
    public void anotherPersonsTemplatesAreNeitherListedNorOpened() {
        final @NotNull String id = templateOf(Ledger.withEntries(List.of(), List.of()), "Template I");
        final @NotNull Page page = onTemplates(Ledger.withEntries(List.of(), List.of()));
        assertThat(element("templates.row." + id)).hasCount(0);
        assertEquals(page.request().post(Web.URL + "/template/" + id).status(), 404, "opening another person's template");
    }
}
