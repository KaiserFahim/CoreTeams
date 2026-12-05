package dev.xf3d3.ultimateteams.core.migration;

import dev.xf3d3.ultimateteams.UltimateTeams;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;

/** Non-destructively seeds CoreTeams from the old UltimateTeams data folder on first startup. */
public final class LegacyDataMigrator {
    private LegacyDataMigrator() {}
    public static void prepare(UltimateTeams plugin) {
        Path target=plugin.getDataFolder().toPath();Path parent=target.getParent();if(parent==null)return;Path legacy=parent.resolve("UltimateTeams");if(!Files.isDirectory(legacy)||legacy.equals(target))return;
        try{Files.createDirectories(target);Path marker=target.resolve(".ultimateteams-imported");if(Files.exists(marker))return;Path backup=target.resolve("migration-backups").resolve(String.valueOf(Instant.now().toEpochMilli()));Files.createDirectories(backup);copyTree(legacy,backup.resolve("UltimateTeams"));
            List<String> files=List.of("UltimateTeamsData.db","UltimateTeamsData.h2.mv.db","config.yml","teamgui.yml","messages.yml","echest_backups.json");for(String name:files){Path source=legacy.resolve(name);if(!Files.exists(source))continue;Path destination=target.resolve(name);if(!Files.exists(destination)){Files.copy(source,destination,StandardCopyOption.COPY_ATTRIBUTES);
                // SQLite runs in WAL mode: un-checkpointed rows live in the -wal file, so it must travel with the .db
                if(name.equals("UltimateTeamsData.db"))for(String suffix:List.of("-wal","-shm")){Path sidecar=legacy.resolve(name+suffix);if(Files.exists(sidecar))Files.copy(sidecar,target.resolve(name+suffix),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.COPY_ATTRIBUTES);}}}
            Files.writeString(marker,"Imported non-destructively from "+legacy+" at "+Instant.now(),StandardOpenOption.CREATE_NEW);plugin.getLogger().info("Imported legacy UltimateTeams data; backup: "+backup);
        }catch(IOException ex){throw new IllegalStateException("CoreTeams aborted: could not safely back up/import UltimateTeams data",ex);}
    }

    private static void copyTree(Path source,Path destination)throws IOException{
        try(var paths=Files.walk(source)){paths.forEach(path->{try{if(Files.isSymbolicLink(path))return;Path relative=source.relativize(path),target=destination.resolve(relative);if(Files.isDirectory(path))Files.createDirectories(target);else Files.copy(path,target,StandardCopyOption.COPY_ATTRIBUTES);}catch(IOException ex){throw new UncheckedIOException(ex);}});}
        catch(UncheckedIOException ex){throw ex.getCause();}
    }
}
