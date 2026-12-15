package com.uxplima.crates.adapter.inbound;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.crates.adapter.inbound.gui.RerollWindow;
import com.uxplima.crates.adapter.inbound.listener.PlayerPositions;
import com.uxplima.crates.adapter.inbound.reveal.PacketLayer;
import com.uxplima.crates.adapter.inbound.reveal.PickWindow;
import com.uxplima.crates.adapter.inbound.reveal.RevealAudience;
import com.uxplima.crates.adapter.inbound.reveal.RevealFrames;
import com.uxplima.crates.adapter.inbound.reveal.RevealLanes;
import com.uxplima.crates.adapter.inbound.reveal.RewardTiles;
import com.uxplima.crates.adapter.inbound.reveal.WindowFrame;
import com.uxplima.crates.adapter.inbound.reveal.WindowPlan;
import com.uxplima.crates.adapter.inbound.reveal.WindowReveal;
import com.uxplima.crates.adapter.inbound.reveal.WorldReveal;
import com.uxplima.crates.adapter.outbound.KeyItems;
import com.uxplima.crates.adapter.outbound.LastWinners;
import com.uxplima.crates.adapter.outbound.PluginSettings;
import com.uxplima.crates.adapter.outbound.Texts;
import com.uxplima.crates.application.DeliverRewards;
import com.uxplima.crates.application.GrantMilestones;
import com.uxplima.crates.application.OpenCrate;
import com.uxplima.crates.application.message.Keys;
import com.uxplima.crates.application.port.AnimationCatalog;
import com.uxplima.crates.application.port.CrateCatalog;
import com.uxplima.crates.application.port.WinAnnouncer;
import com.uxplima.crates.domain.CrateId;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.RewardId;
import com.uxplima.crates.domain.animation.Animation;
import com.uxplima.crates.domain.animation.Reveal;
import com.uxplima.crates.domain.crate.BulkRule;
import com.uxplima.crates.domain.crate.Crate;
import com.uxplima.crates.domain.crate.WorldPosition;
import com.uxplima.crates.domain.draw.RandomSource;
import com.uxplima.crates.domain.draw.Win;
import com.uxplima.crates.domain.milestone.MilestoneScope;
import com.uxplima.crates.domain.reward.PendingReward;
import com.uxplima.crates.domain.reward.Reward;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class CrateFlow {

    private final OpenCrate open;
    private final CrateCatalog crates;
    private final DeliverRewards deliver;
    private final AnimationCatalog animations;
    private final RefusalPresenter refusals;
    private final WinAnnouncer announcer;
    private final PluginSettings settings;
    private final Messages messages;
    private final Styler styler;
    private final KeyItems items;
    private final Scheduler scheduler;
    private final BedrockDetector bedrock;
    private final PacketLayer packets;
    private final RandomSource random;
    private final GrantMilestones milestones;
    private final RerollWindow rerolls;
    private final Logger logger;

    private final PlayerPositions positions;

    private final OpeningLocks opening;

    private final RevealLanes lanes = new RevealLanes();

    private java.util.function.BiConsumer<Player, WorldPosition> collected = (player, at) -> {};

    private @Nullable LastWinners winners;

    private final OpeningEffects effects;
    private final RewardTiles tiles;

    public CrateFlow(
            OpenCrate open,
            CrateCatalog crates,
            DeliverRewards deliver,
            AnimationCatalog animations,
            RefusalPresenter refusals,
            WinAnnouncer announcer,
            PluginSettings settings,
            Messages messages,
            Styler styler,
            KeyItems items,
            Scheduler scheduler,
            BedrockDetector bedrock,
            PacketLayer packets,
            RandomSource random,
            GrantMilestones milestones,
            RerollWindow rerolls,
            Logger logger,
            PlayerPositions positions,
            OpeningLocks opening,
            OpeningEffects effects) {
        this.open = Objects.requireNonNull(open, "open");
        this.crates = Objects.requireNonNull(crates, "crates");
        this.deliver = Objects.requireNonNull(deliver, "deliver");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.refusals = Objects.requireNonNull(refusals, "refusals");
        this.announcer = Objects.requireNonNull(announcer, "announcer");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.items = Objects.requireNonNull(items, "items");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.bedrock = Objects.requireNonNull(bedrock, "bedrock");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.random = Objects.requireNonNull(random, "random");
        this.milestones = Objects.requireNonNull(milestones, "milestones");
        this.rerolls = Objects.requireNonNull(rerolls, "rerolls");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.positions = Objects.requireNonNull(positions, "positions");
        this.opening = Objects.requireNonNull(opening, "opening");
        this.effects = Objects.requireNonNull(effects, "effects");
        this.tiles = new RewardTiles(messages, styler, items);
    }

    private Function<ItemSpec, ItemStack> rewardFaces(Crate crate, Player player, Locale locale) {
        Map<ItemSpec, Reward> byFace = new HashMap<>();
        for (Reward reward : crate.rewards().rewards()) {
            byFace.putIfAbsent(RevealFrames.faceOf(reward), reward);
        }
        return face -> {
            Reward reward = byFace.get(face);
            return reward == null ? items.build(face, locale) : tiles.of(reward, player, Optional.empty());
        };
    }

    public void recordWinnersIn(LastWinners board) {
        this.winners = Objects.requireNonNull(board, "board");
    }

    public void refuse(Player player, OpenCrate.Outcome.Refused refused, CrateId crate) {
        Objects.requireNonNull(player, "player");
        refusals.refuse(player, refused, crate);
    }

    public void open(Player player, OpenCrate.Request request, Optional<Location> block) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(request, "request");
        if (!opening.begin(player.getUniqueId())) {
            refusals.alreadyOpening(player);
            return;
        }
        if (!worldAllows(player, request.crate())) {
            refusals.refuse(
                    player,
                    new OpenCrate.Outcome.Refused(OpenCrate.Refusal.WRONG_WORLD, Optional.empty()),
                    request.crate());
            opening.end(player.getUniqueId());
            return;
        }
        scheduler.async(() -> {
            OpenCrate.Outcome outcome;
            try {
                outcome = open.run(request);
            } catch (RuntimeException failed) {
                opening.end(player.getUniqueId());
                logger.warn("The opening of {} failed for {}", request.crate(), player.getName(), failed);
                scheduler.entity(player, () -> refusals.internalError(player));
                return;
            }
            scheduler.entity(player, () -> present(player, outcome, block, request.crate()));
        });
    }

    private boolean worldAllows(Player player, CrateId crate) {
        return crates.find(crate)
                .map(found -> found.worlds().allows(player.getWorld().getName()))
                .orElse(true);
    }

    public void whenCollected(java.util.function.BiConsumer<Player, WorldPosition> collector) {
        this.collected = Objects.requireNonNull(collector, "collector");
    }

    private void present(Player player, OpenCrate.Outcome outcome, Optional<Location> block, CrateId asked) {
        if (outcome instanceof OpenCrate.Outcome.Refused refused) {
            opening.end(player.getUniqueId());
            refusals.refuse(player, refused, asked);
            return;
        }
        block.ifPresent(where -> collected.accept(player, positionOf(where)));
        if (outcome instanceof OpenCrate.Outcome.Choosing choosing) {
            effects.opened(player, choosing.crate());
            offerTheChoice(player, choosing);
            return;
        }
        OpenCrate.Outcome.Opened opened = (OpenCrate.Outcome.Opened) outcome;
        effects.opened(player, opened.crate());
        try {
            reveal(player, opened, block);
        } catch (RuntimeException failed) {
            logger.warn("The reveal of {} failed for {}", opened.crate().id(), player.getName(), failed);
            finish(player, opened);
        }
    }

    private void reveal(Player player, OpenCrate.Outcome.Opened opened, Optional<Location> block) {
        Crate crate = opened.crate();
        Animation animation = animations.find(crate.animation()).orElseGet(CrateFlow::immediate);
        Reveal reveal = animation.revealFor(bedrock.isBedrock(player.getUniqueId()));
        Optional<Reward> winner = firstWinner(opened);
        if (reveal == Reveal.IMMEDIATE || winner.isEmpty()) {
            finish(player, opened);
            return;
        }
        if (reveal.isDrawnInAWindow() || block.isEmpty() || !packets.available()) {
            windowReveal(player, opened, animation, winner.get(), reveal);
            return;
        }
        worldReveal(player, opened, animation, winner.get(), block.get(), crate);
    }

    private void offerTheChoice(Player player, OpenCrate.Outcome.Choosing choosing) {
        Locale locale = messages.localeOf(player);
        Component title = Texts.of(styler, choosing.crate().name(), locale);
        new PickWindow(
                        player,
                        title,
                        choosing.candidates(),
                        choosing.crate().selection(),
                        tiles,
                        frame(),
                        taken -> scheduler.async(() -> {
                            OpenCrate.Outcome.Opened opened = open.keep(choosing, taken);
                            scheduler.entity(player, () -> finish(player, opened));
                        }),
                        () -> scheduler.async(() -> {
                            open.giveBack(choosing);
                            opening.end(player.getUniqueId());
                            messages.send(player, Keys.PICK_NOTHING_TAKEN);
                        }))
                .open();
    }

    private WindowFrame frame() {
        PluginSettings.Opening opening = settings.current().opening();
        return WindowFrame.of(opening.windowFill());
    }

    private void windowReveal(
            Player player, OpenCrate.Outcome.Opened opened, Animation animation, Reward winner, Reveal reveal) {
        WindowPlan plan = WindowPlan.of(
                animation.windowFor(reveal, settings.current().opening().windowPointer()),
                animation,
                RevealFrames.faces(animation, opened.crate().rewards(), winner, random),
                RevealFrames.faceOf(winner),
                random);
        Locale locale = messages.localeOf(player);
        Component title = Texts.of(styler, opened.crate().name(), locale);
        PluginSettings.Opening opening = settings.current().opening();
        new WindowReveal(
                        player,
                        title,
                        locale,
                        animation,
                        plan,
                        rewardFaces(opened.crate(), player, locale),
                        scheduler,
                        opening.skippable(),
                        opening.skipAfterMillis(),
                        frame(),
                        () -> finish(player, opened))
                .start();
    }

    private void worldReveal(
            Player player,
            OpenCrate.Outcome.Opened opened,
            Animation animation,
            Reward winner,
            Location block,
            Crate crate) {
        List<Player> viewers = RevealAudience.of(player, block, crate.visibility(), positions);
        Set<UUID> audience = new HashSet<>();
        for (Player viewer : viewers) {
            audience.add(viewer.getUniqueId());
        }
        Locale locale = messages.localeOf(player);
        List<ItemSpec> faces = RevealFrames.of(animation, crate.rewards(), winner, random, animation.frameCount());
        List<Component> lines = new ArrayList<>(faces.size());
        for (ItemSpec face : faces) {
            lines.add(face.name()
                    .map(name -> Texts.of(styler, name, locale))
                    .orElseGet(() -> Component.text(face.material())));
        }
        HologramPackets writer = packets.packets().orElseThrow();
        WorldPosition at = positionOf(block);
        int lane = lanes.take(at);
        try {
            new WorldReveal(
                            writer,
                            scheduler,
                            block.clone().add(RevealLanes.offsetX(lane), 0, RevealLanes.offsetZ(lane)),
                            animation,
                            lines,
                            audience,
                            () -> {
                                lanes.release(at);
                                scheduler.entity(player, () -> finish(player, opened));
                            })
                    .start();
        } catch (RuntimeException unstarted) {
            lanes.release(at);
            throw unstarted;
        }
    }

    private void finish(Player player, OpenCrate.Outcome.Opened opened) {
        opening.end(player.getUniqueId());
        awardMilestones(player, opened.crate());
        rerolls.offer(player, opened, kept -> handOver(player, kept));
    }

    private void handOver(Player player, OpenCrate.Outcome.Opened opened) {
        for (PendingReward row : opened.decided()) {
            DeliverRewards.Result result = deliver.deliver(row);
            refusals.delivered(player, row, result);
        }
        effects.won(
                player,
                opened.crate(),
                opened.result().wins().stream().map(Win::reward).toList());
        announce(player, opened);
    }

    private void awardMilestones(Player player, Crate crate) {
        PluginSettings.MilestoneLadders ladders = settings.current().milestones();
        if (ladders.isEmpty()) {
            return;
        }
        scheduler.async(() -> {
            List<GrantMilestones.Granted> reached = new ArrayList<>();
            for (MilestoneScope scope : List.of(MilestoneScope.ofCrate(crate.id()), MilestoneScope.everyCrate())) {
                for (GrantMilestones.Granted granted :
                        milestones.automatic(player.getUniqueId(), scope, ladders.of(scope))) {
                    reached.add(granted);
                }
            }
            if (reached.isEmpty()) {
                return;
            }
            scheduler.entity(player, () -> {
                for (GrantMilestones.Granted granted : reached) {
                    refusals.milestoneReached(player, granted.row().crate(), granted.milestone());
                    refusals.delivered(player, granted.row(), deliver.deliver(granted.row()));
                }
            });
        });
    }

    public void announceBulk(Player player, com.uxplima.crates.application.BulkOpen.Summary summary) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(summary, "summary");
        Optional<Crate> found = crates.find(summary.crate());
        if (found.isEmpty()) {
            return;
        }
        Crate crate = found.get();
        effects.opened(player, crate);
        effects.won(player, crate, List.copyOf(summary.wonCounts().keySet()));
        BulkRule.Announce mode = crate.bulk().announce();
        if (mode == BulkRule.Announce.NEVER) {
            return;
        }
        List<RewardId> worth = new java.util.ArrayList<>();
        for (Map.Entry<RewardId, Integer> won : summary.wonCounts().entrySet()) {
            Optional<Reward> reward = crate.rewards().reward(won.getKey());
            if (reward.isEmpty() || !worthTelling(crate, reward.get())) {
                continue;
            }
            int times = mode == BulkRule.Announce.EACH ? Math.max(1, won.getValue()) : 1;
            for (int at = 0; at < times; at++) {
                worth.add(won.getKey());
            }
        }
        if (worth.isEmpty()) {
            return;
        }
        if (mode == BulkRule.Announce.ONCE) {
            announcer.announce(player.getUniqueId(), crate.id(), best(crate, worth));
            return;
        }
        for (RewardId reward : worth) {
            announcer.announce(player.getUniqueId(), crate.id(), reward);
        }
    }

    private static boolean worthTelling(Crate crate, Reward reward) {
        int order = reward.display()
                .rarity()
                .map(com.uxplima.crates.domain.reward.Rarity::order)
                .orElse(Integer.MIN_VALUE);
        return reward.announce() || crate.broadcast().covers(order);
    }

    private static RewardId best(Crate crate, List<RewardId> worth) {
        RewardId bestSoFar = worth.getFirst();
        int highest = Integer.MIN_VALUE;
        for (RewardId candidate : worth) {
            int order = crate.rewards()
                    .reward(candidate)
                    .flatMap(reward -> reward.display().rarity())
                    .map(com.uxplima.crates.domain.reward.Rarity::order)
                    .orElse(Integer.MIN_VALUE);
            if (order > highest) {
                highest = order;
                bestSoFar = candidate;
            }
        }
        return bestSoFar;
    }

    private void announce(Player player, OpenCrate.Outcome.Opened opened) {
        Crate crate = opened.crate();
        for (Win win : opened.result().wins()) {
            Optional<Reward> reward = crate.rewards().reward(win.reward());
            if (reward.isEmpty()) {
                continue;
            }
            int order = reward.get()
                    .display()
                    .rarity()
                    .map(com.uxplima.crates.domain.reward.Rarity::order)
                    .orElse(Integer.MIN_VALUE);
            LastWinners board = winners;
            if (board != null) {
                board.record(
                        crate.id(),
                        player.getName(),
                        reward.get().display().name().in(messages.localeOf(player)));
            }
            if (reward.get().announce() || crate.broadcast().covers(order)) {
                announcer.announce(player.getUniqueId(), crate.id(), win.reward());
            }
        }
    }

    private static Optional<Reward> firstWinner(OpenCrate.Outcome.Opened opened) {
        for (Win win : opened.result().wins()) {
            Optional<Reward> reward = opened.crate().rewards().reward(win.reward());
            if (reward.isPresent()) {
                return reward;
            }
        }
        return Optional.empty();
    }

    private static Animation immediate() {
        return new Animation(
                "immediate",
                Reveal.IMMEDIATE,
                java.time.Duration.ZERO,
                java.time.Duration.ofMillis(50),
                "linear",
                List.of(),
                "",
                "",
                Reveal.INVENTORY_REEL,
                0,
                0);
    }

    public static WorldPosition positionOf(Location location) {
        Objects.requireNonNull(location, "location");
        return new WorldPosition(
                Objects.requireNonNull(location.getWorld(), "world").getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ());
    }
}
