// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import org.jetbrains.annotations.NotNull;

import java.util.regex.Pattern;

/** A table's popup on Items (redix-api #196 R3, R8): the project's columns, each ticked in the table or not, and required or not. */
public final class TablePopup {
    private TablePopup() {
    }

    /** The row of the column named name. */
    public static @NotNull Locator column(final @NotNull Page page, final @NotNull String name) {
        return page.locator("tr[id^='table.column.']").filter(new Locator.FilterOptions().setHas(page.locator("td[id$='.name']",
                new Page.LocatorOptions().setHasText(Pattern.compile("^\\s*" + Web.literal(name))))));
    }

    /** The tick saying the column named name is in the table. */
    public static @NotNull Locator inTable(final @NotNull Page page, final @NotNull String name) {
        return column(page, name).locator("input[id$='.in.input']");
    }

    /** The tick saying the column named name is required. */
    public static @NotNull Locator required(final @NotNull Page page, final @NotNull String name) {
        return column(page, name).locator("input[id$='.required.input']");
    }
}
