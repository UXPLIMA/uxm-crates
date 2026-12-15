package com.uxplima.crates.adapter.inbound.reveal;

import java.lang.reflect.InvocationTargetException;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import org.slf4j.Logger;

public final class PacketLayer {

    private static final String IMPLEMENTATION = "internal.NmsHologramPackets";

    private final Optional<HologramPackets> packets;

    private PacketLayer(Optional<HologramPackets> packets) {
        this.packets = packets;
    }

    public static PacketLayer bind(Logger logger) {
        Objects.requireNonNull(logger, "logger");
        try {
            PacketSender sender = new PacketSender(new ChannelResolver());
            Class<?> type = Class.forName(HologramPackets.class.getPackageName() + "." + IMPLEMENTATION);
            Object built = type.getConstructor(PacketSender.class).newInstance(sender);
            return new PacketLayer(Optional.of((HologramPackets) built));
        } catch (ClassNotFoundException
                | NoSuchMethodException
                | InstantiationException
                | IllegalAccessException
                | InvocationTargetException
                | RuntimeException unavailable) {
            logger.warn(
                    "The packet display layer is not available on this server, so a crate that asks for a world"
                            + " reveal is drawn in a window instead.",
                    unavailable);
            return new PacketLayer(Optional.empty());
        }
    }

    public static PacketLayer none() {
        return new PacketLayer(Optional.empty());
    }

    public boolean available() {
        return packets.isPresent();
    }

    public Optional<HologramPackets> packets() {
        return packets;
    }
}
