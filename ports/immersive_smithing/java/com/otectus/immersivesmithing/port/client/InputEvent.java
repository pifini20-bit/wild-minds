package com.otectus.immersivesmithing.port.client;

import net.minecraft.world.InteractionHand;

/** Forge's InputEvent.InteractionKeyMappingTriggered (Immersive Smithing port), raised by mixin/client/MinecraftInteractionMixin. */
public final class InputEvent {
    public static final class InteractionKeyMappingTriggered {
        public enum Kind { ATTACK, USE_ITEM, PICK_BLOCK }

        private final Kind kind;
        private final InteractionHand hand;
        private boolean canceled;
        private boolean swingHand = true;

        public InteractionKeyMappingTriggered(Kind kind, InteractionHand hand) {
            this.kind = kind;
            this.hand = hand;
        }

        public boolean isAttack() { return this.kind == Kind.ATTACK; }
        public boolean isUseItem() { return this.kind == Kind.USE_ITEM; }
        public boolean isPickBlock() { return this.kind == Kind.PICK_BLOCK; }
        public InteractionHand getHand() { return this.hand; }
        public void setCanceled(boolean canceled) { this.canceled = canceled; }
        public boolean isCanceled() { return this.canceled; }
        public void setSwingHand(boolean swing) { this.swingHand = swing; }
        public boolean shouldSwingHand() { return this.swingHand; }
    }

    private InputEvent() {}
}
