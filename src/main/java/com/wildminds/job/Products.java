package com.wildminds.job;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.Identifier;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jspecify.annotations.Nullable;

/**
 * What each trade makes at its workstation: a smith tools, weapons and armour, a librarian books, a cleric potions, a
 * butcher cooked meat, a mason cut stone, a baker bread and cakes, a carpenter chests and ladders, a beekeeper honey and
 * candles, a miner what washes out of gravel. Each thing: how much one making gives, the level a villager must be to
 * make it, how long it takes, its price in emeralds (for orders and what they keep ready to sell), and what it is made of
 * (taken from a chest by the workstation, when there is one; else they use their own supplies).
 */
public final class Products {
   /** What one thing is made of: so many of an item, or of any item of a kind (planks, wool...). */
   public record Need(@Nullable Item item, @Nullable TagKey<Item> tag, int count) {
      public boolean test(ItemStack s) {
         return this.item != null ? s.is(this.item) : this.tag != null && s.is(this.tag);
      }
   }

   /**
    * One thing a trade makes. {@code key} names it within the trade; {@code name} as people say it ("iron sword"),
    * {@code plural} for more than one; {@code words} other ways of asking for it.
    */
   public record Product(String key, String name, String plural, Supplier<ItemStack> make, int level, int ticks, int price,
      List<Need> needs, List<String> words, String kind, String material, @Nullable Item brought) {
      /** How many one making gives. */
      public int each() {
         return this.make.get().getCount();
      }

      /** "an iron sword", "8 arrows". */
      public String some() {
         return some(1);
      }

      /** What {@code times} makings give, said ("an iron sword", "two iron swords", "16 arrows"). */
      public String some(int times) {
         int n = this.each() * times;
         return n == 1 ? article(this.name) + " " + this.name : count(n) + " " + this.plural;
      }
   }

   /** How a trade's work looks and sounds, and what it is called while it works ("Forging"). */
   public record Trade(String job, String verb, SoundEvent sound, ParticleOptions particle, List<Product> products) {
   }

   // ---- the smiths' materials (before the trades, which are made of them)

   /** A material a smith works: how it is said, the start of its things' names, what it is, its level, price and time. */
   public record Metal(String key, String said, String prefix, Item unit, int level, double price, double time) {
   }

   public static final Map<String, Metal> METALS = new LinkedHashMap<>();
   static final Map<String, Integer> UNITS = Map.of("pickaxe", 3, "axe", 3, "shovel", 1, "hoe", 2, "sword", 2, "spear", 1, "helmet", 5,
      "chestplate", 8, "leggings", 7, "boots", 4);
   static final Map<String, Integer> HANDLES = Map.of("pickaxe", 2, "axe", 2, "shovel", 2, "hoe", 2, "sword", 1, "spear", 2);

   static {
      for (Metal m : List.of(
         new Metal("stone", "stone", "stone", Items.COBBLESTONE, 1, 0.4, 0.6),
         new Metal("chainmail", "chainmail", "chainmail", Items.IRON_NUGGET, 1, 0.8, 1.2),
         new Metal("copper", "copper", "copper", Items.COPPER_INGOT, 1, 0.7, 0.85),
         new Metal("iron", "iron", "iron", Items.IRON_INGOT, 1, 1.0, 1.0),
         new Metal("gold", "golden", "golden", Items.GOLD_INGOT, 2, 1.1, 0.9),
         new Metal("diamond", "diamond", "diamond", Items.DIAMOND, 4, 2.5, 1.5),
         new Metal("netherite", "netherite", "netherite", Items.DIAMOND, 5, 2.5, 1.9))) {
         METALS.put(m.key(), m);
      }
   }

   private static final Map<String, Trade> TRADES = new LinkedHashMap<>();

