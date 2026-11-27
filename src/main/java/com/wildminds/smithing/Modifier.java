package com.wildminds.smithing;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * What can be added to a tool at a tool station, each taking one of its modifier slots for each level: what it takes
 * (consumed), how many levels it goes to, and what it does.
 */
public enum Modifier {
   HASTE("haste", Items.REDSTONE_BLOCK, 1, 3, "+2 mining speed a level", false, true),
   SHARPNESS("sharpness", Items.QUARTZ_BLOCK, 1, 3, "+1.25 attack damage a level", true, true),
   LUCK("luck", Items.LAPIS_BLOCK, 1, 3, "Fortune (Looting on a sword)", true, true),
   SILKY("silky", Items.COBWEB, 4, 1, "Silk Touch", false, true),
   REINFORCED("reinforced", Items.OBSIDIAN, 2, 3, "Wears more slowly", true, true),
   FIERY("fiery", Items.BLAZE_ROD, 1, 2, "Sets what it hits alight", true, false),
   KNOCKBACK("knockback", Items.PISTON, 1, 2, "Knocks what it hits back", true, false),
   DIAMOND("diamond", Items.DIAMOND, 1, 1, "+500 durability, +0.5 attack and speed, mines as diamond", true, true),
   EMERALD("emerald", Items.EMERALD, 1, 1, "Half as much durability again, mines as iron", true, true),
   NETHERITE("netherite", Items.NETHERITE_INGOT, 1, 1, "A fifth better at everything, mines as netherite (after diamond)", true, true);

   public final String id;
   public final Item item;
   /** How many of {@code item} a level takes. */
   public final int count;
   public final int max;
   public final String does;
   public final boolean onWeapons;
   public final boolean onTools;

   Modifier(String id, Item item, int count, int max, String does, boolean onWeapons, boolean onTools) {
      this.id = id;
      this.item = item;
      this.count = count;
      this.max = max;
      this.does = does;
      this.onWeapons = onWeapons;
      this.onTools = onTools;
   }

   public static @Nullable Modifier of(String id) {
      for (Modifier m : values()) {
         if (m.id.equals(id)) {
            return m;
         }
      }

      return null;
   }

   /** The modifier {@code s} adds, if any. */
   public static @Nullable Modifier adding(ItemStack s) {
      for (Modifier m : values()) {
         if (s.is(m.item)) {
            return m;
         }
      }

      return null;
   }

   public net.minecraft.network.chat.Component named() {
      return net.minecraft.network.chat.Component.translatable("modifier.wildminds." + this.id);
   }

   /** Whether it suits a {@code type}. */
   public boolean suits(ToolType type) {
      return type.weapon() ? this.onWeapons : this.onTools;
   }
}
