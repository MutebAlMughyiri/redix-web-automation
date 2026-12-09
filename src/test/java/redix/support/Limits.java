// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import io.restassured.common.mapper.TypeRef;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** The limits the API's checks hold to, as its GET /config answers them (redix-api #107 R8): a case checks a field against the API's own number. */
public final class Limits {
    private Limits() {
    }

    /** The API's number under key, such as nameMaxLength. */
    public static @NotNull String of(final @NotNull String key) {
        if (!Config.VALUES.containsKey(key)) {
            throw new AssertionError("GET /config names no " + key);
        }
        return Config.VALUES.get(key);
    }

    /** GET /config, read the first time a limit is asked for. */
    private static final class Config {
        private static final @NotNull Map<String, String> VALUES = given(Api.anonymous()).get("/config").then().statusCode(200).extract().as(new TypeRef<Map<String, String>>() {});
    }
}
