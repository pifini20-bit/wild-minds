package com.wildminds.port.forge.network;

import com.wildminds.port.forge.network.simple.SimpleChannel;
import net.minecraft.resources.Identifier;

import java.util.function.Predicate;
import java.util.function.Supplier;

/** Forge's NetworkRegistry; the protocol version becomes part of the channel id, so mismatched pairs can't talk. */
public final class NetworkRegistry {
    public static final String ABSENT = "ABSENT";
    public static final String ACCEPTVANILLA = "ALLOWVANILLA";

    public static SimpleChannel newSimpleChannel(Identifier name, Supplier<String> version, Predicate<String> client, Predicate<String> server) {
        return SimpleChannel.newSimpleChannel(name.withSuffix("_v" + version.get().replaceAll("[^a-z0-9_.-]", "_")));
    }

    public static final class ChannelBuilder {
        private Identifier name;
        private Supplier<String> version = () -> "1";

        public static ChannelBuilder named(Identifier name) {
            ChannelBuilder b = new ChannelBuilder();
            b.name = name;
            return b;
        }

        public ChannelBuilder networkProtocolVersion(Supplier<String> version) { this.version = version; return this; }
        public ChannelBuilder clientAcceptedVersions(Predicate<String> p) { return this; }
        public ChannelBuilder serverAcceptedVersions(Predicate<String> p) { return this; }

        public SimpleChannel simpleChannel() {
            return newSimpleChannel(this.name, this.version, v -> true, v -> true);
        }
    }

    private NetworkRegistry() {}
}
