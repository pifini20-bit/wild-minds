package com.wildminds.smithing;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * What melts in a smeltery: the metals (iron, gold, copper, netherite and the alloys made of them: rose gold, amethyst
 * bronze, steel, slimesteel) and what goes into the alloys (molten amethyst, slime, coal, ancient debris). In
 * millibuckets: an ingot is 90, a nugget 10, a block 810. Ores melt into more than a furnace gives (a raw ore half as
 * much again, an ore block twice), and old iron, gold, copper and netherite tools and armour melt back down.
 */
public enum Molten {
   IRON("iron", 0xE8642C, 800, Blocks.CONCRETE.orange(), Material.IRON),
   GOLD("gold", 0xF6C93A, 700, Blocks.CONCRETE.yellow(), Material.GOLD),
   COPPER("copper", 0xD8683E, 650, Blocks.DYED_TERRACOTTA.orange(), Material.COPPER),
   NETHERITE("netherite", 0x5A4A4A, 1200, Blocks.CONCRETE.black(), Material.NETHERITE),
   ROSE_GOLD("rose_gold", 0xF59A86, 700, Blocks.CONCRETE.pink(), Material.ROSE_GOLD),
   AMETHYST_BRONZE("amethyst_bronze", 0xB57AD6, 800, Blocks.CONCRETE.purple(), Material.AMETHYST_BRONZE),
   STEEL("steel", 0xA7B4BF, 950, Blocks.CONCRETE.lightGray(), Material.STEEL),
   SLIMESTEEL("slimesteel", 0x4FD3C3, 750, Blocks.CONCRETE.cyan(), Material.SLIMESTEEL),
   PIG_IRON("pig_iron", 0xE89A9A, 700, Blocks.CONCRETE.pink(), Material.PIG_IRON),
   HEPATIZON("hepatizon", 0x4E4F86, 1050, Blocks.CONCRETE.blue(), Material.HEPATIZON),
   AMETHYST("amethyst", 0xA77BE0, 900, Blocks.AMETHYST_BLOCK, null),
   SLIME("slime", 0x75C25A, 350, Blocks.SLIME_BLOCK, null),
   COAL("coal", 0x2C2826, 900, Blocks.DYED_TERRACOTTA.black(), null),
   DEBRIS("debris", 0x6E4A3E, 1100, Blocks.DYED_TERRACOTTA.brown(), null),
   CLAY("clay", 0xA4A8B8, 500, Blocks.CLAY, null),
   BLOOD("blood", 0x8E1414, 300, Blocks.CONCRETE.red(), null),
   OBSIDIAN("obsidian", 0x2A1E3E, 1000, Blocks.OBSIDIAN, Material.OBSIDIAN),
   QUARTZ("quartz", 0xEDE6DC, 900, Blocks.QUARTZ_BLOCK, null),
   // other mods' metals, melted from their items by the common tags
   TIN("tin", 0xB8C8D0, 525, Blocks.CONCRETE.lightGray(), Material.TIN),
   SILVER("silver", 0xCFE2EC, 790, Blocks.CONCRETE.white(), Material.SILVER),
   LEAD("lead", 0x55577A, 630, Blocks.CONCRETE.gray(), Material.LEAD),
   NICKEL("nickel", 0xC2BC8E, 950, Blocks.CONCRETE.yellow(), Material.NICKEL),
   ALUMINUM("aluminum", 0xD0D8DC, 525, Blocks.CONCRETE.white(), Material.ALUMINUM),
   ZINC("zinc", 0xAFBDA8, 520, Blocks.CONCRETE.lime(), Material.ZINC),
   PLATINUM("platinum", 0xA8D8EC, 1100, Blocks.CONCRETE.lightBlue(), Material.PLATINUM),
   OSMIUM("osmium", 0x96ACC2, 1050, Blocks.CONCRETE.lightBlue(), Material.OSMIUM),
   URANIUM("uranium", 0x62B842, 900, Blocks.CONCRETE.lime(), Material.URANIUM),
   COBALT("cobalt", 0x2A66CC, 1000, Blocks.CONCRETE.blue(), Material.COBALT),
   BRONZE("bronze", 0xD0904A, 700, Blocks.CONCRETE.orange(), Material.BRONZE),
   BRASS("brass", 0xE0BA52, 650, Blocks.CONCRETE.yellow(), Material.BRASS),
   ELECTRUM("electrum", 0xEEDC82, 700, Blocks.CONCRETE.yellow(), Material.ELECTRUM),
   INVAR("invar", 0xAEB8AC, 900, Blocks.CONCRETE.lightGray(), Material.INVAR),
   CONSTANTAN("constantan", 0xDC9672, 850, Blocks.CONCRETE.orange(), Material.CONSTANTAN);

