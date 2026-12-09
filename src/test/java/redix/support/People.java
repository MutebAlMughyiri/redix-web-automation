// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import io.restassured.specification.RequestSpecification;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;

/**
 * The people a case signs in as on the web: each made fresh through the API, in a project of its own the admin made and approved, so no case leans
 * on another's login, as redix-api-automation's People makes them (UC-007).
 */
public final class People {
    /** The install the API's sign-ins here come from, a browser's own being its cookie (redix-api #190 D14). */
    private static final @NotNull String INSTALL = "web-automation";

    private People() {
    }

    /** Someone a case signs in as: their email and mobile, either of which signs them in, and the name the shell shows. */
    public record Person(@NotNull String email, @NotNull String mobile, @NotNull String displayName) {
    }

    /** Eight digits no other person of the run has, to make a name, an email and a mobile of. */
    public static @NotNull String tag() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999));
    }

    /** A person in a project of their own, reading it and holding what every member holds, no more. */
    public static @NotNull Person inAProject() {
        return in(project(), Api.asAdmin());
    }

    /** A new person in kept's project, reading it and holding what every member holds and permissions. */
    public static @NotNull Person in(final @NotNull Ledger.Kept kept, final @NotNull String... permissions) {
        return in(kept.projectId(), Api.as(token(kept.manager())), permissions);
    }

    /**
     * A new person in the project whose id is projectId, added by whoever asks asking, reading it and holding the seven every member holds, which
     * the form adding a person ticks, and permissions (redix-api #208 R5).
     */
    private static @NotNull Person in(final @NotNull String projectId, final @NotNull RequestSpecification asking, final @NotNull String... permissions) {
        final @NotNull String tag = tag();
        final @NotNull Person person = new Person("person" + tag + "@redix.test", "05" + tag, "Person " + tag);
        final @NotNull List<String> held = Stream.concat(Stream.of("seeSummary", "seeOthersEntries", "seeAccounts", "seeAccountHistory", "seeSuppliers",
                "seeContracts", "seeDocuments"), Stream.of(permissions)).toList();
        given(asking).body(Map.of("displayName", person.displayName(), "mobile", person.mobile(), "email", person.email(), "permissions", held,
                        "roleName", "")).post("/projects/" + projectId + "/users").then().statusCode(201);
        return person;
    }

    /** A person whose first code made their account, with a name and a mobile, in no project yet (redix-api #190 R19). */
    public static @NotNull Person newcomer() {
        final @NotNull String tag = tag();
        final @NotNull Person person = new Person("manager" + tag + "@redix.test", "05" + tag, "Manager " + tag);
        given(Api.as(token(person))).body(Map.of("displayName", person.displayName(), "mobile", person.mobile())).put("/me").then().statusCode(204);
        return person;
    }

    /** An access token of person, for what a case sets up as them before the page shows it. */
    public static @NotNull String token(final @NotNull Person person) {
        return token(person.email());
    }

    /** An access token of the account email holds, made when none does, signed in through the API with the code mailed to it (redix-api #190 R1). */
    static @NotNull String token(final @NotNull String email) {
        final @NotNull String last = Emails.last();
        given(Api.anonymous()).body(Map.of("login", email, "install", INSTALL)).post("/auth/email-code").then().statusCode(202);
        return given(Api.anonymous()).body(Map.of("login", email, "install", INSTALL, "code", Emails.codeIn(Emails.next(email, last))))
                .post("/auth/email-code/finish").then().statusCode(200).extract().path("accessToken");
    }

    /** A project the admin made and approved, with one unit (UC-006). */
    private static @NotNull String project() {
        final @NotNull String id = given(Api.asAdmin()).body(Map.of("name", "Project " + UUID.randomUUID().toString().substring(0, 8),
                "startDate", LocalDate.now().toString(), "units", List.of("A1"), "description", "")).post("/projects").then()
                .statusCode(201).extract().path("id");
        given(Api.asAdmin()).post("/projects/" + id + "/approve").then().statusCode(200);
        return id;
    }
}
