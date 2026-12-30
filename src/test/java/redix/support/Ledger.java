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
import java.util.HashMap;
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

    /** How many entries of kept's project its manager sees, as the API counts them. */
    public static int entriesOf(final @NotNull Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/count").then().statusCode(200).extract().path("seen");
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
        return emptyOf(People.newcomer());
    }

    /** Another approved project of manager's, holding nothing yet: a person working in two projects (findings row 681). */
    public static @NotNull Kept emptyOf(final @NotNull People.Person manager) {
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

    /** A new manager's approved project with its tables and no entries yet. */
    public static @NotNull Kept withNoEntries() {
        return withEntries(List.of(), List.of());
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

    /** A new manager's approved project whose bank holds amount: an approved entry of amount on Excavation, its movement minus, money coming back. */
    public static @NotNull Kept withMoneyBack(final int amount) {
        final @NotNull Started project = started();
        final @NotNull String id = UUID.randomUUID().toString();
        given(Api.as(project.token())).body(Map.of("id", id, "itemId", project.item(), "tableId", project.table(), "date", LocalDate.now().minusDays(1).toString(),
                "amount", amount, "movement", "minus", "accountId", project.account(), "paymentMethodId", project.method(), "description", "Refund", "submit", true))
                .post(project.path() + "/entries").then().statusCode(201);
        given(Api.as(project.token())).body(Map.of("entryIds", List.of(id))).post(project.path() + "/entries/approve").then().statusCode(200);
        return new Kept(project.manager(), project.projectId(), List.of(id));
    }

    /** A new manager's approved project with a waiting entry of 100 for each of names, each naming a supplier of that name added for it, newest last. */
    public static @NotNull Kept withEntriesNaming(final @NotNull List<String> names) {
        final @NotNull Started project = started();
        final @NotNull List<String> ids = new ArrayList<>();
        for (final @NotNull String name : names) {
            final @NotNull String id = UUID.randomUUID().toString();
            final @NotNull Map<String, Object> entry = new HashMap<>(Map.of("id", id, "itemId", project.item(), "tableId", project.table(), "date", LocalDate.now().minusDays(1).toString(),
                    "amount", 100, "movement", "plus", "accountId", project.account(), "paymentMethodId", project.method(), "description", "Payment", "submit", true));
            entry.put("supplierId", given(Api.as(project.token())).body(Map.of("name", name)).post(project.path() + "/suppliers").then().statusCode(201).extract().path("id"));
            given(Api.as(project.token())).body(entry).post(project.path() + "/entries").then().statusCode(201);
            ids.add(id);
        }
        return new Kept(project.manager(), project.projectId(), ids);
    }

    /** A new manager's approved project with a contract named Earthworks of value on its Excavation, and no entries. */
    public static @NotNull Kept withContract(final int value) {
        return withContracts(value, List.of("Earthworks"));
    }

    /** A new manager's approved project with a contract of value for each of names on its Excavation, and no entries: each a table of the item ticking the
     *  agreement, the payment method and the attachment besides the fixed columns (redix-api #196 R3, #197). */
    public static @NotNull Kept withContracts(final int value, final @NotNull List<String> names) {
        final @NotNull Started project = started();
        final @NotNull List<Map<String, Object>> columns = ticked(project, "movement", "agreement", "paymentMethod", "file");
        for (final @NotNull String name : names) {
            given(Api.as(project.token())).body(Map.of("name", name, "isContract", true, "value", value, "columns", columns))
                    .post(project.path() + "/items/" + project.item() + "/tables").then().statusCode(201);
        }
        return new Kept(project.manager(), project.projectId(), List.of());
    }

    /** A new manager's approved project with «رأس المال», a revenue item standing alone that shows its tables' shares, a table of it for each of partners
     *  holding the fixed columns and the movement type (redix-api #211 D7). */
    public static @NotNull Kept withCapital(final @NotNull String... partners) {
        final @NotNull Started project = started();
        final @NotNull Kept kept = new Kept(project.manager(), project.projectId(), List.of());
        addCapital(kept, partners);
        return kept;
    }

    /** Adds to kept's built-in «رأس المال», as its manager, a table for each of partners holding the fixed columns and the movement type (redix-api
     *  #211 D7, #226 D11); the ids of the tables, in partners' order. */
    public static @NotNull List<String> addCapital(final @NotNull Kept kept, final @NotNull String... partners) {
        return addPartnersTables(kept, builtIn(kept, "capitalItemId"), Map.of(), partners);
    }

    /** Adds to kept's built-in «توزيعات الأرباح», as its manager, the table of partner, naming capitalTableId, its capital table (redix-api #226 D2); its id. */
    public static @NotNull String addDistribution(final @NotNull Kept kept, final @NotNull String partner, final @NotNull String capitalTableId) {
        return addPartnersTables(kept, builtIn(kept, "distributionsItemId"), Map.of("capitalTableId", capitalTableId), partner).getFirst();
    }

    /** amount kept's manager put into tableId, a partner's table of «رأس المال», from the project's bank, sent and approved; its id. */
    public static @NotNull String putIn(final @NotNull Kept kept, final @NotNull String tableId, final int amount) {
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String id = UUID.randomUUID().toString();
        given(Api.as(token)).body(Map.of("id", id, "itemId", builtIn(kept, "capitalItemId"), "tableId", tableId, "date", LocalDate.now().minusDays(1).toString(), "amount", amount,
                "movement", "plus", "description", "Capital", "submit", true, "accountId", given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract()
                        .path("find { it.type == 'bank' }.id"))).post(path + "/entries").then().statusCode(201);
        given(Api.as(token)).body(Map.of("entryIds", List.of(id))).post(path + "/entries/approve").then().statusCode(200);
        return id;
    }

    /** Turns kept's «تفعيل البيع» on or off as its manager, which shows or hides «البيع والربح» on the home (redix-api #229 D4). */
    public static void sells(final @NotNull Kept kept, final boolean sells) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("sells", sells)).put("/projects/" + kept.projectId() + "/sales").then().statusCode(200);
    }

    /** Adds to kept's built-in «المبيعات», as its manager, the table name ticking the movement type; its id (redix-api #229 D1). */
    public static @NotNull String addSalesTable(final @NotNull Kept kept, final @NotNull String name) {
        final @NotNull List<Map<String, Object>> movement = List.of(Map.of("columnId", columns(kept).getString("find { it.holds == 'movement' }.id"), "isRequired", false));
        return given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "columns", movement))
                .post("/projects/" + kept.projectId() + "/items/" + builtIn(kept, "salesItemId") + "/tables").then().statusCode(201).extract().path("id");
    }

    /** The id of kept's built-in item its project's view names under key, capitalItemId, distributionsItemId or salesItemId (redix-api #226 D0, #229 D1). */
    public static @NotNull String builtIn(final @NotNull Kept kept, final @NotNull String key) {
        return given(Api.as(People.token(kept.manager()))).get("/projects").then().statusCode(200).extract().path("find { it.id == '" + kept.projectId() + "' }." + key);
    }

    /** Adds to the built-in item itemId of kept a table for each of partners, ticking the movement type, with what of; their ids. */
    private static @NotNull List<String> addPartnersTables(final @NotNull Kept kept, final @NotNull String itemId, final @NotNull Map<String, Object> of, final @NotNull String... partners) {
        final @NotNull List<Map<String, Object>> movement = List.of(Map.of("columnId", columns(kept).getString("find { it.holds == 'movement' }.id"), "isRequired", false));
        final @NotNull List<String> ids = new ArrayList<>();
        for (final @NotNull String partner : partners) {
            final @NotNull Map<String, Object> body = new HashMap<>(of);
            body.putAll(Map.of("name", partner, "columns", movement));
            ids.add(given(Api.as(People.token(kept.manager()))).body(body).post("/projects/" + kept.projectId() + "/items/" + itemId + "/tables").then().statusCode(201)
                    .extract().path("id"));
        }
        return ids;
    }

    /** The columns of project's that hold holds, each ticked for a table and not required, as a table sends them (redix-api #196 R3). */
    private static @NotNull List<Map<String, Object>> ticked(final @NotNull Started project, final @NotNull String... holds) {
        final @NotNull JsonPath columns = given(Api.as(project.token())).get(project.path() + "/columns").then().statusCode(200).extract().jsonPath();
        return Stream.of(holds).map(kind -> Map.<String, Object>of("columnId", columns.getString("find { it.holds == '" + kind + "' }.id"), "isRequired", false)).toList();
    }

    /** Adds to kept's project a column named name holding holds, ticked in Excavation's table, required or not, and answers its key, which names its field
     *  on Add entry and its value on an entry (redix-api #196 R2, R3); a toggle takes the movement type's place, a table ticking one column that turns
     *  the amount below zero (findings row 517). */
    public static @NotNull String withColumn(final @NotNull Kept kept, final @NotNull String name, final @NotNull String holds, final boolean required) {
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String movement = columns(kept).getString("find { it.holds == 'movement' }.id");
        final @NotNull String columnId = given(Api.as(token)).body(Map.of("name", name, "holds", holds, "showInReports", false)).post(path + "/columns").then().statusCode(201)
                .extract().path("id");
        final @NotNull String item = excavation(kept);
        final @NotNull JsonPath table = given(Api.as(token)).get(path + "/items/" + item + "/tables").then().statusCode(200).extract().jsonPath();
        final @NotNull List<Map<String, Object>> columns = new ArrayList<>();
        for (final @NotNull Map<String, Object> ticked : table.<Map<String, Object>>getList("[0].columns")) {
            if (!(holds.equals("toggle") && movement.equals(ticked.get("columnId")))) {
                columns.add(Map.of("columnId", ticked.get("columnId"), "isRequired", ticked.get("isRequired")));
            }
        }
        columns.add(Map.of("columnId", columnId, "isRequired", required));
        given(Api.as(token)).body(Map.of("name", table.getString("[0].name"), "columns", columns)).put(path + "/items/" + item + "/tables/" + table.getString("[0].id"))
                .then().statusCode(200);
        return given(Api.as(token)).get(path + "/columns").then().statusCode(200).extract().path("find { it.id == '" + columnId + "' }.key");
    }

    /** Changes the waiting entry entryId of kept's project to amount through the API, as its manager, from the entry as it stands now: a change made
     *  while a form opened before it still holds the entry (the owner, 28 Dec 2026). */
    public static void changeAmount(final @NotNull Kept kept, final @NotNull String entryId, final int amount) {
        final @NotNull JsonPath read = entryOf(kept, entryId);
        final @NotNull Map<String, Object> body = new HashMap<>(Map.of("id", entryId, "itemId", read.getString("itemId"), "tableId", read.getString("tableId"),
                "date", read.getString("entry.entryDate"), "amount", amount, "movement", read.getString("entry.movement"), "accountId", read.getString("entry.accountId"),
                "paymentMethodId", read.getString("entry.paymentMethodId"), "description", read.getString("entry.description"), "submit", true));
        body.put("lastChange", read.getLong("lastChange"));
        given(Api.as(People.token(kept.manager()))).body(body).put("/projects/" + kept.projectId() + "/entries/" + entryId).then().statusCode(200);
    }

    /** The entry entryId of kept's project as its manager reads it through the API: its amount, and its last change (the owner, 28 Dec 2026). */
    public static @NotNull JsonPath entryOf(final @NotNull Kept kept, final @NotNull String entryId) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entries/" + entryId).then().statusCode(200).extract().jsonPath();
    }

    /** Records in Excavation's table of kept's project, as its manager, a draft of 100 giving values, by their columns' keys, and answers its id: no movement
     *  type, so it adds its amount whether the table asks one or not (redix-api #211 D2). */
    public static @NotNull String draftWith(final @NotNull Kept kept, final @NotNull Map<String, Object> values) {
        return draft(kept, values, Map.of());
    }

    /** As draftWith, a draft that can be sent: its movement type given, which Excavation's table requires. */
    public static @NotNull String sendableDraftWith(final @NotNull Kept kept, final @NotNull Map<String, Object> values) {
        return draft(kept, values, Map.of("movement", "plus"));
    }

    private static @NotNull String draft(final @NotNull Kept kept, final @NotNull Map<String, Object> values, final @NotNull Map<String, Object> movement) {
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String item = excavation(kept);
        final @NotNull String id = UUID.randomUUID().toString();
        final @NotNull Map<String, Object> body = new HashMap<>(Map.of("id", id, "itemId", item, "tableId", given(Api.as(token)).get(path + "/items/" + item + "/tables").then()
                .statusCode(200).extract().path("[0].id"), "date", LocalDate.now().minusDays(1).toString(), "amount", 100, "description", "Cement", "submit", false,
                "columnValues", values, "accountId", given(Api.as(token)).get(path + "/accounts").then().statusCode(200).extract().path("find { it.type == 'bank' }.id")));
        body.putAll(movement);
        given(Api.as(token)).body(body).post(path + "/entries").then().statusCode(201);
        return id;
    }

    /** Adds to kept's Works, as its manager, an expenses sheet called name with no table, and answers its id. */
    public static @NotNull String addSheetToWorks(final @NotNull Kept kept, final @NotNull String name) {
        final @NotNull String works = given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entry-tables").then().statusCode(200).extract()
                .path("find { it.name == 'Works' }.id");
        return addSheet(kept, works, name, "expenses");
    }

    /** Adds to kept, as its manager, the main category name, of the revenue when isRevenue, holding no sheet yet; its id. */
    public static @NotNull String addCategory(final @NotNull Kept kept, final @NotNull String name, final boolean isRevenue) {
        return given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "side", isRevenue ? "revenue" : "expenses")).post("/projects/" + kept.projectId() + "/categories").then()
                .statusCode(201).extract().path("id");
    }

    /** Adds to the main category categoryId of kept, as its manager, the sheet name on side, expenses or revenue, holding no table; its id. */
    public static @NotNull String addSheet(final @NotNull Kept kept, final @NotNull String categoryId, final @NotNull String name, final @NotNull String side) {
        return given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "side", side, "categoryId", categoryId, "tables", List.of()))
                .post("/projects/" + kept.projectId() + "/items").then().statusCode(201).extract().path("id");
    }

    /** Adds to kept's Excavation, as its manager, a contract called name of value with no payment, last among its tables, ticking no column of its own:
     *  a second table its report shows, since a contract with a value shows before any entry does. */
    public static void addContractToExcavation(final @NotNull Kept kept, final @NotNull String name, final int value) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name, "columns", List.of(), "isContract", true, "value", value))
                .post("/projects/" + kept.projectId() + "/items/" + excavation(kept) + "/tables").then().statusCode(201);
    }

    /** kept's project's columns, in their one order, as the API answers them (redix-api #196 R2). */
    public static @NotNull JsonPath columns(final @NotNull Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/columns").then().statusCode(200).extract().jsonPath();
    }

    /** The id of kept's Excavation. */
    public static @NotNull String excavation(final @NotNull Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entry-tables").then().statusCode(200).extract()
                .path("collectMany { it.items }.find { it.name == 'Excavation' }.id");
    }

    /** The id of the table of kept's Excavation its entries are recorded into. */
    public static @NotNull String excavationTable(final @NotNull Kept kept) {
        return given(Api.as(People.token(kept.manager()))).get("/projects/" + kept.projectId() + "/entry-tables").then().statusCode(200).extract()
                .path("collectMany { it.items }.find { it.name == 'Excavation' }.tables[0].id");
    }

    /** Adds to kept's project a supplier named name. */
    public static void addSupplier(final @NotNull Kept kept, final @NotNull String name) {
        given(Api.as(People.token(kept.manager()))).body(Map.of("name", name)).post("/projects/" + kept.projectId() + "/suppliers").then().statusCode(201);
    }

    /** Removes the approved entry whose id is entryId from kept's project, its manager given the permission nobody starts with. */
    public static void removeApproved(final @NotNull Kept kept, final @NotNull String entryId) {
        give(kept, "removeApprovedEntries");
        given(Api.as(People.token(kept.manager()))).delete("/projects/" + kept.projectId() + "/entries/" + entryId).then().statusCode(200);
    }

    /** Gives kept's manager permission in its project, such as one nobody starts with. */
    public static void give(final @NotNull Kept kept, final @NotNull String permission) {
        final @NotNull String path = "/projects/" + kept.projectId();
        final @NotNull String token = People.token(kept.manager());
        final @NotNull String manager = given(Api.as(token)).get(path + "/users").then().statusCode(200).extract()
                .path("find { it.displayName == '" + kept.manager().displayName() + "' }.id");
        given(Api.as(token)).post(path + "/users/" + manager + "/permissions/" + permission).then().statusCode(200);
    }

    /** Finishes kept's project: nothing in it changes any more (AC-04.1). */
    public static void close(final @NotNull Kept kept) {
        given(Api.as(People.token(kept.manager()))).post("/projects/" + kept.projectId() + "/close").then().statusCode(200);
    }
}
