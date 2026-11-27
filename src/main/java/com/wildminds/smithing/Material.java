package com.wildminds.smithing;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * What a tool part can be made of, and what each brings to a tool. As a head: how long it lasts, how fast it digs, how
 * hard it hits and what it can mine (its tier: 0 wood and gold, 1 stone, 2 iron, 3 diamond, 4 netherite). As a handle:
 * how it changes the head's durability, speed and damage. As a binding or guard: a little more durability. Every part
 * brings its material's trait. Wood, stone, flint and bone are shaped at a part builder; the metals are melted in a
 * smeltery and cast.
 */
public enum Material {
   WOOD("wood", 0x9F7A47, 0, 60, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, Trait.ECOLOGICAL, false),
   STONE("stone", 0x8A8A8A, 1, 130, 4.0F, 1.0F, 0.9F, 1.05F, 1.0F, Trait.STONEBOUND, false),
   FLINT("flint", 0x55524F, 1, 85, 5.0F, 1.5F, 0.85F, 1.0F, 1.05F, Trait.JAGGED, false),
   BONE("bone", 0xE6E1C8, 1, 100, 4.5F, 1.25F, 1.1F, 0.95F, 1.0F, Trait.SPLINTERING, false),
   COPPER("copper", 0xE07A4F, 1, 210, 5.0F, 1.0F, 0.95F, 1.05F, 1.0F, Trait.DWARVEN, true),
   IRON("iron", 0xD8D8D8, 2, 250, 6.0F, 2.0F, 1.1F, 0.95F, 1.05F, Trait.MAGNETIC, true),
   GOLD("gold", 0xFAD64A, 0, 60, 12.0F, 0.0F, 0.7F, 1.25F, 1.0F, Trait.LUSTROUS, true),
   ROSE_GOLD("rose_gold", 0xF2A08E, 1, 175, 9.0F, 1.0F, 1.0F, 1.1F, 1.0F, Trait.ENHANCED, true),
   AMETHYST_BRONZE("amethyst_bronze", 0xC28AD9, 2, 720, 6.0F, 1.5F, 1.1F, 1.0F, 1.05F, Trait.CRYSTALLINE, true),
   STEEL("steel", 0x8D9AA6, 2, 775, 6.5F, 2.5F, 1.15F, 1.0F, 1.1F, Trait.STURDY, true),
   SLIMESTEEL("slimesteel", 0x5ED6C6, 2, 1040, 6.0F, 2.5F, 1.2F, 1.0F, 1.0F, Trait.OVERSLIME, true),
   PIG_IRON("pig_iron", 0xE59A9A, 2, 580, 6.0F, 2.5F, 1.1F, 0.9F, 1.05F, Trait.TASTY, true),
   HEPATIZON("hepatizon", 0x5B5C8F, 3, 900, 8.0F, 2.5F, 1.1F, 1.15F, 1.0F, Trait.INSATIABLE, true),
   NETHERITE("netherite", 0x4D4040, 4, 2031, 9.5F, 4.0F, 1.2F, 1.05F, 1.1F, Trait.FIREPROOF, true);

   public final String id;
   /** Its colour, as its parts are tinted. */
   public final int colour;
   public final int tier;
   public final int durability;
   public final float speed;
   public final float attack;
   /** As a handle: times the head's durability, speed and damage. */
   public final float handleDurability;
   public final float handleSpeed;
   public final float handleAttack;
   public final Trait trait;
   /** Cast from molten metal (else shaped at a part builder). */
   public final boolean cast;

   Material(String id, int colour, int tier, int durability, float speed, float attack, float handleDurability, float handleSpeed, float handleAttack,
      Trait trait, boolean cast) {
      this.id = id;
      this.colour = colour;
      this.tier = tier;
      this.durability = durability;
      this.speed = speed;
      this.attack = attack;
      this.handleDurability = handleDurability;
      this.handleSpeed = handleSpeed;
      this.handleAttack = handleAttack;
      this.trait = trait;
      this.cast = cast;
   }

   public static @Nullable Material of(String id) {
      for (Material m : values()) {
         if (m.id.equals(id)) {
            return m;
         }
      }

      return null;
   }

   /** Its name, translated ("Rose Gold"). */
   public net.minecraft.network.chat.Component named() {
      return net.minecraft.network.chat.Component.translatable("material.wildminds." + this.id);
   }

   /** What a tool's mining tier is called. */
   public static String tierName(int tier) {
      return switch (tier) {
         case 0 -> "Wood";
         case 1 -> "Stone";
         case 2 -> "Iron";
         case 3 -> "Diamond";
         default -> "Netherite";
      };
   }

   /** What one unit of it is, at a part builder or to repair with: a plank, a cobblestone, a flint, a bone, an ingot. */
   public boolean unit(ItemStack s) {
      return this.unitTest().test(s);
   }

   private Predicate<ItemStack> unitTest() {
      return switch (this) {
         case WOOD -> s -> s.is(ItemTags.PLANKS);
         case STONE -> s -> s.is(ItemTags.STONE_TOOL_MATERIALS);
         case FLINT -> s -> s.is(Items.FLINT);
         case BONE -> s -> s.is(Items.BONE);
         case COPPER -> s -> s.is(Items.COPPER_INGOT);
         case IRON -> s -> s.is(Items.IRON_INGOT);
         case GOLD -> s -> s.is(Items.GOLD_INGOT);
         case NETHERITE -> s -> s.is(Items.NETHERITE_INGOT);
         default -> s -> s.is(Smithing.ingot(this));
      };
   }

   /** The material a part builder makes {@code s} into, if any. */
   public static @Nullable Material shaped(ItemStack s) {
      for (Material m : List.of(WOOD, STONE, FLINT, BONE)) {
         if (m.unit(s)) {
            return m;
         }
      }

      return null;
   }

   /** The material {@code s} repairs a tool of, if any. */
   public static @Nullable Material repairing(ItemStack s) {
      for (Material m : values()) {
         if (m.unit(s)) {
            return m;
         }
      }

      return null;
   }
}
