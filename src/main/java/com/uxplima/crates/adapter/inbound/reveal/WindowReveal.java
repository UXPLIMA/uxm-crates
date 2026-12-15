package com.uxplima.crates.adapter.inbound.reveal;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.animation.WindowDecor;
import com.uxplima.crates.domain.animation.WindowLane;
import com.uxplima.uxmlib.common.Sounds;
import com.uxplima.uxmlib.gui.style.MenuTitles;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;

public final class WindowReveal implements InventoryHolder {

    private static final Duration TICK = Duration.ofMillis(50);

    private final Inventory inventory;
    private final Player viewer;
    private final Animation animation;
    private final WindowPlan plan;
    private final Function<ItemSpec, ItemStack> rewards;
    private final Scheduler scheduler;
    private final Runnable onFinished;
    private final AtomicBoolean finished = new AtomicBoolean();
    private final boolean skippable;
    private final long skipAfterMillis;
    private final WindowFrame look;
    private final Map<ItemSpec, ItemStack> rewardFaces = new HashMap<>();
    private final Map<String, @Nullable ItemStack> panes = new HashMap<>();

    private @Nullable TaskHandle frames;
    private int ticks;
    private int[] shown;
    private long startedAt;

    public WindowReveal(
            Player viewer,
            Component title,
            Locale locale,
            Animation animation,
            WindowPlan plan,
            Function<ItemSpec, ItemStack> rewards,
            Scheduler scheduler,
            boolean skippable,
            long skipAfterMillis,
            WindowFrame look,
            Runnable onFinished) {
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.animation = Objects.requireNonNull(animation, "animation");
        this.plan = Objects.requireNonNull(plan, "plan");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(locale, "locale");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished");
        this.skippable = skippable;
        this.skipAfterMillis = Math.max(0, skipAfterMillis);
        this.look = Objects.requireNonNull(look, "look");
        this.shown = new int[plan.design().lanes().size()];
        this.inventory = Bukkit.createInventory(
                this, plan.design().size(), MenuTitles.centre(Objects.requireNonNull(title, "title")));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public Player viewer() {
        return viewer;
    }

    public void start() {
        startedAt = System.currentTimeMillis();
        shown = stepsAt(0);
        draw();
        viewer.openInventory(inventory);
        this.frames = scheduler.entityTimer(viewer, TICK, TICK, handle -> tick());
    }

    public boolean skippable() {
        return skippable && System.currentTimeMillis() - startedAt >= skipAfterMillis;
    }

    public void finish() {
        if (!finished.compareAndSet(false, true)) {
            return;
        }
        TaskHandle running = frames;
        if (running != null) {
            running.cancel();
            frames = null;
        }
        for (int lane = 0; lane < shown.length; lane++) {
            shown[lane] = plan.lastStep(lane);
        }
        draw();
        play(animation.revealSound());
        onFinished.run();
    }

    public boolean isFinished() {
        return finished.get();
    }

    private void tick() {
        ticks++;
        long elapsed = ticks * TICK.toMillis();
        if (plan.isOver(elapsed)) {
            finish();
            return;
        }
        int[] now = stepsAt(elapsed);
        if (Arrays.equals(now, shown)) {
            return;
        }
        int winning = plan.winningLane();
        boolean moved = now[winning] != shown[winning];
        shown = now;
        draw();
        if (moved) {
            play(animation.tickSound());
        }
    }

    private int[] stepsAt(long elapsed) {
        int[] steps = new int[shown.length];
        for (int lane = 0; lane < steps.length; lane++) {
            steps[lane] = plan.stepAt(lane, elapsed);
        }
        return steps;
    }

    private void draw() {
        look.paint(inventory);
        for (WindowDecor decor : plan.design().decor()) {
            for (int slot : decor.slots()) {
                inventory.setItem(slot, copy(pane(decor.material())));
            }
        }
        List<WindowLane> lanes = plan.design().lanes();
        for (int lane = 0; lane < lanes.size(); lane++) {
            if (shown[lane] < 0) {
                continue;
            }
            List<Integer> slots = lanes.get(lane).slots();
            List<ItemSpec> faces = plan.faces(lane, shown[lane]);
            for (int at = 0; at < faces.size(); at++) {
                ItemSpec face = faces.get(at);
                inventory.setItem(
                        slots.get(at),
                        plan.isReward(lane, shown[lane], at) ? reward(face) : copy(pane(face.material())));
            }
        }
    }

    private ItemStack reward(ItemSpec face) {
        return rewardFaces.computeIfAbsent(face, rewards).clone();
    }

    private @Nullable ItemStack pane(String material) {
        return panes.computeIfAbsent(material, WindowFrame::pane);
    }

    private static @Nullable ItemStack copy(@Nullable ItemStack item) {
        return item == null ? null : item.clone();
    }

    private void play(String name) {
        if (name.isBlank()) {
            return;
        }
        Sounds.resolve(name).ifPresent(sound -> viewer.playSound(viewer, sound, 1f, 1f));
    }
}