   public static final int INGOT = 90;
   public static final int NUGGET = 10;
   public static final int BLOCK = 810;

   public final String id;
   public final int colour;
   /** How hot it melts (the hotter, the longer things take to melt). */
   public final int temperature;
   /** What it looks like, pooled in a smeltery or a cast. */
   public final Block look;
   /** The tool material it casts parts of, if any. */
   public final @Nullable Material material;

   Molten(String id, int colour, int temperature, Block look, @Nullable Material material) {
      this.id = id;
      this.colour = colour;
      this.temperature = temperature;
      this.look = look;
      this.material = material;
   }

   public static @Nullable Molten of(String id) {
      for (Molten m : values()) {
         if (m.id.equals(id)) {
            return m;
         }
      }

      return null;
   }

   public net.minecraft.network.chat.Component named() {
      return net.minecraft.network.chat.Component.translatable("molten.wildminds." + this.id);
   }

   /** What it casts as an ingot, a nugget, a block (null where there is none). */
   public @Nullable Item ingot() {
      return switch (this) {
         case IRON -> Items.IRON_INGOT;
         case GOLD -> Items.GOLD_INGOT;
         case COPPER -> Items.COPPER_INGOT;
         case NETHERITE -> Items.NETHERITE_INGOT;
         case ROSE_GOLD, AMETHYST_BRONZE, STEEL, SLIMESTEEL, PIG_IRON, HEPATIZON -> Smithing.ingot(this.material);
         default -> tagged("ingots");
      };
   }

   /** The first item of the common tag {@code c:<kind>/<this metal>} (another mod's ingot of it, say), if any. */
   private @Nullable Item tagged(String kind) {
      if (this.material == null) {
         return null;
      }

      var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(common(kind, this.id)).iterator();
      return it.hasNext() ? it.next().value() : null;
   }

