package com.wildminds.liveengine.compat.v26;

import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** An item's own data, kept in its custom data component since 1.20.5 (a copy: changes go through {@link #edit}). */
public final class StackDataImpl {
   private StackDataImpl() {
   }

   @Nullable
   public static CompoundTag read(ItemStack stack) {
      CustomData data = stack.get(DataComponents.CUSTOM_DATA);
      return data == null ? null : data.copyTag();
   }

   public static boolean has(ItemStack stack) {
      CustomData data = stack.get(DataComponents.CUSTOM_DATA);
      return data != null && !data.isEmpty();
   }

   public static boolean has(ItemStack stack, String key) {
      CustomData data = stack.get(DataComponents.CUSTOM_DATA);
      return data != null && data.copyTag().contains(key);
   }

   public static void edit(ItemStack stack, Consumer<CompoundTag> edit) {
      CustomData.update(DataComponents.CUSTOM_DATA, stack, edit);
   }

   public static void editIfPresent(ItemStack stack, Consumer<CompoundTag> edit) {
      if (stack.has(DataComponents.CUSTOM_DATA)) {
         CustomData.update(DataComponents.CUSTOM_DATA, stack, edit);
      }
   }

   public static void write(ItemStack stack, CompoundTag data) {
      CustomData.set(DataComponents.CUSTOM_DATA, stack, data);
   }

   public static boolean hasName(ItemStack stack) {
      return stack.has(DataComponents.CUSTOM_NAME);
   }

   public static void setName(ItemStack stack, Component name) {
      stack.set(DataComponents.CUSTOM_NAME, name);
   }

   public static int dyeTint(ItemStack stack, int defaultRgb) {
      DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
      return dyed != null ? dyed.rgb() : defaultRgb;
   }

   public static void addRedX(ItemStack map, BlockPos target, String label) {
      MapItemSavedData.addTargetDecoration(map, target, label, MapDecorationTypes.RED_X);
   }
}
