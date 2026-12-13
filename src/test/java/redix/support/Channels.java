// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Whether this run's dev sends a mobile's code by Telegram beside the email (redix-api #215 D11), as dev-api.ps1 -Channels set it. Each channel case belongs
 * to the TestNG groups named for the runs it holds in: web-tests.ps1 -Channels runs one group, and every other run leaves them all out.
 */
public final class Channels {
    /** The run with Telegram on. */
    public static final @NotNull String TELEGRAM = "telegram";

    private Channels() {
    }

    /** The setting key dev-api.ps1 gave this run's dev, such as Telegram__Bot. */
    public static @NotNull String setting(final @NotNull String key) {
        return Optional.ofNullable(System.getenv("REDIX_" + key)).orElseThrow(() -> new AssertionError("REDIX_" + key + " is not set: run web-tests.ps1 -Channels"));
    }
}
