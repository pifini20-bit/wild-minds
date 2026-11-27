package com.wildminds.port.forge.event.level;

import com.wildminds.port.forge.eventbus.api.Cancelable;
import com.wildminds.port.forge.eventbus.api.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEvent extends Event {
    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState state;

    public BlockEvent(LevelAccessor level, BlockPos pos, BlockState state) {
        this.level = level;
        this.pos = pos;
        this.state = state;
    }

    public LevelAccessor getLevel() { return this.level; }
    public BlockPos getPos() { return this.pos; }
    public BlockState getState() { return this.state; }

    @Cancelable
    public static class BreakEvent extends BlockEvent {
        private final Player player;
        private int exp;

        public BreakEvent(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() { return this.player; }
        public int getExpToDrop() { return this.exp; }
        public void setExpToDrop(int exp) { this.exp = exp; }
    }
}
