/*
 * Decompiled with CFR 0.152.
 */
package dev.xf3d3.ultimateteams.core.migration;

import dev.xf3d3.ultimateteams.UltimateTeams;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

public final class LegacyDataMigrator {
    private LegacyDataMigrator() {
    }

    public static void prepare(UltimateTeams plugin) {
        Path target = plugin.getDataFolder().toPath();
        Path parent = target.getParent();
        if (parent == null) {
            return;
        }
        Path legacy = parent.resolve("UltimateTeams");
        if (!Files.isDirectory(legacy, new LinkOption[0]) || legacy.equals(target)) {
            return;
        }
        try {
            Files.createDirectories(target, new FileAttribute[0]);
            Path marker = target.resolve(".ultimateteams-imported");
            if (Files.exists(marker, new LinkOption[0])) {
                return;
            }
            Path backup = target.resolve("migration-backups").resolve(String.valueOf(Instant.now().toEpochMilli()));
            Files.createDirectories(backup, new FileAttribute[0]);
            LegacyDataMigrator.copyTree(legacy, backup.resolve("UltimateTeams"));
            List<String> files = List.of("UltimateTeamsData.db", "UltimateTeamsData.h2.mv.db", "config.yml", "teamgui.yml", "messages.yml", "echest_backups.json");
            for (String name : files) {
                Path destination;
                Path source = legacy.resolve(name);
                if (!Files.exists(source, new LinkOption[0]) || Files.exists(destination = target.resolve(name), new LinkOption[0])) continue;
                Files.copy(source, destination, StandardCopyOption.COPY_ATTRIBUTES);
                if (!name.equals("UltimateTeamsData.db")) continue;
                for (String suffix : List.of("-wal", "-shm")) {
                    Path sidecar = legacy.resolve(name + suffix);
                    if (!Files.exists(sidecar, new LinkOption[0])) continue;
                    Files.copy(sidecar, target.resolve(name + suffix), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                }
            }
            Files.writeString(marker, (CharSequence)("Imported non-destructively from " + String.valueOf(legacy) + " at " + String.valueOf(Instant.now())), StandardOpenOption.CREATE_NEW);
            plugin.getLogger().info("Imported legacy UltimateTeams data; backup: " + String.valueOf(backup));
        }
        catch (IOException ex) {
            throw new IllegalStateException("CoreTeams aborted: could not safely back up/import UltimateTeams data", ex);
        }
    }

    private static void copyTree(Path source, Path destination) throws IOException {
        try (Stream<Path> paths = Files.walk(source, new FileVisitOption[0]);){
            paths.forEach(path -> {
                try {
                    if (Files.isSymbolicLink(path)) {
                        return;
                    }
                    Path relative = source.relativize((Path)path);
                    Path target = destination.resolve(relative);
                    if (Files.isDirectory(path, new LinkOption[0])) {
                        Files.createDirectories(target, new FileAttribute[0]);
                    } else {
                        Files.copy(path, target, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                }
                catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });
        }
        catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
    }
}

