package com.wildminds.job;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * How each trade's work goes, step by step: a smith heats the iron, hammers it on an anvil, quenches it in water, grinds
 * its edge; a baker kneads the dough, lets it prove, bakes it in the oven and lets it cool. Each step is done at a
 * station: the workstation itself, or a block near it (within a few blocks: a furnace or campfire for heat, an anvil,
 * water or a cauldron, a crafting table, a lectern...). A villager walks to each in turn. With no such block near, it
 * makes do at its workstation, which is slower and makes for rougher work; a well-kept workshop makes for fine work.
 */
public final class Steps {
   /** What a step is done at. */
   public enum Station {
      /** The workstation itself. */
      BENCH("its workstation", s -> false),
      HEAT("a furnace, forge or fire", s -> s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER) || s.is(Blocks.LAVA_CAULDRON)
         || s.getFluidState().is(FluidTags.LAVA) || (s.is(BlockTags.CAMPFIRES) && s.getValue(CampfireBlock.LIT))
         || s.is(Workstations.BREAD_OVEN) || SmithingBlocks.heat(s)),
      ANVIL("an anvil", s -> s.is(BlockTags.ANVIL) || SmithingBlocks.anvil(s)),
      WATER("water", s -> s.is(Blocks.WATER_CAULDRON) || (s.getFluidState().is(FluidTags.WATER) && s.getFluidState().isSource())),
      CAULDRON("a cauldron", s -> s.is(BlockTags.CAULDRONS)),
      TABLE("a crafting table", s -> s.is(Blocks.CRAFTING_TABLE) || s.is(Workstations.JOINERY_BENCH)),
      LECTERN("a lectern", s -> s.is(Blocks.LECTERN)),
      GRINDSTONE("a grindstone", s -> s.is(Blocks.GRINDSTONE)),
      LOOM("a loom", s -> s.is(Blocks.LOOM)),
      BARREL("a barrel", s -> s.is(Blocks.BARREL)),
      STONECUTTER("a stonecutter", s -> s.is(Blocks.STONECUTTER));

      /** As said ("an anvil"). */
      public final String said;
      final Predicate<BlockState> is;

