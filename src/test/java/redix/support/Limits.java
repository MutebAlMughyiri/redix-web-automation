// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import io.restassured.common.mapper.TypeRef;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** The limits the API's checks hold to, as its GET /config answers them (redix-api #107 R8): a case checks a field against the API's own number. */
public final class Limits {
    private static Map<String, String> config;

    private Limits() {
    }

    /** The API's number under key, such as nameMaxLength, read once. */
    public static synchronized @NotNull String of(final @NotNull String key) {
        if (config == null) {
            config = given(Api.anonymous()).get("/config").then().statusCode(200).extract().as(new TypeRef<Map<String, String>>() {});
        }
        final String value = config.get(key);
        if (value == null) {
            throw new AssertionError("GET /config names no " + key);
        }
        return value;
    }
}
