// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * What the Dev server would have sent: it keeps each email as a file in its folder instead (redix-api #127 D7), named in the order sent, each of
 * its template's variables on a line as NAME: value (redix-api #124 D9). A code's email carries CODE; a notice the bell told may arrive at any
 * moment after the change that told it, so what reads codes reads only the emails carrying one.
 * REDIX_EMAIL_FOLDER is that folder, the server's REDIX_Email__Folder.
 */
public final class Emails {
    private static final @NotNull Pattern CODE = Pattern.compile("^CODE: (\\d{4})$", Pattern.MULTILINE);

    private static final @NotNull Path FOLDER = Path.of(System.getenv().getOrDefault("REDIX_EMAIL_FOLDER", "emails"));

    private Emails() {
    }

    /** The file name of the last email kept, which every later one's comes after, as the server names them in the order sent; "" for an empty folder. */
    public static @NotNull String last() {
        final @NotNull List<String> names = names();
        return names.isEmpty() ? "" : names.getLast();
    }

    /**
     * The first email carrying a code to address after the one named last, waited for up to ten seconds: the API answers before it makes and sends a code
     * (redix-api #190 R6), so the email arrives after the answer.
     */
    public static @NotNull String next(final @NotNull String address, final @NotNull String last) {
        final long until = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < until) {
            final @NotNull List<String> emails = codesTo(address, last);
            if (!emails.isEmpty()) {
                return emails.getFirst();
            }
            try {
                Thread.sleep(50);
            } catch (final InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new AssertionError("no email reached " + address + " within ten seconds");
    }

    private static @NotNull List<String> codesTo(final @NotNull String address, final @NotNull String last) {
        return names().stream().filter(name -> name.compareTo(last) > 0).map(name -> read(FOLDER.resolve(name))).filter(text -> text.startsWith("To: " + address + "\n"))
                .filter(text -> CODE.matcher(text).find()).toList();
    }

    private static @NotNull List<String> names() {
        try (final Stream<Path> files = Files.list(FOLDER)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        } catch (final IOException listing) {
            throw new UncheckedIOException(listing);
        }
    }

    /** The four-digit code email carries. */
    public static @NotNull String codeIn(final @NotNull String email) {
        final @NotNull Matcher code = CODE.matcher(email);
        return Optional.of(code).filter(Matcher::find).map(found -> found.group(1)).orElseThrow(() -> new AssertionError("no code in " + email));
    }

    /** A code of four digits that is not code, to be refused. */
    public static @NotNull String wrongCode(final @NotNull String code) {
        return code.equals("0000") ? "1111" : "0000";
    }

    private static @NotNull String read(final @NotNull Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (final IOException reading) {
            throw new UncheckedIOException(reading);
        }
    }
}
