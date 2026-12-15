package com.uxplima.crates.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.crates.application.port.RewardDelivery;
import com.uxplima.crates.domain.ItemSpec;
import com.uxplima.crates.domain.reward.MoneyGrant;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.NameFill;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class BukkitRewardDelivery implements RewardDelivery {

    private final Server server;
    private final Scheduler scheduler;
    private final KeyItems items;

    private final Wallet wallet;

    private final Function<Player, Locale> languageOf;

    public BukkitRewardDelivery(
            Server server, Scheduler scheduler, KeyItems items, Wallet wallet, Function<Player, Locale> languageOf) {
        this.languageOf = Objects.requireNonNull(languageOf, "languageOf");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.items = Objects.requireNonNull(items, "items");
    }

    @Override
    public Outcome give(UUID player, List<ItemSpec> specs, List<String> commands, List<MoneyGrant> money) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(specs, "specs");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(money, "money");
        Player online = server.getPlayer(player);
        if (online == null) {
            return Outcome.offline(specs);
        }
        List<ItemSpec> leftOver = addAll(online, specs);
        pay(online, money);
        run(online, commands);
        return new Outcome(true, leftOver);
    }

    private void pay(Player online, List<MoneyGrant> money) {
        for (MoneyGrant paid : money) {
            if (!wallet.deposit(online, paid.backend(), paid.amount().doubleValue())) {
                online.getServer()
                        .getLogger()
                        .warning("uxmCrates could not pay " + paid.amount() + " " + paid.backend() + " to "
                                + online.getName() + ": no economy on this server answers to that name.");
            }
        }
    }

    @Override
    public boolean hasRoomFor(UUID player, List<ItemSpec> specs) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(specs, "specs");
        Player online = server.getPlayer(player);
        if (online == null) {
            return false;
        }
        return freeSlots(online) >= specs.size();
    }

    private List<ItemSpec> addAll(Player player, List<ItemSpec> specs) {
        Locale locale = languageOf.apply(player);
        List<ItemSpec> leftOver = new ArrayList<>();
        for (ItemSpec spec : specs) {
            ItemStack stack = items.build(spec, locale);
            Map<Integer, ItemStack> rejected = player.getInventory().addItem(stack);
            if (!rejected.isEmpty()) {
                leftOver.add(spec);
            }
        }
        return List.copyOf(leftOver);
    }

    private void run(Player player, List<String> commands) {
        if (commands.isEmpty()) {
            return;
        }
        String name = player.getName();
        List<String> lines = new ArrayList<>(commands.size());
        for (String command : commands) {
            NameFill.into(command, name)
                    .ifPresentOrElse(
                            lines::add,
                            () -> player.getServer()
                                    .getLogger()
                                    .warning("uxmCrates skipped a reward command: " + name
                                            + " is not a name an account can have. " + command));
        }
        scheduler.global(() -> {
            for (String line : lines) {
                server.dispatchCommand(server.getConsoleSender(), line);
            }
        });
    }

    private static int freeSlots(Player player) {
        int free = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack == null || stack.getType().isAir()) {
                free++;
            }
        }
        return free;
    }
}
