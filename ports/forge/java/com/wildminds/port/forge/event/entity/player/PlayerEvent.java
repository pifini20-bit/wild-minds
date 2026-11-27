package com.wildminds.port.forge.event.entity.player;

import com.wildminds.port.forge.event.entity.living.LivingEvent;
import com.wildminds.port.forge.eventbus.api.Cancelable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class PlayerEvent extends LivingEvent {
    private final Player player;

    public PlayerEvent(Player player) {
        super(player);
        this.player = player;
    }

    @Override
    public Player getEntity() {
        return this.player;
    }

    public static class PlayerLoggedInEvent extends PlayerEvent {
        public PlayerLoggedInEvent(Player p) { super(p); }
    }

    public static class PlayerLoggedOutEvent extends PlayerEvent {
        public PlayerLoggedOutEvent(Player p) { super(p); }
    }

    public static class PlayerRespawnEvent extends PlayerEvent {
        private final boolean endConquered;
        public PlayerRespawnEvent(Player p, boolean endConquered) { super(p); this.endConquered = endConquered; }
        public boolean isEndConquered() { return this.endConquered; }
    }

    public static class PlayerChangedDimensionEvent extends PlayerEvent {
        public PlayerChangedDimensionEvent(Player p) { super(p); }
    }

    public static class Clone extends PlayerEvent {
        private final Player original;
        private final boolean wasDeath;
        public Clone(Player p, Player original, boolean wasDeath) { super(p); this.original = original; this.wasDeath = wasDeath; }
        public Player getOriginal() { return this.original; }
        public boolean isWasDeath() { return this.wasDeath; }
    }

    public static class ItemCraftedEvent extends PlayerEvent {
        private final ItemStack crafting;
        private final Container inventory;
        public ItemCraftedEvent(Player p, ItemStack crafting, Container inventory) { super(p); this.crafting = crafting; this.inventory = inventory; }
        public ItemStack getCrafting() { return this.crafting; }
        public Container getInventory() { return this.inventory; }
    }

    public static class ItemSmeltedEvent extends PlayerEvent {
        private final ItemStack smelting;
        public ItemSmeltedEvent(Player p, ItemStack smelting) { super(p); this.smelting = smelting; }
        public ItemStack getSmelting() { return this.smelting; }
    }

    public static class ItemPickupEvent extends PlayerEvent {
        private final ItemStack stack;
        public ItemPickupEvent(Player p, ItemStack stack) { super(p); this.stack = stack; }
        public ItemStack getStack() { return this.stack; }
    }

    @Cancelable
    public static class BreakSpeed extends PlayerEvent {
        private final BlockState state;
        private final float originalSpeed;
        private float newSpeed;
        @Nullable private final BlockPos pos;
        public BreakSpeed(Player p, BlockState state, float speed, @Nullable BlockPos pos) {
            super(p);
            this.state = state;
            this.originalSpeed = speed;
            this.newSpeed = speed;
            this.pos = pos;
        }
        public BlockState getState() { return this.state; }
        public float getOriginalSpeed() { return this.originalSpeed; }
        public float getNewSpeed() { return this.newSpeed; }
        public void setNewSpeed(float speed) { this.newSpeed = speed; }
        public Optional<BlockPos> getPosition() { return Optional.ofNullable(this.pos); }
    }

    public static class HarvestCheck extends PlayerEvent {
        private final BlockState state;
        private boolean success;
        public HarvestCheck(Player p, BlockState state, boolean success) { super(p); this.state = state; this.success = success; }
        public BlockState getTargetBlock() { return this.state; }
        public boolean canHarvest() { return this.success; }
        public void setCanHarvest(boolean success) { this.success = success; }
    }
}
