package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * The tools of Tinkers' Construct put together here: what parts each takes (in order; a tool's materials follow it),
 * what it mines, how it holds up and hits beside its heads' materials, and what it does besides: the sledge hammer and
 * excavator break three by three, the broad axe fells whole trees, the kama harvests and shears, the cleaver beheads.
 * The broad tools (sledge hammer, excavator, broad axe, cleaver) are put together at a tool forge.
 */
public enum ToolType {
   PICKAXE("pickaxe", parts(Part.PICK_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), mines(BlockTags.MINEABLE_WITH_PICKAXE), 1.0F, 1.0F, 0.5F, 1.0F, 1.2F,
      Special.NONE),
   SLEDGE_HAMMER("sledge_hammer", parts(Part.HAMMER_HEAD, Part.TOUGH_HANDLE, Part.LARGE_PLATE, Part.LARGE_PLATE), mines(BlockTags.MINEABLE_WITH_PICKAXE),
      4.0F, 0.4F, 3.0F, 1.35F, 0.75F, Special.AREA),
   MATTOCK("mattock", parts(Part.SMALL_AXE_HEAD, Part.TOOL_HANDLE, Part.ADZE_HEAD), mines(BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_SHOVEL),
      1.25F, 0.95F, 1.5F, 1.1F, 0.9F, Special.NONE),
   PICKADZE("pickadze", parts(Part.PICK_HEAD, Part.TOOL_HANDLE, Part.ADZE_HEAD), mines(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_SHOVEL),
      1.1F, 0.9F, 0.5F, 1.0F, 1.2F, Special.NONE),
   EXCAVATOR("excavator", parts(Part.LARGE_PLATE, Part.TOUGH_HANDLE, Part.LARGE_PLATE, Part.TOOL_BINDING), mines(BlockTags.MINEABLE_WITH_SHOVEL),
      3.75F, 0.5F, 1.5F, 1.2F, 1.0F, Special.AREA),
   HAND_AXE("hand_axe", parts(Part.SMALL_AXE_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), mines(BlockTags.MINEABLE_WITH_AXE), 1.0F, 1.0F, 5.0F, 1.6F, 0.9F,
      Special.NONE),
   BROAD_AXE("broad_axe", parts(Part.BROAD_AXE_HEAD, Part.TOUGH_HANDLE, Part.LARGE_PLATE, Part.TOOL_BINDING), mines(BlockTags.MINEABLE_WITH_AXE), 4.25F,
      0.6F, 5.0F, 1.6F, 0.6F, Special.FELL),
   KAMA("kama", parts(Part.SMALL_BLADE, Part.TOOL_HANDLE, Part.TOOL_BINDING), mines(BlockTags.MINEABLE_WITH_HOE, BlockTags.LEAVES), 1.0F, 1.0F, 1.0F, 0.75F,
      1.6F, Special.HARVEST),
   DAGGER("dagger", parts(Part.SMALL_BLADE, Part.TOOL_HANDLE), mines(BlockTags.SWORD_EFFICIENT), 0.75F, 1.0F, 1.0F, 0.75F, 2.4F, Special.WEAPON),
   SWORD("sword", parts(Part.SMALL_BLADE, Part.TOOL_HANDLE, Part.TOOL_BINDING), mines(BlockTags.SWORD_EFFICIENT), 1.1F, 1.0F, 3.0F, 1.0F, 1.6F,
      Special.WEAPON),
   CLEAVER("cleaver", parts(Part.BROAD_BLADE, Part.TOUGH_HANDLE, Part.LARGE_PLATE), mines(BlockTags.SWORD_EFFICIENT), 3.5F, 1.0F, 6.0F, 1.5F, 0.9F,
      Special.BEHEAD),
   SCYTHE("scythe", parts(Part.BROAD_BLADE, Part.TOUGH_HANDLE, Part.TOUGH_BINDING, Part.TOUGH_HANDLE), mines(BlockTags.MINEABLE_WITH_HOE, BlockTags.LEAVES),
      3.0F, 0.8F, 2.5F, 1.0F, 0.9F, Special.HARVEST),
   VEIN_HAMMER("vein_hammer", parts(Part.HAMMER_HEAD, Part.TOUGH_HANDLE, Part.PICK_HEAD, Part.LARGE_PLATE), mines(BlockTags.MINEABLE_WITH_PICKAXE), 3.5F,
      0.5F, 3.0F, 1.3F, 0.75F, Special.VEIN),
   RAPIER("rapier", parts(Part.SMALL_BLADE, Part.HAND_GUARD, Part.TOOL_HANDLE), mines(BlockTags.SWORD_EFFICIENT), 0.9F, 1.0F, 1.5F, 0.85F, 2.2F,
      Special.WEAPON),
   KATANA("katana", parts(Part.BROAD_BLADE, Part.TOUGH_HANDLE, Part.WIDE_GUARD, Part.TOUGH_BINDING), mines(BlockTags.SWORD_EFFICIENT), 2.0F, 1.0F, 4.0F,
      1.1F, 1.6F, Special.WEAPON),
   FRYING_PAN("frying_pan", parts(Part.PAN, Part.TOOL_HANDLE), mines(BlockTags.SWORD_EFFICIENT), 1.0F, 1.0F, 1.5F, 0.9F, 1.0F, Special.BONK),
   BATTLESIGN("battlesign", parts(Part.SIGN_PLATE, Part.TOOL_HANDLE), mines(BlockTags.SWORD_EFFICIENT), 1.2F, 1.0F, 1.0F, 0.8F, 1.2F, Special.BONK),
   HELMET("plate_helmet", parts(Part.HELMET_PLATING, Part.MAILLE), List.of(), 0.8F, 1.0F, 0.0F, 0.0F, 4.0F, Special.ARMOR),
   CHESTPLATE("plate_chestplate", parts(Part.CHESTPLATE_PLATING, Part.MAILLE), List.of(), 1.0F, 1.0F, 0.0F, 0.0F, 4.0F, Special.ARMOR),
   LEGGINGS("plate_leggings", parts(Part.LEGGINGS_PLATING, Part.MAILLE), List.of(), 0.95F, 1.0F, 0.0F, 0.0F, 4.0F, Special.ARMOR),
   BOOTS("plate_boots", parts(Part.BOOTS_PLATING, Part.MAILLE), List.of(), 0.85F, 1.0F, 0.0F, 0.0F, 4.0F, Special.ARMOR);

