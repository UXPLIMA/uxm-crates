package com.uxplima.crates.adapter.outbound.migration;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class CrazyCratesSource implements MigrationSource {

    private static final String CRATE = "Crate.";
    private static final String PRIZES = CRATE + "Prizes";

    @Override
    public String id() {
        return "crazycrates";
    }

    @Override
    public String folderName() {
        return "CrazyCrates";
    }

    @Override
    public Read read(Path folder) {
        List<CrateDraft> crates = new ArrayList<>();
        List<KeyDraft> keys = new ArrayList<>();
        List<String> notCarried = new ArrayList<>();
        SourceFile locations = SourceFile.of(folder.resolve("locations.yml").toFile());
        for (SourceFiles.Found found : SourceFiles.crateFiles(folder.resolve("crates"))) {
            SourceFile file = found.read();
            if (file.nothingRead().isPresent()) {
                notCarried.add(file.nothingRead().orElseThrow());
                continue;
            }
            String id = SourceFile.idOf(found.id());
            crates.add(crateOf(id, file, placementsOf(locations, found.id()), notCarried));
            keys.add(keyOf(id, file));
            notCarried.addAll(file.unread());
        }
        notCarried.addAll(locations.unread());
        notCarried.addAll(standingNotes());
        return new Read(crates, keys, notCarried);
    }

    private static List<String> standingNotes() {
        return List.of(
                ForeignText.colourNote(),
                "its twelve crate types are twelve behaviours rather than twelve animations. Every migrated"
                        + " crate is given the reel, and the one that builds an arena out of an NBT file has"
                        + " nothing here to become.",
                "its cosmic and casino tiers are a second reward pool with weights of their own. A migrated"
                        + " crate has one group, and a second group is one block to write in the file.",
                "it has no per player or global win limit, so nothing was read for one. A limit here is written"
                        + " on the reward as limits { player { amount = 1 } }.",
                "it has no cooldown, so every migrated crate is written with none. A cooldown here is one number"
                        + " on the crate, in seconds.",
                "its keys are written inside the crate. One key file per crate has been written here, named"
                        + " after the crate. Point three crates at one key by giving them one key id.");
    }

    private static CrateDraft crateOf(String id, SourceFile file, List<String> positions, List<String> notes) {
        return new CrateDraft(
                id,
                ForeignText.plain(file.string(id, CRATE + "CrateName", CRATE + "Name")),
                SourceFile.idOf(id + "-key"),
                (int) Math.max(1, file.number(1, CRATE + "RequiredKeys", CRATE + "Keys")),
                0,
                positions,
                prizesOf(file, notes));
    }

    private static List<RewardDraft> prizesOf(SourceFile file, List<String> notes) {
        List<RewardDraft> rewards = new ArrayList<>();
        for (String key : file.childrenOf(PRIZES)) {
            String base = PRIZES + "." + key;
            rewards.add(new RewardDraft(
                    SourceFile.idOf(prizeIdOf(file, base, key)),
                    ForeignText.plain(file.string(key, base + ".DisplayName")),
                    Math.max(0, file.number(1, base + ".Weight", base + ".Chance")),
                    ForeignText.items(file.name() + " " + base, file.strings(base + ".Items"), notes),
                    ForeignText.plainLines(file.strings(base + ".Commands")),
                    icon(file, base),
                    Optional.empty()));
        }
        return List.copyOf(rewards);
    }

    private static String prizeIdOf(SourceFile file, String base, String key) {
        String name = ForeignText.plain(file.string("", base + ".DisplayName"));
        return name.isBlank() ? "prize-" + key : name;
    }

    private static Optional<String> icon(SourceFile file, String base) {
        String material = file.string("", base + ".DisplayItem");
        if (material.isBlank()) {
            return Optional.empty();
        }
        return ForeignText.material(material);
    }

    private static KeyDraft keyOf(String id, SourceFile file) {
        return new KeyDraft(
                SourceFile.idOf(id + "-key"),
                ForeignText.plain(file.string(id, CRATE + "PhysicalKey.Name")),
                ForeignText.material(file.string("TRIPWIRE_HOOK", CRATE + "PhysicalKey.Item"))
                        .orElse("TRIPWIRE_HOOK"),
                ForeignText.plainLines(file.strings(CRATE + "PhysicalKey.Lore")),
                file.flag(false, CRATE + "PhysicalKey.Glowing"));
    }

    private static List<String> placementsOf(SourceFile locations, String crate) {
        List<String> positions = new ArrayList<>();
        for (String row : locations.childrenOf("Locations")) {
            String base = "Locations." + row;
            if (!crate.equalsIgnoreCase(locations.string("", base + ".Crate"))) {
                continue;
            }
            positions.add(locations.string("world", base + ".World") + ","
                    + (long) locations.number(0, base + ".X") + ","
                    + (long) locations.number(0, base + ".Y") + ","
                    + (long) locations.number(0, base + ".Z"));
        }
        return List.copyOf(positions);
    }
}
