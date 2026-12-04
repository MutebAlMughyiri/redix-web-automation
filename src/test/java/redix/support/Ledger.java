// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import io.restassured.path.json.JsonPath;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;

/**
 * A project with entries in it, for the web's Entries cases (redix-api #166): started through the API by a new manager of its own, approved by
 * the admin, with a bank account, an item and entries recorded by the manager, as the app records them.
 */
public final class Ledger {
    private Ledger() {
    }

    /** The manager of the project, its id, and its entries' ids, newest last. */
    public record Kept(@NotNull People.Person manager, @NotNull String projectId, @NotNull List<String> entryIds) {
    }

    /** The days kept's project takes an entry or a transfer on (BR-12): from its start to its today, counted in its own time zone and never by
     *  the clock of the machine running the case. */
    public record Days(@NotNull LocalDate start, @NotNull LocalDate today) {
    }

    /** kept's project's days, as its manager's GET /projects answers its start and its time zone. */
    public static @NotNull Days daysOf(final @NotNull Kept kept) {
        final @NotNull String project = "find { it.id == '" + kept.projectId() + "' }.";
        final @NotNull JsonPath projects = given(Api.as(People.token(kept.manager()))).get("/projects").then().statusCode(200).extract().jsonPath();
        return new Days(LocalDate.parse(projects.getString(project + "startDate")), LocalDate.now(ZoneId.of(projects.getString(project + "timeZone"))));
    }

    /** A new manager's approved project, as started holds it: its manager and token, its path, its Excavation item, that item's table, its bank account and first payment method. */
    private record Started(@NotNull People.Person manager, @NotNull String projectId, @NotNull String token, @NotNull String path, @NotNull String item,
                           @NotNull String table, @NotNull String account, @NotNull String method) {
    }

