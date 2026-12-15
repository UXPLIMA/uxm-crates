package com.uxplima.crates.adapter.outbound.migration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SpecializedCratesSource implements MigrationSource {

    @Override
    public String id() {
        return "specializedcrates";
    }

    @Override
    public String folderName() {
        return "SpecializedCrates";
    }

    @Override
    public Read read(Path folder) {
        List<CrateDraft> crates = new ArrayList<>();
        List<KeyDraft> keys = new ArrayList<>();
        List<String> notCarried = new ArrayList<>();
        for (SourceFiles.Found found : SourceFiles.crateFiles(cratesFolderOf(folder))) {
            SourceFile file = found.read();
            if (file.nothingRead().isPresent()) {
                notCarried.add(file.nothingRead().orElseThrow());
                continue;
            }
            String id = SourceFile.idOf(found.id());
            crates.add(crateOf(id, file, notCarried));
            keys.add(keyOf(id, file));
            notCarried.addAll(file.unread());
        }
        notCarried.addAll(standingNotes());
        return new Read(crates, keys, notCarried);
    }

    private static List<String> standingNotes() {
        return List.of(
                ForeignText.colourNote(),
                "it has a hardcoded set of animations beside a file set. Every migrated crate is given the reel,"
                        + " and an animation here is always a file, which is the whole of that difference.",
                "its crates found by mining are a gameplay mechanic rather than a container, and this plugin has"
                        + " no equivalent. A crate here is a block, or it is a menu.",
                "its NPC crates require another plugin. This one has no NPC shape and asks for no dependency.",
                "it has no rarity, no milestone and no win limit of any kind, so nothing was read for them. All"
                        + " three exist here and are written by hand on the crate or in config.conf.",
                "its repeatChance and maxRepeat are documented nowhere. If a crate used them, its migrated file"
                        + " carries no-repeat = true and nothing else, which is the nearest rule this plugin has.");
    }

    private static Path cratesFolderOf(Path folder) {
        Path lower = folder.resolve("crates");
        return Files.isDirectory(lower) ? lower : folder.resolve("Crates");
    }

    private static CrateDraft crateOf(String id, SourceFile file, List<String> notes) {
        return new CrateDraft(
                id,
                ForeignText.plain(file.string(id, "crate.displayname", "displayname", "crate.name", "name")),
                SourceFile.idOf(id + "-key"),
                (int) Math.max(1, file.number(1, "crate.keyamount", "keyamount", "crate.keysRequired")),
                (long) Math.max(0, file.number(0, "crate.cooldown", "cooldown", "crate.cooldownTime")),
                file.strings("crate.locations", "locations", "crate.blocks"),
                rewardsOf(file, notes));
    }

    private static List<RewardDraft> rewardsOf(SourceFile file, List<String> notes) {
        String base = rewardsPathOf(file);
        List<RewardDraft> rewards = new ArrayList<>();
        for (String key : file.childrenOf(base)) {
            String path = base + "." + key;
            rewards.add(new RewardDraft(
                    SourceFile.idOf(key),
                    ForeignText.plain(file.string(key, path + ".displayname", path + ".name")),
                    Math.max(0, file.number(1, path + ".chance", path + ".percentage", path + ".weight")),
                    ForeignText.items(file.name() + " " + path, file.strings(path + ".items", path + ".item"), notes),
                    ForeignText.plainLines(file.strings(path + ".commands", path + ".command")),
                    icon(file, path),
                    Optional.empty()));
        }
        return List.copyOf(rewards);
    }

    private static String rewardsPathOf(SourceFile file) {
        for (String candidate : List.of("crate.rewards", "rewards", "crate.prizes", "prizes")) {
            if (file.has(candidate)) {
                return candidate;
            }
        }
        return "crate.rewards";
    }

    private static Optional<String> icon(SourceFile file, String path) {
        String written = file.string("", path + ".displayitem", path + ".itemstring", path + ".material");
        return written.isBlank() ? Optional.empty() : ForeignText.material(written);
    }

    private static KeyDraft keyOf(String id, SourceFile file) {
        return new KeyDraft(
                SourceFile.idOf(id + "-key"),
                ForeignText.plain(file.string(id, "crate.keyname", "keyname", "crate.keyDisplayName")),
                ForeignText.material(file.string("TRIPWIRE_HOOK", "crate.keyitem", "keyitem", "crate.keyMaterial"))
                        .orElse("TRIPWIRE_HOOK"),
                ForeignText.plainLines(file.strings("crate.keylore", "keylore")),
                file.flag(false, "crate.keyglow", "keyglow"));
    }
}
