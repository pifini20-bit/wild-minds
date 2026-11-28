package com.wildminds.liveengine.compat.v26;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class StackIOImpl {
   private StackIOImpl() {
   }

   public static CompoundTag save(Entity holder, ItemStack stack, CompoundTag into) {
      if (!stack.isEmpty()) {
         ItemStack.CODEC.encodeStart(holder.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack)
            .ifSuccess(tag -> { if (tag instanceof CompoundTag saved) into.merge(saved); });
      }
      return into;
   }

   public static ItemStack load(Entity holder, CompoundTag saved) {
      return ItemStack.OPTIONAL_CODEC.parse(holder.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), saved).result().orElse(ItemStack.EMPTY);
   }
}
