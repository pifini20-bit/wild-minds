package com.wildminds.liveengine.fauna.know;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public record Bed(BlockPos at, float score, Bed.Source source, long seen) {
   private static final String KEY = "Bed";

   public boolean isRoost() {
      return this.source == Bed.Source.ROOST;
   }

   public Vec3 centre() {
      return Vec3.atBottomCenterOf(this.at);
   }

   public void save(CompoundTag tag) {
      CompoundTag out = new CompoundTag();
      out.putInt("X", this.at.getX());
      out.putInt("Y", this.at.getY());
      out.putInt("Z", this.at.getZ());
      out.putFloat("Score", this.score);
      out.putString("Source", this.source.name());
      out.putLong("Seen", this.seen);
      tag.put("Bed", out);
   }

   @Nullable
   public static Bed load(CompoundTag tag) {
      if (!tag.contains("Bed")) {
         return null;
      } else {
         CompoundTag in = tag.getCompoundOrEmpty("Bed");

         Bed.Source source;
         try {
            source = Bed.Source.valueOf(in.getStringOr("Source", ""));
         } catch (IllegalArgumentException var4) {
            return null;
         }

         return new Bed(new BlockPos(in.getIntOr("X", 0), in.getIntOr("Y", 0), in.getIntOr("Z", 0)), in.getFloatOr("Score", 0.0F), source, in.getLongOr("Seen", 0L));
      }
   }

   public static enum Source {
      ROOST,
      FOUND;
   }
}
