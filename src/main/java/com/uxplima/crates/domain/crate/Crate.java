package com.uxplima.crates.domain.crate;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.Localised;
import com.uxplima.crates.domain.key.KeyRequirement;
import com.uxplima.crates.domain.reward.RewardTable;

public record Crate(
        CrateId id,
        Localised name,
        KeyRequirement key,
        List<String> cost,
        List<String> requirements,
        Optional<String> permission,
        CrateShape shape,
        Visibility visibility,
        String animation,
        OpenCooldown cooldown,
        BroadcastRule broadcast,
        WorldFilter worlds,
        CrateDecoration decoration,
        RewardTable rewards,
        boolean noRepeat,
        Selection selection,
        BulkRule bulk,
        CrateEffects effects) {

    public Crate(
            CrateId id,
            Localised name,
            KeyRequirement key,
            List<String> cost,
            List<String> requirements,
            Optional<String> permission,
            CrateShape shape,
            Visibility visibility,
            String animation,
            OpenCooldown cooldown,
            BroadcastRule broadcast,
            WorldFilter worlds,
            CrateDecoration decoration,
            RewardTable rewards,
            boolean noRepeat,
            Selection selection,
            BulkRule bulk) {
        this(
                id,
                name,
                key,
                cost,
                requirements,
                permission,
                shape,
                visibility,
                animation,
                cooldown,
                broadcast,
                worlds,
                decoration,
                rewards,
                noRepeat,
                selection,
                bulk,
                CrateEffects.none());
    }

    public Crate(
            CrateId id,
            Localised name,
            KeyRequirement key,
            List<String> cost,
            List<String> requirements,
            Optional<String> permission,
            CrateShape shape,
            Visibility visibility,
            String animation,
            OpenCooldown cooldown,
            BroadcastRule broadcast,
            WorldFilter worlds,
            CrateDecoration decoration,
            RewardTable rewards,
            boolean noRepeat) {
        this(
                id,
                name,
                key,
                cost,
                requirements,
                permission,
                shape,
                visibility,
                animation,
                cooldown,
                broadcast,
                worlds,
                decoration,
                rewards,
                noRepeat,
                Selection.rolled(),
                BulkRule.serverDefault());
    }

    public Crate(
            CrateId id,
            Localised name,
            KeyRequirement key,
            List<String> cost,
            List<String> requirements,
            Optional<String> permission,
            CrateShape shape,
            Visibility visibility,
            String animation,
            OpenCooldown cooldown,
            BroadcastRule broadcast,
            WorldFilter worlds,
            CrateDecoration decoration,
            RewardTable rewards,
            boolean noRepeat,
            Selection selection) {
        this(
                id,
                name,
                key,
                cost,
                requirements,
                permission,
                shape,
                visibility,
                animation,
                cooldown,
                broadcast,
                worlds,
                decoration,
                rewards,
                noRepeat,
                selection,
                BulkRule.serverDefault());
    }

    public Crate {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(shape, "shape");
        Objects.requireNonNull(effects, "effects");
        Objects.requireNonNull(selection, "selection");
        Objects.requireNonNull(bulk, "bulk");
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(animation, "animation");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(broadcast, "broadcast");
        Objects.requireNonNull(worlds, "worlds");
        Objects.requireNonNull(decoration, "decoration");
        Objects.requireNonNull(rewards, "rewards");
        cost = List.copyOf(cost);
        requirements = List.copyOf(requirements);
        if (animation.isBlank()) {
            throw new IllegalArgumentException("crate " + id + " names no animation");
        }
        if (permission.isPresent() && permission.get().isBlank()) {
            throw new IllegalArgumentException("crate " + id + " has a blank permission");
        }
    }

    public List<WorldPosition> positions() {
        return shape instanceof CrateShape.Block block ? block.positions() : List.of();
    }

    public boolean isPlaced() {
        return !positions().isEmpty();
    }
}