   static {
      String smith = "Forging";
      List<String> metals = List.of("stone", "copper", "iron", "gold", "diamond", "netherite");
      trade("minecraft:armorer", "armourer", "Hammering", SoundEvents.VILLAGER_WORK_ARMORER, ParticleTypes.SMALL_FLAME,
         with(grid(List.of("helmet", "chestplate", "leggings", "boots"), List.of("chainmail", "copper", "iron", "gold", "diamond", "netherite")),
            p("shield", "shield", Items.SHIELD, 1, 2, 400, 4, n(ItemTags.PLANKS, 6), n(Items.IRON_INGOT, 1))));
      trade("minecraft:weaponsmith", "weaponsmith", smith, SoundEvents.VILLAGER_WORK_WEAPONSMITH, ParticleTypes.SMALL_FLAME,
         grid(List.of("sword", "axe", "spear"), metals));
      trade("minecraft:toolsmith", "toolsmith", smith, SoundEvents.VILLAGER_WORK_TOOLSMITH, ParticleTypes.SMALL_FLAME,
         with(grid(List.of("pickaxe", "axe", "shovel", "hoe"), metals),
            p("shears", "pair of shears", "pairs of shears", Items.SHEARS, 1, 1, 240, 2, n(Items.IRON_INGOT, 2)).also("shears"),
            p("ingot_cast", "ingot cast", SmithingBlocks.item("tconstruct:ingot_cast"), 1, 3, 500, 5, n(Items.GOLD_INGOT, 2)).also("cast", "gold cast")));
      trade("minecraft:librarian", "librarian", "Binding books", SoundEvents.VILLAGER_WORK_LIBRARIAN, ParticleTypes.ENCHANT,
         p("book", "book", Items.BOOK, 1, 1, 300, 1, n(Items.PAPER, 3), n(Items.LEATHER, 1)),
         p("bookshelf", "bookshelf", "bookshelves", Items.BOOKSHELF, 1, 2, 500, 3, n(ItemTags.PLANKS, 6), n(Items.BOOK, 3)).also("shelf"),
         p("writable_book", "book and quill", "books and quills", Items.WRITABLE_BOOK, 1, 2, 300, 2, n(Items.BOOK, 1), n(Items.INK_SAC, 1), n(Items.FEATHER, 1))
            .also("quill", "journal", "diary", "notebook"),
         p("lantern", "lantern", Items.LANTERN, 1, 3, 300, 1, n(Items.IRON_NUGGET, 8), n(Items.TORCH, 1)).also("lamp"),
         p("clock", "clock", Items.CLOCK, 1, 4, 500, 5, n(Items.GOLD_INGOT, 4), n(Items.REDSTONE, 1)).also("watch"));
      trade("minecraft:cleric", "cleric", "Brewing", SoundEvents.VILLAGER_WORK_CLERIC, ParticleTypes.WITCH,
         potion("healing_potion", "potion of healing", "potions of healing", Potions.HEALING, 1, 500, 3, n(Items.GLASS_BOTTLE, 1),
            n(Items.GLISTERING_MELON_SLICE, 1), n(Items.NETHER_WART, 1)).also("healing potion", "health potion", "potion", "healing"),
         potion("swiftness_potion", "potion of swiftness", "potions of swiftness", Potions.SWIFTNESS, 2, 500, 4, n(Items.GLASS_BOTTLE, 1),
            n(Items.SUGAR, 1), n(Items.NETHER_WART, 1)).also("swiftness potion", "speed potion"),
         potion("fire_resistance_potion", "potion of fire resistance", "potions of fire resistance", Potions.FIRE_RESISTANCE, 3, 600, 5,
            n(Items.GLASS_BOTTLE, 1), n(Items.MAGMA_CREAM, 1), n(Items.NETHER_WART, 1)).also("fire resistance potion", "fire resistance"),
         potion("regeneration_potion", "potion of regeneration", "potions of regeneration", Potions.REGENERATION, 3, 600, 5,
            n(Items.GLASS_BOTTLE, 1), n(Items.GHAST_TEAR, 1), n(Items.NETHER_WART, 1)).also("regeneration potion", "regen potion"),
         p("experience_bottle", "bottle o' enchanting", "bottles o' enchanting", Items.EXPERIENCE_BOTTLE, 1, 5, 600, 3, n(Items.GLASS_BOTTLE, 1),
            n(Items.LAPIS_LAZULI, 2)).also("experience bottle", "xp bottle", "bottle of enchanting"));
      trade("minecraft:butcher", "butcher", "Cooking", SoundEvents.VILLAGER_WORK_BUTCHER, ParticleTypes.SMOKE,
         p("cooked_beef", "steak", "steaks", Items.COOKED_BEEF, 3, 1, 240, 1, n(Items.BEEF, 3)).also("cooked beef", "beef"),
         p("cooked_porkchop", "cooked porkchop", Items.COOKED_PORKCHOP, 3, 1, 240, 1, n(Items.PORKCHOP, 3)).also("porkchop", "pork chop", "pork"),
         p("cooked_chicken", "cooked chicken", "cooked chickens", Items.COOKED_CHICKEN, 3, 1, 240, 1, n(Items.CHICKEN, 3)).also("chicken"),
         p("cooked_mutton", "cooked mutton", "cooked mutton", Items.COOKED_MUTTON, 3, 2, 240, 1, n(Items.MUTTON, 3)).also("mutton"),
         p("mushroom_stew", "bowl of mushroom stew", "bowls of mushroom stew", Items.MUSHROOM_STEW, 1, 2, 240, 1, n(Items.BROWN_MUSHROOM, 1),
            n(Items.RED_MUSHROOM, 1), n(Items.BOWL, 1)).also("mushroom stew", "stew"),
         p("rabbit_stew", "bowl of rabbit stew", "bowls of rabbit stew", Items.RABBIT_STEW, 1, 3, 400, 2, n(Items.RABBIT, 1), n(Items.CARROT, 1),
            n(Items.POTATO, 1), n(Items.BOWL, 1)).also("rabbit stew"));
      trade("minecraft:fisherman", "fisherman", "Cooking fish", SoundEvents.VILLAGER_WORK_FISHERMAN, ParticleTypes.SMOKE,
         p("cooked_cod", "cooked cod", "cooked cod", Items.COOKED_COD, 3, 1, 240, 1, n(Items.COD, 3)).also("cod", "fish"),
         p("fishing_rod", "fishing rod", Items.FISHING_ROD, 1, 1, 300, 2, n(Items.STICK, 3), n(Items.STRING, 2)).also("rod"),
         p("cooked_salmon", "cooked salmon", "cooked salmon", Items.COOKED_SALMON, 3, 2, 240, 1, n(Items.SALMON, 3)).also("salmon"),
         p("campfire", "campfire", Items.CAMPFIRE, 1, 3, 300, 2, n(Items.STICK, 3), n(ItemTags.COALS, 1), n(ItemTags.LOGS, 3)).also("camp fire"));
      trade("minecraft:fletcher", "fletcher", "Fletching", SoundEvents.VILLAGER_WORK_FLETCHER, ParticleTypes.CRIT,
         p("arrow", "arrow", Items.ARROW, 8, 1, 300, 1, n(Items.FLINT, 2), n(Items.STICK, 2), n(Items.FEATHER, 2)),
         p("bow", "bow", Items.BOW, 1, 1, 400, 2, n(Items.STICK, 3), n(Items.STRING, 3)),
         p("crossbow", "crossbow", Items.CROSSBOW, 1, 3, 600, 4, n(Items.STICK, 3), n(Items.STRING, 2), n(Items.IRON_INGOT, 1),
            n(Items.TRIPWIRE_HOOK, 1)));
      trade("minecraft:leatherworker", "leatherworker", "Stitching", SoundEvents.VILLAGER_WORK_LEATHERWORKER, ParticleTypes.CRIT,
         p("leather_helmet", "leather cap", Items.LEATHER_HELMET, 1, 1, 300, 2, n(Items.LEATHER, 5)).also("leather helmet", "cap"),
         p("leather_boots", "pair of leather boots", "pairs of leather boots", Items.LEATHER_BOOTS, 1, 1, 300, 2, n(Items.LEATHER, 4)).also("leather boots"),
         p("leather_chestplate", "leather tunic", Items.LEATHER_CHESTPLATE, 1, 1, 400, 3, n(Items.LEATHER, 8)).also("tunic", "leather chestplate"),
         p("leather_leggings", "pair of leather pants", "pairs of leather pants", Items.LEATHER_LEGGINGS, 1, 2, 400, 3, n(Items.LEATHER, 7))
            .also("leather pants", "leather leggings", "pants"),
         p("bundle", "bundle", Items.BUNDLE, 1, 2, 300, 2, n(Items.STRING, 1), n(Items.LEATHER, 1)).also("pouch", "bag"),
         p("saddle", "saddle", Items.SADDLE, 1, 4, 600, 6, n(Items.LEATHER, 3), n(Items.IRON_INGOT, 1)));
      trade("minecraft:mason", "mason", "Cutting stone", SoundEvents.VILLAGER_WORK_MASON, ParticleTypes.POOF,
         p("stone_bricks", "stone brick", Items.STONE_BRICKS, 4, 1, 300, 1, n(Items.STONE, 4)).also("stone bricks"),
         p("bricks", "brick block", Items.BRICKS, 1, 1, 300, 1, n(Items.BRICK, 4)).also("bricks"),
         p("polished_andesite", "polished andesite", "polished andesite", Items.POLISHED_ANDESITE, 4, 2, 300, 1, n(Items.ANDESITE, 4)).also("andesite"),
         p("chiseled_stone_bricks", "chiseled stone brick", Items.CHISELED_STONE_BRICKS, 2, 2, 300, 1, n(Items.STONE_BRICKS, 2)).also("chiseled bricks"),
         p("quartz_block", "quartz block", Items.QUARTZ_BLOCK, 1, 5, 400, 2, n(Items.QUARTZ, 4)).also("quartz"),
         // (for a smeltery)
         p("seared_bricks", "seared brick block", SmithingBlocks.item("tconstruct:seared_bricks"), 1, 2, 400, 2, n(Items.CLAY_BALL, 2),
            n(Items.GRAVEL, 2)).also("seared bricks", "seared brick", "smeltery bricks"));
      trade("minecraft:cartographer", "cartographer", "Drawing maps", SoundEvents.VILLAGER_WORK_CARTOGRAPHER, ParticleTypes.ENCHANT,
         p("map", "map", Items.MAP, 1, 1, 400, 2, n(Items.PAPER, 9)).also("empty map", "blank map"),
         p("compass", "compass", "compasses", Items.COMPASS, 1, 2, 400, 3, n(Items.IRON_INGOT, 4), n(Items.REDSTONE, 1)),
         p("item_frame", "item frame", Items.ITEM_FRAME, 1, 2, 300, 2, n(Items.STICK, 8), n(Items.LEATHER, 1)).also("frame"),
         p("glass_pane", "glass pane", Items.GLASS_PANE, 8, 3, 300, 1, n(Items.GLASS, 3)).also("window"));
      trade("minecraft:shepherd", "shepherd", "Weaving", SoundEvents.VILLAGER_WORK_SHEPHERD, ParticleTypes.CLOUD,
         p("white_wool", "block of wool", "blocks of wool", Items.WOOL.white(), 2, 1, 300, 1).also("wool", "white wool"),
         p("white_carpet", "carpet", Items.CARPET.white(), 3, 1, 240, 1, n(ItemTags.WOOL, 2)).also("rug"),
         p("shepherd_shears", "pair of shears", "pairs of shears", Items.SHEARS, 1, 1, 240, 2, n(Items.IRON_INGOT, 2)).also("shears"),
         p("white_bed", "bed", Items.BED.white(), 1, 2, 400, 3, n(ItemTags.WOOL, 3), n(ItemTags.PLANKS, 3)),
         p("painting", "painting", Items.PAINTING, 1, 3, 300, 2, n(Items.STICK, 8), n(ItemTags.WOOL, 1)).also("picture"));
      trade("minecraft:farmer", "farmer", "Preparing food", SoundEvents.VILLAGER_WORK_FARMER, ParticleTypes.HAPPY_VILLAGER,
         p("bread", "loaf of bread", "loaves of bread", Items.BREAD, 3, 1, 240, 1, n(Items.WHEAT, 9)).also("bread", "loaf", "loaves"),
         p("hay_block", "hay bale", Items.HAY_BLOCK, 1, 1, 240, 1, n(Items.WHEAT, 9)).also("hay", "bale of hay"),
         p("beetroot_soup", "bowl of beetroot soup", "bowls of beetroot soup", Items.BEETROOT_SOUP, 1, 2, 240, 1, n(Items.BEETROOT, 6),
            n(Items.BOWL, 1)).also("beetroot soup", "soup"),
         p("farmer_pumpkin_pie", "pumpkin pie", Items.PUMPKIN_PIE, 1, 2, 300, 1, n(Items.PUMPKIN, 1), n(Items.SUGAR, 1), n(Items.EGG, 1))
            .also("pie"),
         p("golden_carrot", "golden carrot", Items.GOLDEN_CARROT, 3, 4, 400, 2, n(Items.CARROT, 3), n(Items.GOLD_NUGGET, 24)));
      trade("wildminds:baker", "baker", "Baking", SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.SMOKE,
         p("bread", "loaf of bread", "loaves of bread", Items.BREAD, 3, 1, 200, 1, n(Items.WHEAT, 9)).also("bread", "loaf", "loaves"),
         p("cookie", "cookie", Items.COOKIE, 8, 1, 240, 1, n(Items.WHEAT, 2), n(Items.COCOA_BEANS, 1)).also("biscuit", "biscuits"),
         p("baked_potato", "baked potato", "baked potatoes", Items.BAKED_POTATO, 4, 1, 200, 1, n(Items.POTATO, 4)).also("potato", "potatoes"),
         p("pumpkin_pie", "pumpkin pie", Items.PUMPKIN_PIE, 2, 2, 300, 2, n(Items.PUMPKIN, 2), n(Items.SUGAR, 2), n(Items.EGG, 2)).also("pie"),
         p("cake", "cake", Items.CAKE, 1, 3, 600, 3, n(Items.WHEAT, 3), n(Items.SUGAR, 2), n(Items.EGG, 1)).also("birthday cake"));
      trade("wildminds:carpenter", "carpenter", "Sawing", SoundEvents.AXE_STRIP, ParticleTypes.POOF,
         p("crafting_table", "crafting table", Items.CRAFTING_TABLE, 1, 1, 200, 1, n(ItemTags.PLANKS, 4)).also("workbench", "work bench"),
         p("chest", "chest", "chests", Items.CHEST, 1, 1, 300, 1, n(ItemTags.PLANKS, 8)),
         p("ladder", "ladder", Items.LADDER, 3, 1, 240, 1, n(Items.STICK, 7)),
         p("bowl", "bowl", Items.BOWL, 4, 1, 200, 1, n(ItemTags.PLANKS, 3)),
         p("oak_fence", "fence", "fences", Items.OAK_FENCE, 3, 1, 240, 1, n(ItemTags.PLANKS, 4), n(Items.STICK, 2)).also("oak fence"),
         p("barrel", "barrel", Items.BARREL, 1, 2, 300, 2, n(ItemTags.PLANKS, 7)),
         p("oak_door", "door", Items.OAK_DOOR, 3, 2, 300, 1, n(ItemTags.PLANKS, 6)).also("oak door"),
         p("oak_boat", "boat", Items.OAK_BOAT, 1, 2, 300, 1, n(ItemTags.PLANKS, 5)).also("oak boat", "canoe"),
         p("white_bed", "bed", Items.BED.white(), 1, 2, 400, 3, n(ItemTags.WOOL, 3), n(ItemTags.PLANKS, 3)),
         p("armor_stand", "armour stand", Items.ARMOR_STAND, 1, 3, 400, 2, n(Items.STICK, 6), n(Items.SMOOTH_STONE_SLAB, 1)).also("armor stand", "stand"),
         p("jukebox", "jukebox", "jukeboxes", Items.JUKEBOX, 1, 5, 600, 8, n(ItemTags.PLANKS, 8), n(Items.DIAMOND, 1)).also("music box"));
      trade("wildminds:beekeeper", "beekeeper", "Pressing honey", SoundEvents.BEEHIVE_WORK, ParticleTypes.FALLING_HONEY,
         p("honey_bottle", "bottle of honey", "bottles of honey", Items.HONEY_BOTTLE, 2, 1, 300, 1, n(Items.GLASS_BOTTLE, 2)).also("honey bottle", "honey"),
         p("honeycomb", "honeycomb", Items.HONEYCOMB, 3, 1, 300, 1).also("comb", "wax", "beeswax"),
         p("candle", "candle", Items.CANDLE, 2, 2, 240, 1, n(Items.STRING, 2), n(Items.HONEYCOMB, 2)),
         p("honeycomb_block", "honeycomb block", Items.HONEYCOMB_BLOCK, 1, 3, 300, 2, n(Items.HONEYCOMB, 4)),
         p("honey_block", "honey block", Items.HONEY_BLOCK, 1, 3, 400, 3, n(Items.HONEY_BOTTLE, 4)),
         p("beehive", "beehive", Items.BEEHIVE, 1, 4, 500, 4, n(ItemTags.PLANKS, 6), n(Items.HONEYCOMB, 3)).also("hive", "bee hive"));
      trade("wildminds:miner", "miner", "Washing gravel", SoundEvents.GRAVEL_HIT, ParticleTypes.SPLASH,
         p("flint", "piece of flint", "pieces of flint", Items.FLINT, 3, 1, 200, 1, n(Items.GRAVEL, 3)).also("flint"),
         p("coal", "lump of coal", "lumps of coal", Items.COAL, 2, 1, 300, 1, n(Items.GRAVEL, 4)).also("coal"),
         p("torch", "torch", "torches", Items.TORCH, 8, 1, 240, 1, n(ItemTags.COALS, 2), n(Items.STICK, 2)),
         p("raw_copper", "piece of raw copper", "pieces of raw copper", Items.RAW_COPPER, 3, 2, 400, 2, n(Items.GRAVEL, 8)).also("raw copper", "copper"),
         p("raw_iron", "piece of raw iron", "pieces of raw iron", Items.RAW_IRON, 2, 2, 500, 3, n(Items.GRAVEL, 8)).also("raw iron", "iron ore", "iron"),
         p("raw_gold", "piece of raw gold", "pieces of raw gold", Items.RAW_GOLD, 2, 3, 600, 5, n(Items.GRAVEL, 12)).also("raw gold", "gold"),
         p("redstone", "pile of redstone", "piles of redstone", Items.REDSTONE, 6, 4, 600, 4, n(Items.GRAVEL, 12)).also("redstone", "redstone dust"),
         p("lapis_lazuli", "lapis lazuli", "lapis lazuli", Items.LAPIS_LAZULI, 4, 4, 600, 5, n(Items.GRAVEL, 12)).also("lapis"),
         p("diamond", "diamond", Items.DIAMOND, 1, 5, 2400, 20, n(Items.GRAVEL, 64)).also("diamonds"));
      trade("wildminds:lumberjack", "lumberjack", "Splitting logs", SoundEvents.WOOD_HIT, ParticleTypes.POOF,
         p("oak_log", "oak log", Items.OAK_LOG, 4, 1, 300, 1).also("log", "logs", "wood", "timber", "oak"),
         p("oak_planks", "oak plank", Items.OAK_PLANKS, 16, 1, 240, 1, n(ItemTags.LOGS, 4)).also("planks", "plank", "boards", "oak planks"),
         p("stick", "stick", Items.STICK, 16, 1, 200, 1, n(ItemTags.PLANKS, 8)),
         p("oak_sapling", "oak sapling", Items.OAK_SAPLING, 2, 1, 200, 1).also("sapling", "saplings"),
         p("charcoal", "lump of charcoal", "lumps of charcoal", Items.CHARCOAL, 4, 2, 400, 1, n(ItemTags.LOGS, 4)).also("charcoal"),
         p("apple", "apple", Items.APPLE, 3, 2, 300, 1),
         p("spruce_log", "spruce log", Items.SPRUCE_LOG, 4, 2, 300, 1).also("spruce"),
         p("birch_log", "birch log", Items.BIRCH_LOG, 4, 3, 300, 1).also("birch"),
         p("dark_oak_log", "dark oak log", Items.DARK_OAK_LOG, 4, 4, 300, 2).also("dark oak"),
         p("cherry_log", "cherry log", Items.CHERRY_LOG, 4, 5, 300, 2).also("cherry", "cherry wood"));
   }

