package com.uxplima.crates.adapter.outbound;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import com.uxplima.crates.application.port.OpeningLog;
import com.uxplima.crates.domain.log.OpeningRecord;
import com.uxplima.uxmlib.config.DataFiles;
import org.slf4j.Logger;

public final class FileOpeningLog implements OpeningLog {

    private static final String DATE = "%date%";

    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;

    private final OpeningLog behind;
    private final Path dataFolder;
    private final PluginSettings settings;
    private final Logger logger;

    public FileOpeningLog(OpeningLog behind, Path dataFolder, PluginSettings settings, Logger logger) {
        this.behind = Objects.requireNonNull(behind, "behind");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public int pruneBefore(long millis) {
        return behind.pruneBefore(millis);
    }

    @Override
    public void record(OpeningRecord entry) {
        Objects.requireNonNull(entry, "entry");
        PluginSettings.LogSettings log = settings.current().log();
        if (log.toDatabase()) {
            behind.record(entry);
        }
        if (log.toFile()) {
            append(entry, log.fileTemplate());
        }
    }

    @Override
    public List<OpeningRecord> query(Filter filter) {
        return behind.query(filter);
    }

    @Override
    public int count(Filter filter) {
        return behind.count(filter);
    }

    static Path underData(Path dataFolder, String written) {
        Path relative = Path.of(written);
        if (relative.isAbsolute()
                || relative.getNameCount() < 2
                || relative.getName(0).toString().equals(DataFiles.FOLDER)) {
            return DataFiles.resolve(dataFolder, written);
        }
        return DataFiles.resolve(dataFolder, relative.getName(0).toString())
                .resolve(relative.subpath(1, relative.getNameCount()));
    }

    private void append(OpeningRecord entry, String template) {
        Path file = underData(
                dataFolder, template.replace(DATE, LocalDate.now(ZoneOffset.UTC).format(DAY)));
        String line = String.join(
                        "\t",
                        entry.at().toString(),
                        entry.player().toString(),
                        entry.crate().value(),
                        entry.reward().value(),
                        String.valueOf(entry.chance()))
                + System.lineSeparator();
        try {
            Path folder = file.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.writeString(file, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException unwritable) {
            logger.warn("Cannot write the crate log to {}", file, unwritable);
        }
    }
}