   static net.minecraft.tags.TagKey<Item> common(String kind, String metal) {
      return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
         net.minecraft.resources.Identifier.fromNamespaceAndPath("c", kind + "/" + metal));
   }

   public @Nullable Item nugget() {
      return switch (this) {
         case IRON -> Items.IRON_NUGGET;
         case GOLD -> Items.GOLD_NUGGET;
         case COPPER -> Items.COPPER_NUGGET;
         case ROSE_GOLD, AMETHYST_BRONZE, STEEL, SLIMESTEEL, PIG_IRON, HEPATIZON -> Smithing.nugget(this.material);
         default -> tagged("nuggets");
      };
   }

   public @Nullable Item block() {
      return switch (this) {
         case IRON -> Items.IRON_BLOCK;
         case GOLD -> Items.GOLD_BLOCK;
         case COPPER -> Items.COPPER_BLOCK.weathering().unaffected();
         case NETHERITE -> Items.NETHERITE_BLOCK;
         case AMETHYST -> Items.AMETHYST_BLOCK;
         case SLIME -> Items.SLIME_BLOCK;
         case COAL -> Items.COAL_BLOCK;
         case OBSIDIAN -> Items.OBSIDIAN;
         case QUARTZ -> Items.QUARTZ_BLOCK;
         case CLAY -> Items.CLAY;
         case ROSE_GOLD, AMETHYST_BRONZE, STEEL, SLIMESTEEL, PIG_IRON, HEPATIZON -> Smithing.storage(this.material);
         default -> tagged("storage_blocks");
      };
   }

   /** How long (ticks) {@code mb} of it takes to melt. */
   public int meltTicks(int mb) {
      return Math.max(30, mb * this.temperature / 1500);
   }

   /** How long a cast of it takes to cool. */
   public int coolTicks(int mb) {
      return Math.max(20, Math.min(120, 20 + mb * this.temperature / 4000));
   }

   // ---- what melts into what

   /** What {@code s} (one of it) melts into, and how much. */
   public record Melt(Molten into, int mb) {
   }

   private static final Map<Item, Melt> MELTS = new HashMap<>();

   private static void melts(Molten m, int mb, Item... items) {
      for (Item i : items) {
         MELTS.put(i, new Melt(m, mb));
      }
   }

   /** The table of what melts (after Wild Minds' own items are made). */
   static void init() {
      int i = INGOT;
      // iron
      melts(IRON, i, Items.IRON_INGOT);
      melts(IRON, NUGGET, Items.IRON_NUGGET);
      melts(IRON, BLOCK, Items.IRON_BLOCK);
      melts(IRON, i * 3 / 2, Items.RAW_IRON);
      melts(IRON, BLOCK * 3 / 2, Items.RAW_IRON_BLOCK);
      melts(IRON, i * 2, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE);
      melts(IRON, i * 5, Items.IRON_HELMET);
      melts(IRON, i * 8, Items.IRON_CHESTPLATE);
      melts(IRON, i * 7, Items.IRON_LEGGINGS);
      melts(IRON, i * 4, Items.IRON_BOOTS);
      melts(IRON, i * 2, Items.IRON_SWORD, Items.IRON_HOE, Items.SHEARS, Items.IRON_DOOR);
      melts(IRON, i * 3, Items.IRON_PICKAXE, Items.IRON_AXE, Items.BUCKET);
      melts(IRON, i, Items.IRON_SHOVEL, Items.IRON_SPEAR);
      melts(IRON, i * 4, Items.IRON_TRAPDOOR);
      melts(IRON, i * 5, Items.MINECART, Items.HOPPER);
      melts(IRON, i * 7, Items.CAULDRON);
      melts(IRON, i * 31, Items.ANVIL);
      melts(IRON, i * 3 / 8, Items.IRON_BARS);
      // gold
      melts(GOLD, i, Items.GOLD_INGOT);
      melts(GOLD, NUGGET, Items.GOLD_NUGGET);
      melts(GOLD, BLOCK, Items.GOLD_BLOCK);
      melts(GOLD, i * 3 / 2, Items.RAW_GOLD);
      melts(GOLD, BLOCK * 3 / 2, Items.RAW_GOLD_BLOCK);
      melts(GOLD, i * 2, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE);
      melts(GOLD, NUGGET * 3, Items.NETHER_GOLD_ORE);
      melts(GOLD, i * 5, Items.GOLDEN_HELMET);
      melts(GOLD, i * 8, Items.GOLDEN_CHESTPLATE);
      melts(GOLD, i * 7, Items.GOLDEN_LEGGINGS);
      melts(GOLD, i * 4, Items.GOLDEN_BOOTS);
      melts(GOLD, i * 2, Items.GOLDEN_SWORD, Items.GOLDEN_HOE);
      melts(GOLD, i * 3, Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE);
      melts(GOLD, i, Items.GOLDEN_SHOVEL, Items.GOLDEN_SPEAR);
      // copper
      melts(COPPER, i, Items.COPPER_INGOT);
      melts(COPPER, NUGGET, Items.COPPER_NUGGET);
      melts(COPPER, BLOCK, Items.COPPER_BLOCK.weathering().unaffected());
      melts(COPPER, i * 3 / 2, Items.RAW_COPPER);
      melts(COPPER, BLOCK * 3 / 2, Items.RAW_COPPER_BLOCK);
      melts(COPPER, i * 4, Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE);
      melts(COPPER, i * 5, Items.COPPER_HELMET);
      melts(COPPER, i * 8, Items.COPPER_CHESTPLATE);
      melts(COPPER, i * 7, Items.COPPER_LEGGINGS);
      melts(COPPER, i * 4, Items.COPPER_BOOTS);
      melts(COPPER, i * 2, Items.COPPER_SWORD, Items.COPPER_HOE);
      melts(COPPER, i * 3, Items.COPPER_PICKAXE, Items.COPPER_AXE);
      melts(COPPER, i, Items.COPPER_SHOVEL);
      // netherite
      melts(NETHERITE, i, Items.NETHERITE_INGOT);
      melts(NETHERITE, BLOCK, Items.NETHERITE_BLOCK);
      melts(NETHERITE, i, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE,
         Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
      melts(DEBRIS, i, Items.NETHERITE_SCRAP);
      melts(DEBRIS, i * 2, Items.ANCIENT_DEBRIS);
      // what goes into alloys
      melts(AMETHYST, 100, Items.AMETHYST_SHARD);
      melts(AMETHYST, 400, Items.AMETHYST_BLOCK);
      melts(SLIME, 250, Items.SLIME_BALL);
      melts(SLIME, 2250, Items.SLIME_BLOCK);
      melts(COAL, 100, Items.COAL, Items.CHARCOAL);
      melts(COAL, 900, Items.COAL_BLOCK);
      melts(CLAY, 250, Items.CLAY_BALL);
      melts(CLAY, 1000, Items.CLAY);
      melts(CLAY, 250, Items.BRICK);
      melts(BLOOD, 100, Items.PORKCHOP, Items.BEEF, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.ROTTEN_FLESH);
      melts(OBSIDIAN, 1000, Items.OBSIDIAN);
      melts(QUARTZ, 100, Items.QUARTZ);
      melts(QUARTZ, 400, Items.QUARTZ_BLOCK);
      // Wild Minds' own ingots
      for (Molten m : List.of(ROSE_GOLD, AMETHYST_BRONZE, STEEL, SLIMESTEEL, PIG_IRON, HEPATIZON)) {
         melts(m, i, m.ingot());
         melts(m, NUGGET, m.nugget());
         melts(m, BLOCK, m.block());
      }
   }

   /** What melts, found by its tags (another mod's ingots, ores, gear...), as it was found; forgotten when the tags change. */
   private static final Map<Item, java.util.Optional<Melt>> FOUND = new java.util.concurrent.ConcurrentHashMap<>();
   private static final List<String> GEAR = List.of("helmet", "chestplate", "leggings", "boots", "sword", "pickaxe", "axe", "shovel", "hoe", "spear",
      "paxel", "hammer", "sickle", "knife", "dagger");

   /** Forgets what it found by tags (as the tags are read afresh). */
   public static void tagsChanged() {
      FOUND.clear();
   }

   /**
    * What {@code s} melts into, if it melts: the game's own metals and what goes into alloys; anything in the common tags
    * mods share for a metal (its ingots, nuggets, blocks, raw ores, raw blocks, ores, dusts: so any mod's iron ore, or tin,
    * melts); any mod's armour and tools of a metal, by their names ("tin_pickaxe" melts into tin); and parts and tools of
    * metal, back into their metal.
    */
   public static @Nullable Melt melt(ItemStack s) {
      Melt m = MELTS.get(s.getItem());
      if (m != null) {
         return m;
      }

      Part part = Smithing.part(s);
      Material mat = part == null ? null : PartItem.material(s);
      if (mat != null && mat.cast) {
         Molten into = of(mat);
         return into == null ? null : new Melt(into, part.millibuckets());
      }

      if (s.getItem() instanceof ModularTool t) {
         // (a tool of metal: its heads' metal, as much as went into them)
         ToolData d = Tools.data(s);
         if (d != null) {
            Molten into = of(d.material(0));
            if (into != null) {
               int mb = 0;
               for (int i = 0; i < t.type.parts.size(); i++) {
                  if (d.material(i) == d.material(0)) {
                     mb += t.type.parts.get(i).millibuckets();
                  }
               }

               return new Melt(into, mb);
            }
         }

         return null;
      }

      return FOUND.computeIfAbsent(s.getItem(), item -> java.util.Optional.ofNullable(byTags(s))).orElse(null);
   }

   private static @Nullable Melt byTags(ItemStack s) {
      for (Molten m : values()) {
         if (m.material == null) {
            continue;
         }

         String id = m.id;
         if (s.is(common("ingots", id))) {
            return new Melt(m, INGOT);
         } else if (s.is(common("nuggets", id))) {
            return new Melt(m, NUGGET);
         } else if (s.is(common("storage_blocks", "raw_" + id))) {
            return new Melt(m, BLOCK * 3 / 2);
         } else if (s.is(common("storage_blocks", id))) {
            return new Melt(m, BLOCK);
         } else if (s.is(common("raw_materials", id))) {
            return new Melt(m, INGOT * 3 / 2);
         } else if (s.is(common("ores", id))) {
            return new Melt(m, INGOT * 2);
         } else if (s.is(common("dusts", id))) {
            return new Melt(m, INGOT);
         }
      }

      // any mod's gear, by its name: "<metal>_<piece>"
      String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
      for (Molten m : values()) {
         if (m.material == null) {
            continue;
         }

         for (String piece : GEAR) {
            if (path.equals(m.id + "_" + piece) || path.endsWith("_" + m.id + "_" + piece)) {
               int ingots = switch (piece) {
                  case "helmet" -> 5;
                  case "chestplate" -> 8;
                  case "leggings" -> 7;
                  case "boots" -> 4;
                  case "pickaxe", "axe", "paxel", "hammer" -> 3;
                  case "sword", "hoe", "sickle" -> 2;
                  default -> 1;
               };
               return new Melt(m, ingots * INGOT);
            }
         }
      }

      return null;
   }

   /** The molten metal a cast material is cast from. */
   public static @Nullable Molten of(Material m) {
      for (Molten f : values()) {
         if (f.material == m) {
            return f;
         }
      }

      return null;
   }

   // ---- alloys: made in the smeltery, of what is molten in it, as it is there

   /** An alloy: so much of each of these makes so much of that. */
   public record Alloy(Molten makes, int mb, Map<Molten, Integer> of) {
   }

   public static final List<Alloy> ALLOYS = List.of(
      new Alloy(ROSE_GOLD, 2 * INGOT, Map.of(COPPER, INGOT, GOLD, INGOT)),
      new Alloy(AMETHYST_BRONZE, INGOT, Map.of(COPPER, INGOT, AMETHYST, 100)),
      new Alloy(STEEL, INGOT, Map.of(IRON, INGOT, COAL, 100)),
      new Alloy(SLIMESTEEL, INGOT, Map.of(IRON, INGOT, SLIME, 125)),
      new Alloy(NETHERITE, INGOT, Map.of(DEBRIS, 4 * INGOT, GOLD, 4 * INGOT)),
      new Alloy(PIG_IRON, 2 * INGOT, Map.of(IRON, INGOT, CLAY, 250, BLOOD, 100)),
      new Alloy(HEPATIZON, INGOT, Map.of(COPPER, 2 * INGOT, OBSIDIAN, 250, QUARTZ, 100)),
      new Alloy(BRONZE, 4 * INGOT, Map.of(COPPER, 3 * INGOT, TIN, INGOT)),
      new Alloy(BRASS, 2 * INGOT, Map.of(COPPER, INGOT, ZINC, INGOT)),
      new Alloy(ELECTRUM, 2 * INGOT, Map.of(GOLD, INGOT, SILVER, INGOT)),
      new Alloy(INVAR, 3 * INGOT, Map.of(IRON, 2 * INGOT, NICKEL, INGOT)),
      new Alloy(CONSTANTAN, 2 * INGOT, Map.of(COPPER, INGOT, NICKEL, INGOT)));
}
