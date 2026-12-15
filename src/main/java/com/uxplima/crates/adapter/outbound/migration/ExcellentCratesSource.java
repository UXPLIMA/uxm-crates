package com.uxplima.crates.adapter.outbound.migration;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ExcellentCratesSource implements MigrationSource {

    @Override
    public String id() {
        return "excellentcrates";
    }

    @Override
    public String folderName() {
        return "ExcellentCrates";
    }

    @Override
    public Read read(Path folder) {
        List<CrateDraft> crates = new ArrayList<>();
        List<KeyDraft> keys = new ArrayList<>();
        List<String> notCarried = new ArrayList<>();
        for (SourceFiles.Found found : SourceFiles.crateFiles(folder.resolve("crates"))) {
            SourceFile file = found.read();
            if (file.nothingRead().isPresent()) {
                notCarried.add(file.nothingRead().orElseThrow());
                continue;
            }
            crates.add(crateOf(found.id(), file, notCarried));
            notCarried.addAll(file.unread());
        }
        for (SourceFiles.Found found : SourceFiles.crateFiles(folder.resolve("keys"))) {
            SourceFile file = found.read();
            if (file.nothingRead().isPresent()) {
                notCarried.add(file.nothingRead().orElseThrow());
                continue;
            }
            keys.add(keyOf(found.id(), file));
            notCarried.addAll(file.unread());
        }
        notCarried.addAll(standingNotes());
        return new Read(crates, keys, notCarried);
    }

    private static List<String> standingNotes() {
        return List.of(
                ForeignText.colourNote(),
                "its eight opening presets are its own classes rather than files, so every migrated crate is"
                        + " given the reel. Point a crate at another file under animations/ to change it.",
                "its preview windows are files of its own with their own layout. Every migrated crate uses this"
                        + " plugin's one preview window, which is menus/preview.conf and which every crate shares.",
                "its particle models describe a system this plugin does not have. An idle effect here is an"
                        + " animation file drawn with the same packet layer as the opening.",
                "its global rarities live in its config.yml and pick a rarity before a reward. A rarity here is a"
                        + " label on a reward and never a second weight, so they are not read.",
                "its milestones are per crate in its own shape. Milestones here are written once in config.conf"
                        + " and read the opening counts this plugin already keeps.");
    }

    private static CrateDraft crateOf(String id, SourceFile file, List<String> notes) {
        List<String> keyIds = file.strings("Key_Ids", "Keys", "Key.Ids");
        String key = keyIds.isEmpty() ? file.string(id + "-key", "Key_Id", "Key") : keyIds.get(0);
        return new CrateDraft(
                SourceFile.idOf(id),
                ForeignText.plain(file.string(id, "Name", "Display_Name")),
                SourceFile.idOf(key),
                (int) Math.max(1, file.number(1, "Key_Amount", "Keys_Required")),
                (long) Math.max(0, file.number(0, "Opening_Cooldown", "OpeningCooldown.Value", "Cooldown")),
                file.strings("Blocks.List", "Block.Locations", "Block_Locations", "Locations"),
                rewardsOf(file, notes));
    }

    private static List<RewardDraft> rewardsOf(SourceFile file, List<String> notes) {
        List<RewardDraft> rewards = new ArrayList<>();
        for (String id : file.childrenOf("Rewards.List", "Rewards")) {
            String base = rewardPath(file, id);
            rewards.add(new RewardDraft(
                    SourceFile.idOf(id),
                    ForeignText.plain(file.string(id, base + ".Name", base + ".Display_Name")),
                    Math.max(0, file.number(1, base + ".Weight", base + ".Chance", base + ".Rarity_Weight")),
                    ForeignText.items(
                            file.name() + " " + base, file.strings(base + ".Items", base + ".Item_List"), notes),
                    ForeignText.plainLines(file.strings(base + ".Commands", base + ".Command_List")),
                    icon(file, base),
                    limit(file, base)));
        }
        return List.copyOf(rewards);
    }

    private static String rewardPath(SourceFile file, String id) {
        return file.has("Rewards.List." + id) ? "Rewards.List." + id : "Rewards." + id;
    }

    private static Optional<String> icon(SourceFile file, String base) {
        String written = file.string("", base + ".Preview.Material", base + ".Preview_Item", base + ".Item");
        return written.isBlank() ? Optional.empty() : ForeignText.material(written);
    }

    private static Optional<Integer> limit(SourceFile file, String base) {
        int amount = (int) file.number(0, base + ".Win_Limit.Player.Amount", base + ".Win_Limit.Amount");
        return amount > 0 ? Optional.of(amount) : Optional.empty();
    }

    private static KeyDraft keyOf(String id, SourceFile file) {
        return new KeyDraft(
                SourceFile.idOf(id),
                ForeignText.plain(file.string(id, "Name", "Item.Name", "Display_Name")),
                ForeignText.material(file.string("TRIPWIRE_HOOK", "Item.Material", "Item", "Material"))
                        .orElse("TRIPWIRE_HOOK"),
                ForeignText.plainLines(file.strings("Item.Lore", "Lore")),
                file.flag(false, "Item.Glow", "Glow", "Item.Enchanted"));
    }
}
