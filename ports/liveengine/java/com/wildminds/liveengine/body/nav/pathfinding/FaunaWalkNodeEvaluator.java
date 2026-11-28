package com.wildminds.liveengine.body.nav.pathfinding;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.wildminds.liveengine.compat.Entities;

public class FaunaWalkNodeEvaluator extends WalkNodeEvaluator {
   private static final int MAX_GROUND_DROP = 4;
   public static final double JUMP_SLACK = 0.125;
   private double hopHeight;
   private double hopLift;
   private int hopLimit;
   private boolean climbing;
   private int footprintRadius;
   @Nullable
   private Vec3 startAt;

   public void setHopHeight(double blocks) {
      this.hopHeight = Math.max(0.0, blocks);
   }

   static double hopLift(double hopHeight, double stepHeight) {
      double gate = Math.max(1.125, stepHeight);
      return Math.max(0.0, hopHeight + 0.125 - gate);
   }

   static boolean passesJumpGate(double to, double from, double lift, double stepHeight) {
      return to - (from + lift) <= Math.max(1.125, stepHeight);
   }

   private void prepareHop(double stepHeight) {
      this.hopLift = hopLift(this.hopHeight, stepHeight);
      this.hopLimit = Mth.floor(this.hopHeight);
      this.climbing = false;
   }

   public void prepare(PathNavigationRegion level, Mob mob) {
      super.prepare(level, mob);
      int cells = BodyFit.cells(mob.getBbWidth());
      this.footprintRadius = -BodyFit.low(cells);
      this.entityWidth = cells;
      this.entityDepth = this.entityWidth;
      this.entityHeight = Mth.ceil(mob.getBbHeight());
      this.prepareHop(Entities.stepHeight(mob));
   }

   public PathType getPathTypeOfMob(net.minecraft.world.level.pathfinder.PathfindingContext context, int x, int y, int z, Mob mob) {
      return super.getPathTypeOfMob(context, x - this.footprintRadius, y, z - this.footprintRadius, mob);
   }

   public PathType getPathType(net.minecraft.world.level.pathfinder.PathfindingContext context, int x, int y, int z) {
      PathType type = super.getPathType(context, x, y, z);
      MutableBlockPos at = new MutableBlockPos(x, y, z);
      return type == PathType.OPEN && holds(context.level(), at) ? checkNeighbourBlocks(context, x, y, z, PathType.WALKABLE) : type;
   }

   protected double getFloorLevel(BlockPos pos) {
      double floor = WalkNodeEvaluator.getFloorLevel(this.currentContext.level(), pos);
      if (floor >= pos.getY()) {
         return floor;
      } else {
         VoxelShape shape = this.currentContext.level().getBlockState(pos).getCollisionShape(this.currentContext.level(), pos);
         return shape.isEmpty() ? floor : pos.getY() + shape.max(Axis.Y);
      }
   }

   static boolean holds(BlockGetter level, BlockPos pos) {
      return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
   }

   public void startAt(@Nullable Vec3 at) {
      this.startAt = at;
   }

   private Vec3 from() {
      return this.startAt != null ? this.startAt : this.mob.position();
   }

   public Node getStart() {
      Vec3 at = this.from();
      int y;
      if (this.canFloat() && this.mob.isInWater()) {
         y = Mth.floor(at.y);
         MutableBlockPos mutable = new MutableBlockPos();
         BlockState state = this.currentContext.level().getBlockState(mutable.set(at.x(), y, at.z()));

         while (state.getFluidState().is(FluidTags.WATER)) {
            state = this.currentContext.level().getBlockState(mutable.set(at.x(), ++y, at.z()));
         }

         y--;
      } else if (this.mob.onGround()) {
         y = Mth.floor(at.y + 0.5);
      } else {
         BlockPos scan = BlockPos.containing(at);

         while (
            scan.getY() > this.mob.level().getMinY()
               && this.currentContext.level().getBlockState(scan).getCollisionShape(this.currentContext.level(), scan).isEmpty()
               && this.currentContext.level().getFluidState(scan).isEmpty()
         ) {
            scan = scan.below();
         }

         y = this.currentContext.level().getFluidState(scan).isEmpty() ? scan.above().getY() : scan.getY();
      }

      return this.getStartNode(new BlockPos(BodyFit.node(at.x(), this.entityWidth), y, BodyFit.node(at.z(), this.entityDepth)));
   }

   public Node nodeAt(int x, int y, int z) {
      return this.getNode(x, y, z);
   }

   public boolean groundStandable(int x, int y, int z) {
      PathType type = this.getCachedPathType(x, y, z);
      return this.mob.getPathfindingMalus(type) >= 0.0F && type != PathType.OPEN;
   }

   @Nullable
   protected Node findAcceptedNode(int pX, int pY, int pZ, int pVerticalDeltaLimit, double pNodeFloorLevel, Direction pDirection, PathType pPathType) {
      if (this.hopLift > 0.0 && !this.climbing && pVerticalDeltaLimit > 0) {
         this.climbing = true;

         Node var9;
         try {
            var9 = this.acceptNode(pX, pY, pZ, Math.max(pVerticalDeltaLimit, this.hopLimit), pNodeFloorLevel + this.hopLift, pDirection, pPathType);
         } finally {
            this.climbing = false;
         }

         return var9;
      } else {
         return this.acceptNode(pX, pY, pZ, pVerticalDeltaLimit, pNodeFloorLevel, pDirection, pPathType);
      }
   }

   @Nullable
   private Node acceptNode(int pX, int pY, int pZ, int pVerticalDeltaLimit, double pNodeFloorLevel, Direction pDirection, PathType pPathType) {
      if (pPathType == PathType.FENCE) {
         pPathType = PathType.BLOCKED;
      }

      Node node = super.findAcceptedNode(pX, pY, pZ, pVerticalDeltaLimit, pNodeFloorLevel, pDirection, pPathType);
      if (node != null && node.type != PathType.BLOCKED && pY - node.y > 4) {
         return null;
      } else {
         return node != null && refusesDoorway(node.type, this.mob.getBbWidth()) ? null : node;
      }
   }

   static boolean refusesDoorway(PathType type, double width) {
      return (type == PathType.WALKABLE_DOOR || type == PathType.DOOR_OPEN) && !BodyFit.passesDoorway(width);
   }
}
