package com.uxplima.crates.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.Material;

import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;

public final class EditorLayouts {

    public static final String CRATE_FILE = "menus/editor-crate.conf";

    public static final String REWARDS_FILE = "menus/editor-reward-list.conf";

    public static final String REWARD_FILE = "menus/editor-reward.conf";

    public static final String KEY_FILE = "menus/editor-key.conf";

    public static final String LIST_FILE = "menus/editor-list.conf";

    public record Rewards(
            int rows,
            List<Integer> contentSlots,
            int previousSlot,
            int nextSlot,
            Material navIcon,
            int createSlot,
            Material createIcon,
            int backSlot,
            Material backIcon,
            Material filler) {

        public Rewards {
            if (rows < 1 || rows > 6) {
                throw new IllegalArgumentException("a reward list has one to six rows, got: " + rows);
            }
            contentSlots = List.copyOf(contentSlots);
            if (contentSlots.isEmpty()) {
                throw new IllegalArgumentException("a reward list needs a slot to draw a reward into");
            }
            Objects.requireNonNull(navIcon, "navIcon");
            Objects.requireNonNull(createIcon, "createIcon");
            Objects.requireNonNull(backIcon, "backIcon");
            Objects.requireNonNull(filler, "filler");
            if (createSlot == backSlot) {
                throw new IllegalArgumentException("the create and the back button share slot " + createSlot);
            }
        }
    }

    private EditorLayouts() {}

    public static EntityEditorLayout crateEditor(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(CRATE_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("property-slots", String.class)), rows);
        return new EntityEditorLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34", "37-43"), rows) : slots,
                within(config.getInt("back-slot", 49), rows, 49),
                OptionalInt.of(within(config.getInt("delete-slot", 53), rows, 53)),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("delete-icon", ""), Material.BARRIER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    public static EntityEditorLayout keyEditor(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(KEY_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("property-slots", String.class)), rows);
        return new EntityEditorLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34"), rows) : slots,
                within(config.getInt("back-slot", 49), rows, 49),
                OptionalInt.of(within(config.getInt("delete-slot", 53), rows, 53)),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("delete-icon", ""), Material.BARRIER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    public static Rewards rewardList(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(REWARDS_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("content-slots", String.class)), rows);
        return new Rewards(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34"), rows) : slots,
                within(config.getInt("previous-slot", 48), rows, 48),
                within(config.getInt("next-slot", 50), rows, 50),
                material(config.getString("nav-icon", ""), Material.ARROW),
                within(config.getInt("create-slot", 53), rows, 53),
                material(config.getString("create-icon", ""), Material.LIME_DYE),
                within(config.getInt("back-slot", 45), rows, 45),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    private static List<Integer> within(List<Integer> named, int rows) {
        List<Integer> found = new ArrayList<>(named.size());
        for (int slot : named) {
            if (slot >= 0 && slot < rows * 9) {
                found.add(slot);
            }
        }
        return List.copyOf(found);
    }

    private static int within(int slot, int rows, int shipped) {
        return slot >= 0 && slot < rows * 9 ? slot : (rows - 1) * 9 + shipped % 9;
    }

    public static EntityEditorLayout rewardEditor(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(REWARD_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("property-slots", String.class)), rows);
        return new EntityEditorLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25"), rows) : slots,
                within(config.getInt("back-slot", 49), rows, 49),
                OptionalInt.of(within(config.getInt("delete-slot", 53), rows, 53)),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("delete-icon", ""), Material.BARRIER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    public static ListPropertyLayout listSubMenu(Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        HoconConfig config = HoconConfig.load(dataFolder.resolve(LIST_FILE));
        int rows = Math.max(1, Math.min(6, config.getInt("rows", 6)));
        List<Integer> slots = within(slots(config.getList("entry-slots", String.class)), rows);
        return new ListPropertyLayout(
                rows,
                slots.isEmpty() ? within(slots("10-16", "19-25", "28-34"), rows) : slots,
                within(config.getInt("add-slot", 53), rows, 53),
                within(config.getInt("back-slot", 45), rows, 45),
                material(config.getString("entry-icon", ""), Material.PAPER),
                material(config.getString("add-icon", ""), Material.LIME_DYE),
                material(config.getString("back-icon", ""), Material.FEATHER),
                material(config.getString("filler", ""), Material.GRAY_STAINED_GLASS_PANE));
    }

    private static List<Integer> slots(String... tokens) {
        return slots(List.of(tokens));
    }

    private static List<Integer> slots(List<String> tokens) {
        List<Integer> found = new ArrayList<>();
        for (String token : tokens) {
            addToken(found, token.strip());
        }
        return List.copyOf(found);
    }

    private static void addToken(List<Integer> found, String token) {
        int dash = token.indexOf('-');
        try {
            if (dash < 0) {
                found.add(Integer.parseInt(token));
                return;
            }
            int from = Integer.parseInt(token.substring(0, dash).strip());
            int to = Integer.parseInt(token.substring(dash + 1).strip());
            for (int slot = from; slot <= to; slot++) {
                found.add(slot);
            }
        } catch (NumberFormatException notASlot) {
            // ignored
        }
    }

    private static Material material(String written, Material fallback) {
        Material found = Material.matchMaterial(written.trim().toUpperCase(Locale.ROOT));
        return found == null ? fallback : found;
    }
}
