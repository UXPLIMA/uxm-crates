package com.uxplima.crates.adapter.outbound.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

public final class Migrations {

    public static final String REPORT_FOLDER = "migrations";

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss").withZone(java.time.ZoneOffset.UTC);

    private final Path dataFolder;
    private final Path pluginsFolder;
    private final DraftWriter writer;
    private final Clock clock;
    private final Consumer<String> problems;
    private final List<MigrationSource> sources;

    public Migrations(Path dataFolder, Path pluginsFolder, DraftWriter writer, Clock clock, Consumer<String> problems) {
        this(
                dataFolder,
                pluginsFolder,
                writer,
                clock,
                problems,
                List.of(new ExcellentCratesSource(), new CrazyCratesSource(), new SpecializedCratesSource()));
    }

    public Migrations(
            Path dataFolder,
            Path pluginsFolder,
            DraftWriter writer,
            Clock clock,
            Consumer<String> problems,
            List<MigrationSource> sources) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.pluginsFolder = Objects.requireNonNull(pluginsFolder, "pluginsFolder");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.problems = Objects.requireNonNull(problems, "problems");
        this.sources = List.copyOf(Objects.requireNonNull(sources, "sources"));
    }

    public List<String> names() {
        List<String> names = new ArrayList<>(sources.size());
        for (MigrationSource source : sources) {
            names.add(source.id());
        }
        return List.copyOf(names);
    }

    public Optional<MigrationReport> run(String plugin) {
        Objects.requireNonNull(plugin, "plugin");
        String wanted = plugin.trim().toLowerCase(Locale.ROOT);
        for (MigrationSource source : sources) {
            if (source.id().equals(wanted)) {
                return Optional.of(migrate(source));
            }
        }
        return Optional.empty();
    }

    private MigrationReport migrate(MigrationSource source) {
        Path folder = pluginsFolder.resolve(source.folderName());
        if (!Files.isDirectory(folder)) {
            return MigrationReport.nothing(source.id());
        }
        MigrationSource.Read read = source.read(folder);
        List<String> notCarried = new ArrayList<>(dedupe(read.notCarried()));
        int crates = 0;
        for (CrateDraft draft : read.crates()) {
            if (writer.write(draft, source.folderName())) {
                crates++;
            } else {
                notCarried.add("the crate " + draft.id() + " was left alone: a file of that name is already here,"
                        + " or it held no reward this reader could carry");
            }
        }
        int keys = 0;
        for (KeyDraft draft : read.keys()) {
            if (writer.write(draft, source.folderName())) {
                keys++;
            } else {
                notCarried.add("the key " + draft.id() + " was left alone: a file of that name is already here");
            }
        }
        MigrationReport report = new MigrationReport(source.id(), crates, keys, notCarried);
        writeReport(report);
        return report;
    }

    private static List<String> dedupe(List<String> lines) {
        Set<String> seen = new LinkedHashSet<>(lines);
        return List.copyOf(seen);
    }

    public Path reportPath(MigrationReport report) {
        Objects.requireNonNull(report, "report");
        return dataFolder
                .resolve(REPORT_FOLDER)
                .resolve(report.plugin() + "-" + STAMP.format(clock.instant()) + ".txt");
    }

    private void writeReport(MigrationReport report) {
        Path file = reportPath(report);
        List<String> lines = new ArrayList<>();
        lines.add("Migration from " + report.plugin());
        lines.add("Crates written: " + report.crates());
        lines.add("Keys written: " + report.keys());
        lines.add("");
        lines.add("What did not come across. Every line below was in a file that was read, and nothing here");
        lines.add("uses it. A line that names a setting you care about is a line to write again by hand.");
        lines.add("");
        if (report.notCarried().isEmpty()) {
            lines.add("Nothing. Every value in every file that was read is now in a file of ours.");
        } else {
            lines.addAll(report.notCarried());
        }
        try {
            Files.createDirectories(Objects.requireNonNull(file.getParent(), "parent"));
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException unwritable) {
            problems.accept("the migration report " + file + " could not be written: " + unwritable.getMessage());
        }
    }
}
