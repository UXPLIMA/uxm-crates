package com.uxplima.crates.adapter.outbound.migration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import com.uxplima.crates.domain.Identifiers;
import org.jspecify.annotations.Nullable;

public final class SourceFile {

    private final String name;
    private final YamlConfiguration yaml;
    private final @Nullable String broken;
    private final Set<String> read = new LinkedHashSet<>();

    private SourceFile(String name, YamlConfiguration yaml, @Nullable String broken) {
        this.name = name;
        this.yaml = yaml;
        this.broken = broken;
    }

    public static SourceFile of(File file) {
        Objects.requireNonNull(file, "file");
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (InvalidConfigurationException unparseable) {
            return new SourceFile(file.getName(), new YamlConfiguration(), reasonOf(unparseable));
        } catch (IOException missing) {
            return new SourceFile(file.getName(), new YamlConfiguration(), null);
        }
        return new SourceFile(file.getName(), yaml, null);
    }

    private static String reasonOf(InvalidConfigurationException unparseable) {
        String message = String.valueOf(unparseable.getMessage()).strip();
        int firstLine = message.indexOf('\n');
        return firstLine < 0 ? message : message.substring(0, firstLine);
    }

    public Optional<String> nothingRead() {
        if (broken != null) {
            return Optional.of(name + " could not be read as YAML, so nothing in it was carried: " + broken);
        }
        if (isEmpty()) {
            return Optional.of(name + " held nothing at all, so nothing was carried out of it");
        }
        return Optional.empty();
    }

    public String name() {
        return name;
    }

    public boolean isEmpty() {
        return yaml.getKeys(true).isEmpty();
    }

    public String string(String fallback, String... paths) {
        for (String path : paths) {
            read.add(path);
            String value = yaml.getString(path);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return fallback;
    }

    public double number(double fallback, String... paths) {
        for (String path : paths) {
            read.add(path);
            if (yaml.isSet(path) && yaml.get(path) instanceof Number found) {
                return found.doubleValue();
            }
        }
        return fallback;
    }

    public boolean flag(boolean fallback, String... paths) {
        for (String path : paths) {
            read.add(path);
            if (yaml.isBoolean(path)) {
                return yaml.getBoolean(path);
            }
        }
        return fallback;
    }

    public List<String> strings(String... paths) {
        for (String path : paths) {
            read.add(path);
            List<String> found = yaml.getStringList(path);
            if (!found.isEmpty()) {
                return List.copyOf(found);
            }
        }
        return List.of();
    }

    public List<String> childrenOf(String... paths) {
        for (String path : paths) {
            ConfigurationSection section = yaml.getConfigurationSection(path);
            if (section != null) {
                return List.copyOf(section.getKeys(false));
            }
        }
        return List.of();
    }

    public boolean has(String... paths) {
        for (String path : paths) {
            if (yaml.isSet(path)) {
                return true;
            }
        }
        return false;
    }

    public List<String> unread() {
        List<String> left = new ArrayList<>();
        for (String path : yaml.getKeys(true)) {
            if (yaml.isConfigurationSection(path) || wasRead(path)) {
                continue;
            }
            left.add(name + ": " + path + " = " + written(path));
        }
        return List.copyOf(left);
    }

    private boolean wasRead(String path) {
        if (read.contains(path)) {
            return true;
        }
        for (String taken : read) {
            if (path.startsWith(taken + ".")) {
                return true;
            }
        }
        return false;
    }

    private String written(String path) {
        Object value = yaml.get(path);
        String text = String.valueOf(value);
        return text.length() <= 80 ? text : text.substring(0, 77) + "...";
    }

    public static String idOf(String written) {
        Objects.requireNonNull(written, "written");
        String cleaned = written.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-");
        String cut = cleaned.length() > Identifiers.MAX_LENGTH ? cleaned.substring(0, Identifiers.MAX_LENGTH) : cleaned;
        String trimmed = cut.replaceAll("^-+", "").replaceAll("-+$", "");
        return trimmed.isEmpty() ? "migrated" : trimmed;
    }
}