   private Products() {
   }

   // ---- the smiths' grids: every kind of thing, in every material

   /** Each of {@code kinds} in each of {@code metals} the game has (no stone helmets), with its price, time, materials and steps. */
   private static P[] grid(List<String> kinds, List<String> metals) {
      List<P> out = new ArrayList<>();
      for (String kind : kinds) {
         for (String mk : metals) {
            Metal m = METALS.get(mk);
            Identifier id = Identifier.withDefaultNamespace(m.prefix() + "_" + kind);
            Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null) {
               continue;
            }

            int units = UNITS.get(kind);
            int handles = HANDLES.getOrDefault(kind, 0);
            boolean pair = kind.equals("boots") || kind.equals("leggings");
            String thing = m.said() + " " + kind;
            String name = pair ? "pair of " + thing : thing;
            String plural = pair ? "pairs of " + thing : plural(thing);
            List<Need> needs = new ArrayList<>();
            needs.add(new Need(m.unit(), null, m.key().equals("chainmail") ? units * 4 : units));
            if (handles > 0) {
               needs.add(new Need(Items.STICK, null, handles));
            }

            int price = (int)Math.max(1, Math.round(units * m.price() + (handles > 0 ? 1 : 0) + (m.key().equals("netherite") ? 6 : 0)));
            int ticks = (int)Math.round((300 + units * 120) * m.time());
            P made = new P(id.getPath(), name, plural, () -> new ItemStack(item), m.level(), ticks, price, needs.toArray(new Need[0]));
            made.kind = kind;
            made.material = m.key();
            made.brought = m.key().equals("netherite") ? Items.NETHERITE_INGOT : null;
            made.also(thing);
            if (m.key().equals("gold")) {
               made.also("gold " + kind);
            }

            if (m.key().equals("iron")) {
               made.also(kind);
               if (kind.equals("pickaxe")) {
                  made.also("pick");
               } else if (kind.equals("chestplate")) {
                  made.also("armor", "armour", "breastplate");
               } else if (kind.equals("leggings")) {
                  made.also("pants", "iron pants");
               } else if (kind.equals("sword")) {
                  made.also("blade");
               } else if (kind.equals("helmet")) {
                  made.also("helm");
               }
            }

            out.add(made);
         }
      }

