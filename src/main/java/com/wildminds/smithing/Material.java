package com.wildminds.smithing;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a tool part can be made of, and what each brings to a tool, as in Tinkers' Construct. As a head: how long it
 * lasts, how fast it digs, how hard it hits and what it can mine (its tier: 0 wood and gold, 1 stone, 2 iron, 3
 * diamond, 4 netherite). As a handle: how it changes the heads' durability, speed and damage. As a binding: a little
 * more durability. As armour plating: its protection. Every part brings its material's trait.
 *
 * <p>What a material is made from is an item tag, {@code wildminds:materials/<id>}, so any mod's items (or a data
 * pack's) can be added to it: its planks are wood, its cobblestone stone, its tin ingots tin. The metals of other mods
 * (tin, silver, lead, nickel, aluminium, zinc, platinum, osmium, uranium, cobalt, and bronze, brass, electrum, invar and
 * constantan) are found by the common tags mods share ({@code c:ingots/tin}...), and show only when some mod has them.
 */
public enum Material {
   // shaped at a part builder
   WOOD("wood", 0x9F7A47, 0, 60, 2.0F, 0.0F, 1.0F, 1.0F, 1.0F, Trait.ECOLOGICAL, false, false),
   STONE("stone", 0x8A8A8A, 1, 130, 4.0F, 1.0F, 0.9F, 1.05F, 1.0F, Trait.STONEBOUND, false, false),
   FLINT("flint", 0x55524F, 1, 85, 5.0F, 1.5F, 0.85F, 1.0F, 1.05F, Trait.JAGGED, false, false),
   BONE("bone", 0xE6E1C8, 1, 100, 4.5F, 1.25F, 1.1F, 0.95F, 1.0F, Trait.SPLINTERING, false, false),
   CACTUS("cactus", 0x5E8B2E, 0, 210, 4.0F, 1.0F, 0.85F, 1.0F, 1.0F, Trait.PRICKLY, false, false),
   PAPER("paper", 0xEDE9DE, 0, 12, 0.5F, 0.0F, 0.1F, 1.0F, 0.9F, Trait.WRITABLE, false, false),
   PRISMARINE("prismarine", 0x5FA08E, 1, 430, 5.5F, 1.5F, 0.9F, 1.0F, 1.0F, Trait.AQUADYNAMIC, false, false),
   END_STONE("end_stone", 0xDBDBA0, 2, 420, 3.2F, 1.0F, 0.85F, 1.05F, 1.0F, Trait.ALIEN, false, false),
   NETHERRACK("netherrack", 0x8A3232, 1, 270, 4.5F, 2.0F, 0.85F, 1.0F, 1.05F, Trait.HELLISH, false, false),
   BLAZE("blaze", 0xF6B32A, 1, 160, 5.0F, 1.5F, 1.1F, 1.15F, 1.1F, Trait.AUTOSMELT, false, false),
   // cast in a smeltery (or forged by hand)
   COPPER("copper", 0xE07A4F, 1, 210, 5.0F, 1.0F, 0.95F, 1.05F, 1.0F, Trait.DWARVEN, true, false),
   IRON("iron", 0xD8D8D8, 2, 250, 6.0F, 2.0F, 1.1F, 0.95F, 1.05F, Trait.MAGNETIC, true, false),
   GOLD("gold", 0xFAD64A, 0, 60, 12.0F, 0.0F, 0.7F, 1.25F, 1.0F, Trait.LUSTROUS, true, false),
   OBSIDIAN("obsidian", 0x3B2754, 3, 139, 7.0F, 4.0F, 0.9F, 0.9F, 1.1F, Trait.DURITAE, true, false),
   ROSE_GOLD("rose_gold", 0xF2A08E, 1, 175, 9.0F, 1.0F, 1.0F, 1.1F, 1.0F, Trait.ENHANCED, true, false),
   AMETHYST_BRONZE("amethyst_bronze", 0xC28AD9, 2, 720, 6.0F, 1.5F, 1.1F, 1.0F, 1.05F, Trait.CRYSTALLINE, true, false),
   STEEL("steel", 0x8D9AA6, 2, 775, 6.5F, 2.5F, 1.15F, 1.0F, 1.1F, Trait.STURDY, true, false),
   SLIMESTEEL("slimesteel", 0x5ED6C6, 2, 1040, 6.0F, 2.5F, 1.2F, 1.0F, 1.0F, Trait.OVERSLIME, true, false),
   PIG_IRON("pig_iron", 0xE59A9A, 2, 580, 6.0F, 2.5F, 1.1F, 0.9F, 1.05F, Trait.TASTY, true, false),
   HEPATIZON("hepatizon", 0x5B5C8F, 3, 900, 8.0F, 2.5F, 1.1F, 1.15F, 1.0F, Trait.INSATIABLE, true, false),
   NETHERITE("netherite", 0x4D4040, 4, 2031, 9.5F, 4.0F, 1.2F, 1.05F, 1.1F, Trait.FIREPROOF, true, false),
   // other mods' metals (by the common tags)
   TIN("tin", 0xC6D2D8, 1, 180, 5.5F, 1.0F, 1.0F, 1.05F, 1.0F, Trait.LIGHTWEIGHT, true, true),
   SILVER("silver", 0xD9E8F0, 2, 210, 6.5F, 2.0F, 1.0F, 1.05F, 1.0F, Trait.HOLY, true, true),
   LEAD("lead", 0x5C5E7A, 2, 320, 4.5F, 3.0F, 1.1F, 0.9F, 1.1F, Trait.HEAVY, true, true),
   NICKEL("nickel", 0xC9C49A, 2, 300, 6.0F, 2.0F, 1.05F, 1.0F, 1.0F, Trait.MAGNETIC, true, true),
   ALUMINUM("aluminum", 0xD5DCE0, 1, 160, 7.0F, 1.0F, 0.9F, 1.15F, 0.95F, Trait.LIGHTWEIGHT, true, true),
   ZINC("zinc", 0xB8C4B2, 1, 190, 5.5F, 1.5F, 1.0F, 1.0F, 1.0F, Trait.DWARVEN, true, true),
   PLATINUM("platinum", 0xB4E0F0, 3, 650, 8.0F, 2.5F, 1.1F, 1.1F, 1.0F, Trait.LUSTROUS, true, true),
   OSMIUM("osmium", 0x9FB4C8, 2, 500, 6.0F, 2.5F, 1.15F, 1.0F, 1.05F, Trait.STURDY, true, true),
   URANIUM("uranium", 0x6AC04A, 2, 400, 6.0F, 3.0F, 1.0F, 1.0F, 1.1F, Trait.RADIANT, true, true),
   COBALT("cobalt", 0x2F6FD8, 3, 800, 9.0F, 2.5F, 1.1F, 1.2F, 1.0F, Trait.LIGHTWEIGHT, true, true),
   BRONZE("bronze", 0xD89A4A, 2, 430, 6.0F, 2.0F, 1.1F, 1.0F, 1.05F, Trait.STURDY, true, true),
   BRASS("brass", 0xE6C25A, 1, 260, 7.5F, 1.5F, 1.0F, 1.1F, 1.0F, Trait.LUSTROUS, true, true),
   ELECTRUM("electrum", 0xF2E38A, 1, 200, 11.0F, 1.0F, 0.9F, 1.2F, 1.0F, Trait.HOLY, true, true),
   INVAR("invar", 0xB7C1B6, 2, 600, 6.5F, 2.5F, 1.15F, 1.0F, 1.05F, Trait.STURDY, true, true),
   CONSTANTAN("constantan", 0xE4A07A, 2, 380, 6.0F, 2.0F, 1.05F, 1.05F, 1.0F, Trait.DWARVEN, true, true);

