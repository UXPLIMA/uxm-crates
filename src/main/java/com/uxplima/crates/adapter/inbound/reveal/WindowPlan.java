package com.uxplima.crates.adapter.inbound.reveal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.animation.WindowDesign;
import com.uxplima.crates.domain.animation.WindowLane;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.uxmlib.hologram.Easing;

public final class WindowPlan {

    private final WindowDesign design;
    private final List<Run> runs;
    private final long duration;

    private record Run(List<List<ItemSpec>> steps, long start, long end, Easing easing) {}

    private WindowPlan(WindowDesign design, List<Run> runs, long duration) {
        this.design = design;
        this.runs = List.copyOf(runs);
        this.duration = duration;
    }

    public static WindowPlan of(
            WindowDesign design,
            Animation animation,
            Supplier<ItemSpec> rewards,
            ItemSpec winner,
            RandomSource random) {
        Objects.requireNonNull(design, "design");
        Objects.requireNonNull(animation, "animation");
        Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(random, "random");
        long duration = animation.duration().toMillis();
        long frame = animation.framePeriod().toMillis();
        List<Run> runs = new ArrayList<>(design.lanes().size());
        for (WindowLane lane : design.lanes()) {
            long start = Math.min(lane.start().toMillis(), duration);
            long end = Math.max(
                    start, Math.min(lane.end().map(java.time.Duration::toMillis).orElse(duration), duration));
            int steps = (int) Math.max(1, (end - start) / frame);
            Supplier<ItemSpec> faces = lane.showsRewards() ? rewards : materials(lane.materials(), random);
            Easing easing = RevealEasing.of(lane.easing().isBlank() ? animation.easing() : lane.easing());
            runs.add(new Run(LaneSteps.of(lane, steps, faces, winner, random), start, end, easing));
        }
        return new WindowPlan(design, runs, duration);
    }

    public WindowDesign design() {
        return design;
    }

    public int winningLane() {
        return design.lanes().indexOf(design.winningLane());
    }

    public int lastStep(int lane) {
        return runs.get(lane).steps().size() - 1;
    }

    public int stepAt(int lane, long elapsedMillis) {
        Run run = runs.get(lane);
        if (elapsedMillis < run.start()) {
            return -1;
        }
        int steps = run.steps().size();
        if (run.end() == run.start()) {
            return steps - 1;
        }
        double progress = (elapsedMillis - run.start()) / (double) (run.end() - run.start());
        return RevealMotion.face(run.easing(), Math.min(1, progress), steps);
    }

    public List<ItemSpec> faces(int lane, int step) {
        return runs.get(lane).steps().get(step);
    }

    public boolean isReward(int lane, int step, int at) {
        WindowLane drawn = design.lanes().get(lane);
        if (drawn.showsRewards()) {
            return true;
        }
        return drawn.winSlot().isPresent()
                && step == lastStep(lane)
                && drawn.slots().indexOf(drawn.winSlot().getAsInt()) == at;
    }

    public boolean isOver(long elapsedMillis) {
        return elapsedMillis >= duration;
    }

    private static Supplier<ItemSpec> materials(List<String> materials, RandomSource random) {
        List<String> names = Collections.unmodifiableList(materials);
        return () -> ItemSpec.of(names.get(Math.min(names.size() - 1, (int) (random.next() * names.size()))), 1);
    }
}
