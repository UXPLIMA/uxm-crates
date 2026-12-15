package com.uxplima.crates.adapter.inbound;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.command.CommandSender;

import com.uxplima.crates.adapter.outbound.migration.MigrationReport;
import com.uxplima.crates.adapter.outbound.migration.Migrations;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.slf4j.Logger;

public final class MigrationPresenter {

    private final Migrations migrations;
    private final Messages messages;
    private final Scheduler scheduler;
    private final Runnable contentChanged;
    private final Logger logger;

    public MigrationPresenter(
            Migrations migrations, Messages messages, Scheduler scheduler, Runnable contentChanged, Logger logger) {
        this.migrations = Objects.requireNonNull(migrations, "migrations");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void migrate(CommandSender sender, String plugin) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(plugin, "plugin");
        scheduler.async(() -> {
            Optional<MigrationReport> report;
            try {
                report = migrations.run(plugin);
            } catch (RuntimeException failed) {
                logger.warn("The migration from {} failed", plugin, failed);
                scheduler.global(() -> messages.send(sender, Keys.MIGRATE_FAILED));
                return;
            }
            report.ifPresent(done -> contentChanged.run());
            scheduler.global(() -> present(sender, plugin, report));
        });
    }

    private void present(CommandSender sender, String plugin, Optional<MigrationReport> report) {
        if (report.isEmpty()) {
            messages.send(sender, Keys.MIGRATE_UNKNOWN, Text.placeholder("plugin", plugin));
            return;
        }
        MigrationReport done = report.get();
        if (done.isEmpty()) {
            messages.send(sender, Keys.MIGRATE_NOTHING, Text.placeholder("plugin", plugin));
            return;
        }
        messages.send(
                sender,
                Keys.MIGRATE_DONE,
                Text.placeholder("plugin", plugin),
                Text.placeholder("crates", String.valueOf(done.crates())),
                Text.placeholder("keys", String.valueOf(done.keys())));
        Path file = migrations.reportPath(done);
        messages.send(
                sender,
                Keys.MIGRATE_REPORT,
                Text.placeholder("count", String.valueOf(done.notCarried().size())),
                Text.placeholder("file", String.valueOf(file.getFileName())));
    }
}