   /** What a tool does beside mining and hitting. */
   public enum Special {
      NONE,
      /** Breaks three by three. */
      AREA,
      /** Fells a whole tree. */
      FELL,
      /** Harvests and replants crops three by three, and shears. */
      HARVEST,
      /** A weapon (looting, not fortune; it sweeps). */
      WEAPON,
      /** A weapon that may take its kill's head. */
      BEHEAD,
      /** Breaks a whole vein of ore at once. */
      VEIN,
      /** A weapon that knocks what it hits well back. */
      BONK,
      /** Armour. */
      ARMOR
   }

   public final String id;
   public final List<Part> parts;
   public final List<TagKey<Block>> mines;
   public final float durability;
   public final float speed;
   /** The tool's own damage, and times its heads' damage. */
   public final float attackBase;
   public final float attackScale;
   /** Swings a second. */
   public final float attackSpeed;
   public final Special special;

   ToolType(String id, List<Part> parts, List<TagKey<Block>> mines, float durability, float speed, float attackBase, float attackScale, float attackSpeed,
      Special special) {
      this.id = id;
      this.parts = parts;
      this.mines = mines;
      this.durability = durability;
      this.speed = speed;
      this.attackBase = attackBase;
      this.attackScale = attackScale;
      this.attackSpeed = attackSpeed;
      this.special = special;
   }

   private static List<Part> parts(Part... ps) {
      return List.of(ps);
   }

   @SafeVarargs
   private static List<TagKey<Block>> mines(TagKey<Block>... tags) {
      return List.of(tags);
   }

   /** The tool {@code parts} (in any order) make, if any. */
   public static @Nullable ToolType of(List<Part> parts) {
      for (ToolType t : values()) {
         if (parts.size() == t.parts.size() && same(parts, t.parts)) {
            return t;
         }
      }

      return null;
   }

   private static boolean same(List<Part> a, List<Part> b) {
      List<Part> left = new ArrayList<>(b);
      for (Part p : a) {
         if (!left.remove(p)) {
            return false;
         }
      }

      return left.isEmpty();
   }

   /** A weapon rather than a digging tool (looting, not fortune). */
   public boolean weapon() {
      return this.special == Special.WEAPON || this.special == Special.BEHEAD || this.special == Special.BONK;
   }

   /** Put together at a tool forge (not a tool station). */
   public boolean broad() {
      return this == SLEDGE_HAMMER || this == EXCAVATOR || this == BROAD_AXE || this == CLEAVER || this == SCYTHE || this == VEIN_HAMMER
         || this == KATANA;
   }

   public boolean armor() {
      return this.special == Special.ARMOR;
   }

   /** The armour slot it is worn in. */
   public net.minecraft.world.entity.EquipmentSlot slot() {
      return switch (this) {
         case HELMET -> net.minecraft.world.entity.EquipmentSlot.HEAD;
         case CHESTPLATE -> net.minecraft.world.entity.EquipmentSlot.CHEST;
         case LEGGINGS -> net.minecraft.world.entity.EquipmentSlot.LEGS;
         case BOOTS -> net.minecraft.world.entity.EquipmentSlot.FEET;
         default -> net.minecraft.world.entity.EquipmentSlot.MAINHAND;
      };
   }

   /** The order {@code parts} go in, for this tool: each as it is in its part list (null if they do not make it). */
   public @Nullable List<Integer> order(List<Part> given) {
      List<Integer> out = new ArrayList<>();
      boolean[] used = new boolean[given.size()];
      for (Part want : this.parts) {
         int found = -1;
         for (int i = 0; i < given.size(); i++) {
            if (!used[i] && given.get(i) == want) {
               found = i;
               break;
            }
         }

         if (found < 0) {
            return null;
         }

         used[found] = true;
         out.add(found);
      }

      return out;
   }
}