   public final String id;
   /** Its colour (for what is drawn plainly in it). */
   public final int colour;
   public final int tier;
   public final int durability;
   public final float speed;
   public final float attack;
   /** As a handle: times the heads' durability, speed and damage. */
   public final float handleDurability;
   public final float handleSpeed;
   public final float handleAttack;
   public final Trait trait;
   /** Cast from molten metal (else shaped at a part builder). */
   public final boolean cast;
   /** Another mod's metal: shown only when some mod has it. */
   public final boolean compat;
   private final TagKey<Item> tag;

   Material(String id, int colour, int tier, int durability, float speed, float attack, float handleDurability, float handleSpeed, float handleAttack,
      Trait trait, boolean cast, boolean compat) {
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
      this.compat = compat;
      this.tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "materials/" + id));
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

   /** What one unit of it is (at a part builder, or to mend with): anything in its tag. */
   public boolean unit(ItemStack s) {
      return !s.isEmpty() && s.is(this.tag);
   }

   /** Whether it is to be had in this game (another mod's metal, only if some mod has it). */
   public boolean available() {
      return !this.compat || BuiltInRegistries.ITEM.getTagOrEmpty(this.tag).iterator().hasNext();
   }

   /** The material a part builder makes {@code s} into, if any. */
   public static @Nullable Material shaped(ItemStack s) {
      for (Material m : values()) {
         if (!m.cast && m.unit(s)) {
            return m;
         }
      }

      return null;
   }

   /** The material {@code s} mends a tool of, if any. */
   public static @Nullable Material repairing(ItemStack s) {
      for (Material m : values()) {
         if (m.unit(s)) {
            return m;
         }
      }

      return null;
   }

   /** Armour plating of it: its protection (all four pieces together) and toughness. */
   public int armor() {
      return Math.max(4, Math.min(22, 5 + this.tier * 3 + (this.cast ? 2 : 0) + this.durability / 400));
   }

   public float toughness() {
      return this.tier >= 3 ? this.tier - 1.0F : this == STEEL || this == INVAR || this == OSMIUM ? 1.0F : 0.0F;
   }
}
