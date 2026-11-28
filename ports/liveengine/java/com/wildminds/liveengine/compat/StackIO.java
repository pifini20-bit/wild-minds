package com.wildminds.liveengine.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import com.wildminds.liveengine.compat.v20.StackIOImpl;

public final class StackIO {
   private StackIO() {
   }

   public static CompoundTag save(Entity holder, ItemStack stack, CompoundTag into) {
      return StackIOImpl.save(holder, stack, into);
   }

   public static ItemStack load(Entity holder, CompoundTag saved) {
      return StackIOImpl.load(holder, saved);
   }
}