    /** A new manager's project, approved and given projectfiles/tables.json, whose Excavation has one table, a bank account and a payment method, شبكة: a
     *  project starts with no item (redix-api #193 R34). */
    private static @NotNull Started started() {
        final @NotNull Kept empty = empty();
        final @NotNull People.Person manager = empty.manager();
        final @NotNull String token = People.token(manager);
        final @NotNull String projectId = empty.projectId();
        final @NotNull String path = "/projects/" + projectId;
        given(Api.as(token)).contentType("multipart/form-data").multiPart("file", "tables.json", tables(), "application/json").post(path + "/project-file").then().statusCode(200);
        given(Api.as(token)).body(Map.of("name", "Bank", "type", "bank")).post(path + "/accounts").then().statusCode(200);
        given(Api.as(token)).body(Map.of("name", "شبكة")).post(path + "/payment-methods").then().statusCode(200);
        final @NotNull JsonPath offered = given(Api.as(token)).get(path + "/entry-tables").then().statusCode(200).extract().jsonPath();
        final @NotNull String excavation = "collectMany { it.items }.find { it.name == 'Excavation' }.";
        return new Started(manager, projectId, token, path, offered.getString(excavation + "id"), offered.getString(excavation + "tables[0].id"),
                given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.type == 'bank' }.id"),
                given(Api.as(token)).get(path + "/payment-methods").then().statusCode(200).extract().path("[0].id"));
    }

    /** A new manager's approved project, holding nothing yet (redix-api #193 R34, R43). */
    public static @NotNull Kept empty() {
        final @NotNull People.Person manager = People.newcomer();
        final @NotNull String projectId = given(Api.as(People.token(manager))).body(Map.of("name", "Project " + People.tag(), "startDate", LocalDate.now().minusDays(30).toString(),
                        "units", List.of("A1"), "description", "")).post("/projects").then().statusCode(201).extract().path("id");
        given(Api.asAdmin()).post("/projects/" + projectId + "/approve").then().statusCode(200);
        return new Kept(manager, projectId, List.of());
    }

    /** The project file every project of the cases is given. */
    private static byte @NotNull [] tables() {
        try (final InputStream file = Ledger.class.getResourceAsStream("/projectfiles/tables.json")) {
            if (file == null) {
                throw new AssertionError("no projectfiles/tables.json");
            }
            return file.readAllBytes();
        } catch (final IOException reading) {
            throw new UncheckedIOException(reading);
        }
    }

    /** A new manager's approved project with approved entries of the amounts approved, then entries of the amounts waiting, sent for approval, each a day
     *  after the one before and none before the project's start, thirty days ago. */
    public static @NotNull Kept withEntries(final @NotNull List<Integer> approved, final @NotNull List<Integer> waiting) {
        final @NotNull Started project = started();
        final @NotNull List<String> ids = new ArrayList<>();
        final @NotNull List<Integer> amounts = new ArrayList<>(approved);
        amounts.addAll(waiting);
        for (int k = 0; k < amounts.size(); k++) {
            final @NotNull String id = UUID.randomUUID().toString();
            given(Api.as(project.token())).body(Map.of("id", id, "itemId", project.item(), "tableId", project.table(), "date", LocalDate.now().minusDays(Math.min(30, amounts.size() - k)).toString(),
                    "amount", amounts.get(k), "movement", "plus", "accountId", project.account(), "paymentMethodId", project.method(), "description", "Payment " + (k + 1),
                    "submit", true)).post(project.path() + "/entries").then().statusCode(201);
            ids.add(id);
        }
        if (!approved.isEmpty()) {
            given(Api.as(project.token())).body(Map.of("entryIds", ids.subList(0, approved.size()))).post(project.path() + "/entries/approve").then().statusCode(200);
        }
        return new Kept(project.manager(), project.projectId(), ids);
    }

    /** A new manager's approved project with a contract of value to Contractor on its Excavation, and no entries. */
    public static @NotNull Kept withContract(final int value) {
        final @NotNull Started project = started();
        final @NotNull String supplier = given(Api.as(project.token())).body(Map.of("name", "Contractor")).post(project.path() + "/suppliers").then().statusCode(201)
                .extract().path("id");
        given(Api.as(project.token())).body(Map.of("supplierId", supplier, "itemId", project.item(), "setId", setId(project.token(), project.projectId(), "Payments"), "value", value, "isOpenValue", false))
                .post(project.path() + "/contracts").then().statusCode(200);
        return new Kept(project.manager(), project.projectId(), List.of());
    }

    /** A new manager's approved project with «رأس المال», a revenue item standing alone that shows its tables' shares, a table of it for each of partners. */
    public static @NotNull Kept withCapital(final @NotNull String... partners) {
        final @NotNull Started project = started();
        final @NotNull String set = setId(project.token(), project.projectId(), "أعمدة رأس المال");
        final @NotNull String item = given(Api.as(project.token())).body(Map.of("name", "رأس المال", "type", "revenue", "tables",
                        Stream.of(partners).map(partner -> Map.of("name", partner, "setId", set)).toList())).post(project.path() + "/items").then().statusCode(201)
                .extract().path("id");
        given(Api.as(project.token())).body(Map.of("isOn", true)).put(project.path() + "/items/" + item + "/table-percentages").then().statusCode(200);
        return new Kept(project.manager(), project.projectId(), List.of());
    }

    /** The id of the column set of kept's project named name. */
    public static @NotNull String setId(final @NotNull Kept kept, final @NotNull String name) {
        return setId(People.token(kept.manager()), kept.projectId(), name);
    }

    /** The id of the column set named name of the project whose id is projectId, read with token. */
    private static @NotNull String setId(final @NotNull String token, final @NotNull String projectId, final @NotNull String name) {
        return given(Api.as(token)).get("/projects/" + projectId + "/column-sets").then().statusCode(200).extract().path("find { it.name == '" + name + "' }.id");
    }

    /** Adds to kept's project an expense item named name, standing alone, with one table whose columns are the set named set. */
    public static void addTable(final @NotNull Kept kept, final @NotNull String name, final @NotNull String set) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "type", "expenses", "tables", List.of(Map.of("name", "", "setId", setId(kept, set)))))
                .post("/projects/" + kept.projectId() + "/items").then().statusCode(201);
    }

    /** Adds to kept's project a supplier named name. */
    public static void addSupplier(final @NotNull Kept kept, final @NotNull String name) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name)).post("/projects/" + kept.projectId() + "/suppliers").then().statusCode(201);
    }

    /** Removes the approved entry whose id is entryId from kept's project, its manager given the permission nobody starts with. */
    public static void removeApproved(final @NotNull Kept kept, final @NotNull String entryId) {
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String manager = given(Api.as(token)).get(path + "/users").then().statusCode(200).extract()
                .path("find { it.displayName == '" + kept.manager().displayName() + "' }.id");
        given(Api.as(token)).post(path + "/users/" + manager + "/permissions/removeApprovedEntries").then().statusCode(200);
        given(Api.as(token)).delete(path + "/entries/" + entryId).then().statusCode(200);
    }

    /** Finishes kept's project: nothing in it changes any more (AC-04.1). */
    public static void close(final @NotNull Kept kept) {
        given(Api.as(People.token(kept.manager()))).post("/projects/" + kept.projectId() + "/close").then().statusCode(200);
    }
}
