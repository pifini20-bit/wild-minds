package com.otectus.immersivesmithing.port;

import net.minecraft.server.level.ServerPlayer;

/** Forge's NetworkEvent.Context (Immersive Smithing port): handlers already run on the main thread. */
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
    }

    private NetworkEvent() {}
}
