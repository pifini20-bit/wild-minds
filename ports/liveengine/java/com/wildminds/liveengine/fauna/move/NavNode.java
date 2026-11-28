package com.wildminds.liveengine.fauna.move;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.MoveMode;

public record NavNode(int x, int y, int z, MoveMode mode) {
   public static NavNode of(BlockPos pos, MoveMode mode) {
      return new NavNode(pos.getX(), pos.getY(), pos.getZ(), mode);
   }

   public BlockPos pos() {
      return new BlockPos(this.x, this.y, this.z);
   }

   public Vec3 center() {
      return new Vec3(this.x + 0.5, this.y, this.z + 0.5);
   }
}
