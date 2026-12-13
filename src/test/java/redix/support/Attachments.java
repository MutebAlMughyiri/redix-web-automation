// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * The files the Dev server keeps on disk, each project's in its own folder. REDIX_ATTACHMENTS_FOLDER is that folder, the server's
 * REDIX_Attachments__Folder.
 */
public final class Attachments {
    private static final @NotNull Path FOLDER = Path.of(System.getenv().getOrDefault("REDIX_ATTACHMENTS_FOLDER", "attachments"));

    private Attachments() {
    }

    /** The names of the files kept for the project, none for a project that never kept one. */
    public static @NotNull List<String> of(final @NotNull String projectId) {
        final @NotNull Path folder = FOLDER.resolve(projectId);
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (final Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString()).toList();
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
