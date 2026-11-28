package com.wildminds.liveengine.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

public abstract class SavedBook extends SavedData {
   protected abstract void write(CompoundTag var1);

   public CompoundTag save(CompoundTag tag) {
      this.write(tag);
      return tag;
   }
}