      return out.toArray(new P[0]);
   }

   private static P[] with(P[] grid, P... more) {
      P[] out = java.util.Arrays.copyOf(grid, grid.length + more.length);
      System.arraycopy(more, 0, out, grid.length, more.length);
      return out;
   }

   /** The icon of a smith's material (its ingot, gem or stone). */
   public static ItemStack materialIcon(String material) {
      Metal m = METALS.get(material);
      return m == null ? ItemStack.EMPTY : new ItemStack(material.equals("netherite") ? Items.NETHERITE_INGOT : material.equals("chainmail") ? Items.IRON_CHAIN : m.unit());
   }

   /** A smith's material, as people name it ("Gold"), or "". */
   public static String materialName(String material) {
      return material.isEmpty() ? "" : Character.toUpperCase(material.charAt(0)) + material.substring(1);
   }

   /** What {@code p} is made from, said ("2 iron ingots, 1 stick"). */
   public static String madeFrom(Product p) {
      List<String> out = new ArrayList<>();
      for (Need n : p.needs()) {
         String what = n.item() != null ? new ItemStack(n.item()).getHoverName().getString()
            : n.tag() != null ? n.tag().location().getPath().replace('_', ' ') : "?";
         what = what.toLowerCase(Locale.ROOT);
         // ("3 iron ingots", "2 sticks"; a kind already plural, as "planks", "logs", kept)
         out.add(n.count() + " " + (n.count() > 1 && n.item() != null && !what.endsWith("s") ? plural(what) : what));
      }

      return String.join(", ", out);
   }

   // ---- the catalogue, built

   /** One thing being written into the catalogue (with {@link #also} for other ways of asking for it). */
   private static final class P {
      final String key;
      final String name;
      final String plural;
      final Supplier<ItemStack> make;
      final int level;
      final int ticks;
      final int price;
      final List<Need> needs;
      final List<String> words = new ArrayList<>();
      String kind = "";
      String material = "";
      @Nullable Item brought;

      P(String key, String name, String plural, Supplier<ItemStack> make, int level, int ticks, int price, Need... needs) {
         this.key = key;
         this.name = name;
         this.plural = plural;
         this.make = make;
         this.level = level;
         this.ticks = ticks;
         this.price = price;
         this.needs = List.of(needs);
      }

      P also(String... more) {
         this.words.addAll(List.of(more));
         return this;
      }

      Product build() {
         List<String> all = new ArrayList<>();
         all.add(this.name);
         all.add(this.plural);
         for (String w : this.words) {
            all.add(w);
            all.add(plural(w));
         }

         return new Product(this.key, this.name, this.plural, this.make, this.level, this.ticks, this.price, this.needs, List.copyOf(all),
            this.kind.isEmpty() ? this.key : this.kind, this.material, this.brought);
      }
   }

   private static P p(String key, String name, Item item, int count, int level, int ticks, int price, Need... needs) {
      return p(key, name, plural(name), item, count, level, ticks, price, needs);
   }

   private static P p(String key, String name, String plural, Item item, int count, int level, int ticks, int price, Need... needs) {
      return new P(key, name, plural, () -> new ItemStack(item, count), level, ticks, price, needs);
   }

   private static P potion(String key, String name, String plural, Holder<net.minecraft.world.item.alchemy.Potion> potion, int level, int ticks,
      int price, Need... needs) {
      return new P(key, name, plural, () -> PotionContents.createItemStack(Items.POTION, potion), level, ticks, price, needs);
   }

   private static Need n(Item item, int count) {
      return new Need(item, null, count);
   }

   private static Need n(TagKey<Item> tag, int count) {
      return new Need(null, tag, count);
   }

   private static void trade(String profession, String job, String verb, SoundEvent sound, ParticleOptions particle, P... products) {
      List<Product> list = new ArrayList<>();
      for (P p : products) {
         list.add(p.build());
      }

      TRADES.put(profession, new Trade(job, verb, sound, particle, List.copyOf(list)));
   }

   // ---- looking things up

   /** The trade of profession {@code id} ("minecraft:weaponsmith"); null for those who make nothing. */
   public static @Nullable Trade trade(String id) {
      return TRADES.get(id);
   }

   /** {@code v}'s trade, if it makes anything. */
   public static @Nullable Trade of(Villager v) {
      return of(v.getVillagerData().profession());
   }

   public static @Nullable Trade of(Holder<VillagerProfession> profession) {
      return profession.unwrapKey().map(k -> TRADES.get(k.identifier().toString())).orElse(null);
   }

   /** The profession id of {@code trade}. */
   public static @Nullable String professionOf(Trade trade) {
      for (Map.Entry<String, Trade> e : TRADES.entrySet()) {
         if (e.getValue() == trade) {
            return e.getKey();
         }
      }

      return null;
   }

   public static Map<String, Trade> all() {
      return TRADES;
   }

   /** {@code trade}'s thing {@code key}; null if there is none. */
   public static @Nullable Product product(@Nullable Trade trade, String key) {
      if (trade != null) {
         for (Product p : trade.products) {
            if (p.key.equals(key)) {
               return p;
            }
         }
      }

      return null;
   }

   /** A thing named in {@code norm} (lower case, spaced words), with how sure: 3 its name, 2 its plural or another name. */
   public record Match(Trade trade, Product product, int score, int at) {
   }

   /**
    * The things {@code norm} names, best first: whole names before other ways of asking, longer names before shorter
    * ("iron pickaxe" before "pickaxe"), {@code prefer}'s trade first among equals.
    */
   public static List<Match> named(String norm, @Nullable Trade prefer) {
      String text = " " + norm + " ";
      List<Match> found = new ArrayList<>();
      for (Trade t : TRADES.values()) {
         for (Product p : t.products) {
            int best = 0;
            int at = -1;
            int length = 0;
            for (int i = 0; i < p.words.size(); i++) {
               String w = p.words.get(i);
               int pos = text.indexOf(" " + w + " ");
               if (pos >= 0 && w.length() >= length) {
                  int score = i < 2 ? 3 : 2;
                  if (w.length() > length || score > best) {
                     best = score;
                     at = pos;
                     length = w.length();
                  }
               }
            }

            if (best > 0) {
               found.add(new Match(t, p, best * 100 + length, at));
            }
         }
      }

      found.sort((a, b) -> {
         if (a.score != b.score) {
            return Integer.compare(b.score, a.score);
         }

         boolean ap = a.trade == prefer;
         boolean bp = b.trade == prefer;
         if (ap != bp) {
            return ap ? -1 : 1;
         }

         return Integer.compare(a.product.level, b.product.level);
      });
      return found;
   }

   // ---- words

   static String plural(String name) {
      String n = name.toLowerCase(Locale.ROOT);
      if (n.endsWith("s") || n.endsWith("sh") || n.endsWith("ch") || n.endsWith("x")) {
         return name + "es";
      }

      if (n.endsWith("y") && n.length() > 1 && "aeiou".indexOf(n.charAt(n.length() - 2)) < 0) {
         return name.substring(0, name.length() - 1) + "ies";
      }

      if (n.endsWith("f")) {
         return name.substring(0, name.length() - 1) + "ves";
      }

      return name + "s";
   }

   public static String article(String name) {
      return "aeiou".indexOf(Character.toLowerCase(name.charAt(0))) >= 0 ? "an" : "a";
   }

   private static final String[] NUMBERS = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve"};

   static String count(int n) {
      return n >= 0 && n < NUMBERS.length ? NUMBERS[n] : Integer.toString(n);
   }
}
