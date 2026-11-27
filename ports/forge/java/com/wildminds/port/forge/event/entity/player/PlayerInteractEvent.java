package com.wildminds.port.forge.event.entity.player;

import com.wildminds.port.forge.eventbus.api.Cancelable;
import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class PlayerInteractEvent extends PlayerEvent {
    private final InteractionHand hand;
    private final BlockPos pos;
    @Nullable private final Direction face;
    private InteractionResult cancellationResult = InteractionResult.PASS;

    protected PlayerInteractEvent(Player player, InteractionHand hand, BlockPos pos, @Nullable Direction face) {
        super(player);
        this.hand = hand;
        this.pos = pos;
        this.face = face;
    }

    public InteractionHand getHand() { return this.hand; }
    public ItemStack getItemStack() { return getEntity().getItemInHand(this.hand); }
    public BlockPos getPos() { return this.pos; }
    @Nullable public Direction getFace() { return this.face; }
    public Level getLevel() { return getEntity().level(); }
    public InteractionResult getCancellationResult() { return this.cancellationResult; }
    public void setCancellationResult(InteractionResult result) { this.cancellationResult = result; }

    @Cancelable
    public static class RightClickBlock extends PlayerInteractEvent {
        private Event.Result useBlock = Event.Result.DEFAULT;
        private Event.Result useItem = Event.Result.DEFAULT;
        private final BlockHitResult hit;

        public RightClickBlock(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hit) {
            super(player, hand, pos, hit.getDirection());
            this.hit = hit;
        }

        public BlockHitResult getHitVec() { return this.hit; }
        public Event.Result getUseBlock() { return this.useBlock; }
        public Event.Result getUseItem() { return this.useItem; }
        public void setUseBlock(Event.Result r) { this.useBlock = r; }
        public void setUseItem(Event.Result r) { this.useItem = r; }
    }

    @Cancelable
    public static class RightClickItem extends PlayerInteractEvent {
        public RightClickItem(Player player, InteractionHand hand) {
            super(player, hand, player.blockPosition(), null);
        }
    }

    @Cancelable
    public static class EntityInteract extends PlayerInteractEvent {
        private final Entity target;

        public EntityInteract(Player player, InteractionHand hand, Entity target) {
            super(player, hand, target.blockPosition(), null);
            this.target = target;
        }

        public Entity getTarget() { return this.target; }
    }

    @Cancelable
    public static class LeftClickBlock extends PlayerInteractEvent {
        public enum Action { START, STOP, ABORT, CLIENT_HOLD }
        private final Action action;

        public LeftClickBlock(Player player, BlockPos pos, Direction face, Action action) {
            super(player, InteractionHand.MAIN_HAND, pos, face);
            this.action = action;
        }

        public Action getAction() { return this.action; }
    }
}
