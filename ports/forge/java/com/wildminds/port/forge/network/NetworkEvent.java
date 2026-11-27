package com.wildminds.port.forge.network;

import net.minecraft.server.level.ServerPlayer;

/** Forge's NetworkEvent.Context: handlers already run on the main thread. */
public final class NetworkEvent {
    public static final class Context {
        private final ServerPlayer sender;

        public Context(ServerPlayer sender) {
            this.sender = sender;
        }

        public ServerPlayer getSender() {
            return this.sender;
        }

        public void enqueueWork(Runnable work) {
            work.run();
        }

        public void setPacketHandled(boolean handled) {
        }

        public com.wildminds.port.forge.network.NetworkDirection getDirection() {
            return this.sender == null ? NetworkDirection.PLAY_TO_CLIENT : NetworkDirection.PLAY_TO_SERVER;
        }
    }

    private NetworkEvent() {}
}