      Station(String said, Predicate<BlockState> is) {
         this.said = said;
         this.is = is;
      }
   }

   /**
    * One step: what it is called ("quenching the blade"), where it is done, what is held while doing it, its sound and
    * sparks, its share of the work, what a player who lends a hand does, and what can go wrong.
    */
   public record Step(String doing, Station at, Function<Products.Product, ItemStack> held, SoundEvent sound, ParticleOptions particle, int weight,
      String help, String oops) {
   }

   private static final Map<String, List<Step>> STEPS = new HashMap<>();
   /** Where each villager found each station last (and when it looked). */
   private static final Map<Villager, Map<Station, Found>> FOUND = new WeakHashMap<>();
   /** How near the workstation a station must be. */
   static final int REACH = 6;

   private record Found(@Nullable BlockPos at, long when) {
   }

   private Steps() {
   }

   // what is held: the first or second thing it is made of, or the thing itself, or a tool
   private static Function<Products.Product, ItemStack> need(int i) {
      return p -> {
         if (p.needs().size() <= i) {
            return p.make().get();
         }

         Products.Need n = p.needs().get(i);
         if (n.item() != null) {
            return new ItemStack(n.item());
         }

         var tagged = net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(n.tag()).iterator();
         return tagged.hasNext() ? new ItemStack(tagged.next()) : p.make().get();
      };
   }

   private static final Function<Products.Product, ItemStack> MADE = p -> p.make().get();

   private static Function<Products.Product, ItemStack> tool(Item item) {
      return p -> new ItemStack(item);
   }

   private static Step s(String doing, Station at, Function<Products.Product, ItemStack> held, SoundEvent sound, ParticleOptions particle, int weight,
      String help, String oops) {
      return new Step(doing, at, held, sound, particle, weight, help, oops);
   }

   private static void trade(String job, Step... steps) {
      STEPS.put(job, List.of(steps));
   }

   static {
      String hot = "Too cold! Back in the fire with it.";
      trade("minecraft:armorer",
         s("heating the iron", Station.HEAT, need(0), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, ParticleTypes.FLAME, 3, "You work the bellows.", hot),
         s("hammering the plates", Station.ANVIL, MADE, SoundEvents.ANVIL_USE, ParticleTypes.CRIT, 4, "You hold the plate steady with the tongs.",
            "Bent it out of true. I'll have to beat it flat again."),
         s("quenching", Station.WATER, MADE, SoundEvents.FIRE_EXTINGUISH, ParticleTypes.CLOUD, 1, "You pour fresh water in.",
            "It cracked in the water! Back to the fire."),
         s("riveting the straps", Station.BENCH, MADE, SoundEvents.CHAIN_PLACE, ParticleTypes.CRIT, 2, "You hold the straps in place.",
            "A rivet split. Again..."));
      trade("minecraft:weaponsmith",
         s("heating the steel", Station.HEAT, need(0), SoundEvents.BLASTFURNACE_FIRE_CRACKLE, ParticleTypes.FLAME, 3, "You work the bellows.", hot),
         s("hammering the blade", Station.ANVIL, MADE, SoundEvents.ANVIL_USE, ParticleTypes.CRIT, 4, "You turn the blade on the anvil.",
            "A flaw in the steel. I'll have to fold it again."),
         s("quenching the blade", Station.WATER, MADE, SoundEvents.FIRE_EXTINGUISH, ParticleTypes.CLOUD, 1, "You stir the quench.",
            "It warped in the water. Back to the anvil."),
         s("grinding the edge", Station.GRINDSTONE, MADE, SoundEvents.GRINDSTONE_USE, ParticleTypes.ELECTRIC_SPARK, 2, "You turn the wheel.",
            "Ground it too thin. Start the edge again."),
         s("fitting the hilt", Station.BENCH, MADE, SoundEvents.WOOD_PLACE, ParticleTypes.CRIT, 1, "You wrap the grip.", "The hilt's loose. Again."));
      trade("minecraft:toolsmith",
         s("heating the iron", Station.HEAT, need(0), SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.FLAME, 3, "You work the bellows.", hot),
         s("drawing out the head", Station.ANVIL, MADE, SoundEvents.ANVIL_USE, ParticleTypes.CRIT, 3, "You hold it with the tongs.",
            "Struck it wrong. I'll have to reshape it."),
         s("quenching", Station.WATER, MADE, SoundEvents.FIRE_EXTINGUISH, ParticleTypes.CLOUD, 1, "You pour fresh water in.",
            "Too brittle. Back to the fire."),
         s("hafting it", Station.BENCH, MADE, SoundEvents.SMITHING_TABLE_USE, ParticleTypes.CRIT, 2, "You hold the haft.",
            "The haft split. A new one, then."));
      trade("minecraft:librarian",
         s("sorting the pages", Station.BENCH, need(0), SoundEvents.BOOK_PAGE_TURN, ParticleTypes.ENCHANT, 2, "You hand over the pages in order.",
            "The pages are out of order. Start again."),
         s("cutting the boards", Station.TABLE, need(1), SoundEvents.AXE_STRIP, ParticleTypes.POOF, 1, "You hold the board.",
            "Cut it crooked. Another board."),
         s("binding", Station.BENCH, MADE, SoundEvents.BOOK_PUT, ParticleTypes.ENCHANT, 3, "You hold the spine while the glue sets.",
            "The glue's run everywhere. Again."),
         s("lettering the spine", Station.LECTERN, MADE, SoundEvents.VILLAGER_WORK_LIBRARIAN, ParticleTypes.ENCHANT, 1, "You hold the ink pot.",
            "A blot! I'll scrape it and start the lettering over."));
      trade("minecraft:cleric",
         s("grinding the reagents", Station.BENCH, need(1), SoundEvents.GRINDSTONE_USE, ParticleTypes.WITCH, 2, "You hold the mortar.",
            "Spilled the powder. Grind more."),
         s("steeping", Station.CAULDRON, need(1), SoundEvents.BREWING_STAND_BREW, ParticleTypes.SPLASH, 2, "You stir the cauldron.",
            "It's curdled. Pour it out and steep again."),
         s("simmering", Station.HEAT, MADE, SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.WITCH, 2, "You keep the fire low.",
            "Boiled over! Again, more gently."),
         s("bottling", Station.BENCH, MADE, SoundEvents.BOTTLE_FILL, ParticleTypes.WITCH, 1, "You hold the funnel.", "Cracked the bottle."));
      trade("minecraft:butcher",
         s("butchering", Station.TABLE, need(0), SoundEvents.VILLAGER_WORK_BUTCHER, ParticleTypes.CRIT, 2, "You hold the joint.",
            "Cut it badly. I'll trim it again."),
         s("salting", Station.BARREL, need(0), SoundEvents.SAND_HIT, ParticleTypes.WHITE_ASH, 1, "You pass the salt.", "Too much salt! Rinse it off."),
         s("smoking it", Station.BENCH, MADE, SoundEvents.SMOKER_SMOKE, ParticleTypes.CAMPFIRE_COSY_SMOKE, 3, "You feed the fire chips.",
            "Burnt! Another batch."));
      trade("minecraft:fisherman",
         s("rinsing the catch", Station.WATER, need(0), SoundEvents.FISHING_BOBBER_SPLASH, ParticleTypes.SPLASH, 1, "You hold the basket.",
            "One got away! Oh well."),
         s("gutting and scaling", Station.BENCH, need(0), SoundEvents.VILLAGER_WORK_FISHERMAN, ParticleTypes.CRIT, 2, "You hold the tail.",
            "Slipped right out of my hands. Again."),
         s("cooking", Station.HEAT, MADE, SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.SMOKE, 3, "You turn it over.", "Burnt. Another one."));
      trade("minecraft:fletcher",
         s("whittling the shafts", Station.BENCH, need(1), SoundEvents.AXE_STRIP, ParticleTypes.POOF, 3, "You sort out the straight ones.",
            "This one's warped. Another."),
         s("knapping the flint", Station.TABLE, need(0), SoundEvents.STONE_HIT, ParticleTypes.CRIT, 2, "You hold the stone steady.",
            "Shattered it. Another flint."),
         s("fletching", Station.BENCH, MADE, SoundEvents.VILLAGER_WORK_FLETCHER, ParticleTypes.CRIT, 2, "You hand over the feathers.",
            "The glue didn't hold. Again."));
      trade("minecraft:leatherworker",
         s("soaking the hides", Station.BENCH, need(0), SoundEvents.GENERIC_SPLASH, ParticleTypes.SPLASH, 2, "You wring out the hide.",
            "It's gone stiff. Back in the water."),
         s("cutting the pattern", Station.TABLE, need(0), SoundEvents.SHEEP_SHEAR, ParticleTypes.CRIT, 2, "You hold the pattern down.",
            "Cut it short. Another piece."),
         s("stitching", Station.BENCH, MADE, SoundEvents.VILLAGER_WORK_LEATHERWORKER, ParticleTypes.CRIT, 3, "You pull the thread tight.",
            "The seam's crooked. Unpick it, again."));
      trade("minecraft:mason",
         s("roughing out", Station.BENCH, need(0), SoundEvents.UI_STONECUTTER_TAKE_RESULT, ParticleTypes.POOF, 2, "You steady the block.",
            "Split it the wrong way. Another block."),
         s("chiselling", Station.BENCH, MADE, SoundEvents.STONE_HIT, ParticleTypes.CRIT, 3, "You hold the chisel straight.",
            "Chipped a corner. Again."),
         s("washing off the dust", Station.WATER, MADE, SoundEvents.GENERIC_SPLASH, ParticleTypes.SPLASH, 1, "You pour the water.", ""),
         s("polishing", Station.BENCH, MADE, SoundEvents.SAND_HIT, ParticleTypes.WHITE_ASH, 1, "You buff the other side.", ""));
      trade("minecraft:cartographer",
         s("going over the notes", Station.BENCH, need(0), SoundEvents.BOOK_PAGE_TURN, ParticleTypes.ENCHANT, 1, "You read out the bearings.", ""),
         s("drawing", Station.BENCH, MADE, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, ParticleTypes.ENCHANT, 3, "You hold the corners down.",
            "Smudged the coastline. Start this part again."),
         s("inking", Station.LECTERN, MADE, SoundEvents.INK_SAC_USE, ParticleTypes.SQUID_INK, 2, "You hold the ink.", "A blot! Again."));
      trade("minecraft:shepherd",
         s("carding the wool", Station.BENCH, need(0), SoundEvents.WOOL_HIT, ParticleTypes.POOF, 2, "You hold the carder.", "All tangled. Again."),
         s("spinning", Station.BENCH, need(0), SoundEvents.VILLAGER_WORK_SHEPHERD, ParticleTypes.POOF, 2, "You turn the wheel.",
            "The thread snapped. Start again."),
         s("weaving", Station.LOOM, MADE, SoundEvents.UI_LOOM_TAKE_RESULT, ParticleTypes.POOF, 3, "You pass the shuttle back.",
            "Dropped a stitch. Unpick it."));
      trade("minecraft:farmer",
         s("threshing", Station.BENCH, need(0), SoundEvents.CROP_BREAK, ParticleTypes.POOF, 2, "You gather up the grain.", ""),
         s("milling", Station.GRINDSTONE, need(0), SoundEvents.GRINDSTONE_USE, ParticleTypes.WHITE_ASH, 2, "You turn the millstone.", ""),
         s("cooking", Station.HEAT, MADE, SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.SMOKE, 2, "You keep an eye on the fire.",
            "Burnt it. Another one."));
      trade("wildminds:baker",
         s("kneading the dough", Station.TABLE, need(0), SoundEvents.MUD_STEP, ParticleTypes.WHITE_ASH, 3, "You dust the table with flour.",
            "Too wet. More flour, knead again."),
         s("letting it prove", Station.BENCH, need(0), SoundEvents.WOOL_PLACE, ParticleTypes.POOF, 1, "You cover it with a cloth.", ""),
         s("baking", Station.BENCH, MADE, SoundEvents.FURNACE_FIRE_CRACKLE, ParticleTypes.SMOKE, 3, "You stoke the oven.",
            "Burnt! That one's for the pigs."),
         s("letting it cool", Station.BENCH, MADE, SoundEvents.WOOD_PLACE, ParticleTypes.WHITE_SMOKE, 1, "You set it on the rack.", ""));
      trade("wildminds:carpenter",
         s("sawing the boards", Station.BENCH, need(0), SoundEvents.AXE_STRIP, ParticleTypes.POOF, 2, "You hold the other end.",
            "Cut it short. Measure twice..."),
         s("planing", Station.BENCH, need(0), SoundEvents.WOOD_HIT, ParticleTypes.POOF, 2, "You sweep up the shavings.", ""),
         s("joining", Station.TABLE, MADE, SoundEvents.WOOD_PLACE, ParticleTypes.CRIT, 2, "You clamp the joint.", "The joint won't close. Again."),
         s("sanding and oiling", Station.BENCH, MADE, SoundEvents.SAND_HIT, ParticleTypes.WAX_ON, 1, "You rub in the oil.", ""));
      trade("wildminds:beekeeper",
         s("uncapping the combs", Station.BENCH, need(0), SoundEvents.HONEYCOMB_WAX_ON, ParticleTypes.WAX_ON, 2, "You hold the frame.", ""),
         s("spinning out the honey", Station.BENCH, need(0), SoundEvents.BEEHIVE_WORK, ParticleTypes.FALLING_HONEY, 2, "You turn the handle.",
            "Spun it too fast and broke the comb."),
         s("straining", Station.CAULDRON, MADE, SoundEvents.BOTTLE_FILL, ParticleTypes.FALLING_HONEY, 1, "You hold the cloth.", ""),
         s("bottling", Station.BENCH, MADE, SoundEvents.BOTTLE_FILL, ParticleTypes.FALLING_HONEY, 1, "You hold the jar.", "Sticky everywhere. Again."));
      trade("wildminds:miner",
         s("shovelling gravel", Station.BENCH, need(0), SoundEvents.GRAVEL_HIT, ParticleTypes.POOF, 1, "You fill the hopper.", ""),
         s("washing", Station.BENCH, need(0), SoundEvents.GENERIC_SPLASH, ParticleTypes.SPLASH, 3, "You rock the pan.", "Washed it all away!"),
         s("picking out the ore", Station.BENCH, MADE, SoundEvents.STONE_HIT, ParticleTypes.CRIT, 1, "You point out a glint.", ""));
      trade("wildminds:lumberjack",
         s("splitting", Station.BENCH, MADE, SoundEvents.WOOD_HIT, ParticleTypes.POOF, 3, "You set the log on the block.", "Stuck the axe. Again."),
         s("stacking", Station.BENCH, MADE, SoundEvents.WOOD_PLACE, ParticleTypes.POOF, 1, "You stack the other end.", ""));
   }

   /** The steps of {@code trade}'s work (one, at its workstation, for a trade with none of its own). */
   public static List<Step> of(Products.Trade trade) {
      // (by its profession's id, as they are written down above: "minecraft:weaponsmith")
      String id = Products.professionOf(trade);
      String key = id != null ? id : trade.job();
      List<Step> steps = STEPS.get(key);
      if (steps == null) {
         steps = List.of(s(trade.verb().toLowerCase(java.util.Locale.ROOT), Station.BENCH, MADE, trade.sound(), trade.particle(), 1,
            "You lend a hand.", ""));
         STEPS.put(key, steps);
      }

      return steps;
   }

   /** Each smith's thing's own steps, by trade and key (its material's way of working). */
   private static final Map<String, List<Step>> BY_THING = new HashMap<>();

   /**
    * The steps {@code trade} makes {@code p} in: a smith's things after their material (stone knapped and bound; chainmail
    * drawn, linked and riveted; diamonds cut and set; netherite fused at the fire; copper, iron and gold heated as such),
    * and everything else as its trade works.
    */
   public static List<Step> of(Products.Trade trade, Products.Product p) {
      if (p.material().isEmpty()) {
         return of(trade);
      }

      return BY_THING.computeIfAbsent(trade.job() + "/" + p.key(), k -> material(of(trade), p));
   }

   private static List<Step> material(List<Step> base, Products.Product p) {
      boolean armour = p.kind().equals("helmet") || p.kind().equals("chestplate") || p.kind().equals("leggings") || p.kind().equals("boots");
      // what comes after the heat, the anvil and the water: the trade's own finishing (grinding the edge, hafting, riveting)
      List<Step> tail = new ArrayList<>();
      boolean anvil = false;
      for (Step st : base) {
         if (st.at() == Station.ANVIL && !anvil) {
            anvil = true;
         } else if (st.at() != Station.HEAT && st.at() != Station.WATER) {
            tail.add(st);
         }
      }

      List<Step> out = new ArrayList<>();
      switch (p.material()) {
         case "stone" -> {
            out.add(s("knapping the stone", Station.TABLE, need(0), SoundEvents.STONE_HIT, ParticleTypes.CRIT, 3, "You hold the stone steady.",
               "Shattered it. Another stone."));
            out.add(s("binding the head on", Station.BENCH, MADE, SoundEvents.WOOL_PLACE, ParticleTypes.POOF, 2, "You pull the binding tight.",
               "The binding slipped. Again."));
            return List.copyOf(out);
         }
         case "chainmail" -> {
            out.add(s("drawing the wire", Station.ANVIL, need(0), SoundEvents.CHAIN_PLACE, ParticleTypes.CRIT, 2, "You pull the wire through.",
               "The wire snapped. Draw it again."));
            out.add(s("linking the rings", Station.BENCH, MADE, SoundEvents.CHAIN_PLACE, ParticleTypes.CRIT, 4, "You hold the rings open.",
               "Dropped a whole row. Again."));
            out.add(s("riveting the rings shut", Station.ANVIL, MADE, SoundEvents.IRON_TRAPDOOR_CLOSE, ParticleTypes.CRIT, 2, "You hold the links steady.",
               "A rivet split. Again..."));
            return List.copyOf(out);
         }
         case "diamond", "netherite" -> {
            out.add(s("cutting the diamonds", Station.GRINDSTONE, need(0), SoundEvents.GRINDSTONE_USE, ParticleTypes.CRIT, 3, "You turn the wheel.",
               "Chipped one. Cut it again."));
            out.add(s(armour ? "setting the plates" : "setting the head", Station.ANVIL, MADE, SoundEvents.SMITHING_TABLE_USE, ParticleTypes.ENCHANT, 3,
               "You hold it steady with the tongs.", "One came loose. Set it again."));
            if (p.material().equals("netherite")) {
               out.add(s("fusing the netherite", Station.HEAT, tool(Items.NETHERITE_INGOT), SoundEvents.SMITHING_TABLE_USE, ParticleTypes.LAVA, 3,
                  "You work the bellows hard.", "Not hot enough to take. Back in the fire."));
               out.add(s("quenching", Station.WATER, MADE, SoundEvents.FIRE_EXTINGUISH, ParticleTypes.CLOUD, 1, "You pour fresh water in.",
                  "It cracked in the water! Back to the fire."));
            }

            out.addAll(tail);
            return List.copyOf(out);
         }
         default -> {
            // copper, iron, gold: the trade's own way, its metal heated as itself
            String metal = p.material().equals("gold") ? "gold" : p.material();
            for (Step st : base) {
               out.add(st.at() == Station.HEAT && st.doing().startsWith("heating the ")
                  ? new Step("heating the " + metal, st.at(), st.held(), st.sound(), st.particle(), st.weight(), st.help(), st.oops()) : st);
            }

            return List.copyOf(out);
         }
      }
   }

   /** The step {@code progress} ticks of {@code total} into the work are at. */
   public static int index(List<Step> steps, int progress, int total) {
      int sum = 0;
      for (Step s : steps) {
         sum += s.weight();
      }

      double at = (double)Math.max(0, progress) / Math.max(1, total) * sum;
      int run = 0;
      for (int i = 0; i < steps.size(); i++) {
         run += steps.get(i).weight();
         if (at < run) {
            return i;
         }
      }

      return steps.size() - 1;
   }

   /** Where (in ticks of work) step {@code i} starts. */
   public static int start(List<Step> steps, int i, int total) {
      int sum = 0;
      int before = 0;
      for (int j = 0; j < steps.size(); j++) {
         if (j < i) {
            before += steps.get(j).weight();
         }

         sum += steps.get(j).weight();
      }

      return (int)Math.ceil((double)before / Math.max(1, sum) * total);
   }

   /**
    * Where {@code v} does step {@code step} of its work at {@code site}: the station nearest its workstation (looked for
    * now and then), or null if there is none (it makes do at its workstation).
    */
   public static @Nullable BlockPos station(ServerLevel level, Villager v, BlockPos site, Station at) {
      if (at == Station.BENCH) {
         return site;
      }

      Map<Station, Found> found = FOUND.computeIfAbsent(v, k -> new HashMap<>());
      long now = level.getGameTime();
      Found f = found.get(at);
      if (f != null && now - f.when() < 200L && (f.at() == null || at.is.test(level.getBlockState(f.at())))) {
         return f.at();
      }

      BlockPos best = null;
      double bestD = Double.MAX_VALUE;
      for (BlockPos p : BlockPos.betweenClosed(site.offset(-REACH, -2, -REACH), site.offset(REACH, 2, REACH))) {
         if (!at.is.test(level.getBlockState(p))) {
            continue;
         }

         double d = p.distSqr(site);
         if (d < bestD) {
            bestD = d;
            best = p.immutable();
         }
      }

      found.put(at, new Found(best, now));
      return best;
   }

   /** What {@code v} knew of the stations about its workstation, forgotten (one was built). */
   static void forget(Villager v) {
      FOUND.remove(v);
   }

   /** A station {@code v} could not get to: it is passed over a while. */
   static void unreachable(Villager v, BlockPos at) {
      Map<Station, Found> found = FOUND.get(v);
      if (found == null) {
         return;
      }

      for (Map.Entry<Station, Found> e : found.entrySet()) {
         if (at.equals(e.getValue().at())) {
            e.setValue(new Found(null, v.level().getGameTime()));
         }
      }
   }

   /** The stations {@code steps} need that are missing about {@code site}. */
   public static List<Station> missingFor(ServerLevel level, Villager v, BlockPos site, List<Step> steps) {
      List<Station> out = new ArrayList<>();
      for (Step s : steps) {
         if (s.at() != Station.BENCH && !out.contains(s.at()) && station(level, v, site, s.at()) == null) {
            out.add(s.at());
         }
      }

      return out;
   }

   /** The stations {@code trade}'s work needs that are missing about {@code site} (for telling about the workshop). */
   public static List<Station> missing(ServerLevel level, Villager v, BlockPos site, Products.Trade trade) {
      List<Station> out = new ArrayList<>();
      for (Step s : of(trade)) {
         if (s.at() != Station.BENCH && !out.contains(s.at()) && station(level, v, site, s.at()) == null) {
            out.add(s.at());
         }
      }

      return out;
   }
}
