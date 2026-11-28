package com.wildminds.test;

import com.wildminds.village.Library;
import com.wildminds.village.Workshops;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The mod's own styles (tools/kit: the uploaded builds broken down into parts, new buildings composed from them), one
 * for each kingdom's villages: Hearthwood (plains), Mossbough (taiga), Rimehold (snowy), Dustfront (desert),
 * Lanterncourt (savanna). Each has its homes, workshops, a town's buildings and a capital's (boxes, and shaped ones: L and
 * cross plans, round and octagonal towers, domes, spires, terraces, tiers), in its own village style
 * only, its doorsteps joined to that style's streets, its homes and workshops among that style's village houses; a
 * workshop has its trade's workstation and no other, a home its beds and no workstation. Each style's buildings stand
 * whole when placed, every one of them: a door to go in by, its beds in it, room to stand at its doorstep.
 */
public class StyleTests {
   static final Map<String, String> LOOKS = Map.of("hearthwood", "plains", "mossbough", "taiga", "rimehold", "snowy", "dustfront", "desert",
      "lanterncourt", "savanna");
   /** Every job-site block a villager could take a trade at (and the bell). */
   static final List<Block> STATIONS = List.of(Blocks.SMITHING_TABLE, Blocks.GRINDSTONE, Blocks.BLAST_FURNACE, Blocks.STONECUTTER, Blocks.CAULDRON,
      Blocks.WATER_CAULDRON, Blocks.BREWING_STAND, Blocks.FLETCHING_TABLE, Blocks.LECTERN, Blocks.SMOKER, Blocks.CARTOGRAPHY_TABLE, Blocks.COMPOSTER,
      Blocks.LOOM, Blocks.BARREL, Blocks.BELL);

   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** A style's village buildings (not its landmarks, camps and ruins out in the wild: RealmLifeTests has those). */
   static List<Library.Entry> of(String look) {
      return Library.every().stream().filter(e -> e.name().startsWith(look + "_") && !java.util.Set.of(Library.LANDMARK, Library.CAMP, Library.RUIN)
         .contains(e.kind())).toList();
   }

   static Block station(String trade) {
      String job = trade.substring(trade.indexOf(':') + 1);
      return switch (job) {
         case "toolsmith" -> Blocks.SMITHING_TABLE;
         case "weaponsmith" -> Blocks.GRINDSTONE;
         case "armorer" -> Blocks.BLAST_FURNACE;
         case "mason" -> Blocks.STONECUTTER;
         case "leatherworker" -> Blocks.CAULDRON;
         case "cleric" -> Blocks.BREWING_STAND;
         case "fletcher" -> Blocks.FLETCHING_TABLE;
         case "librarian" -> Blocks.LECTERN;
         case "butcher" -> Blocks.SMOKER;
         case "cartographer" -> Blocks.CARTOGRAPHY_TABLE;
         case "farmer" -> Blocks.COMPOSTER;
         case "shepherd" -> Blocks.LOOM;
         case "fisherman" -> Blocks.BARREL;
         default -> BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("wildminds", switch (job) {
            case "baker" -> "bread_oven";
            case "carpenter" -> "joinery_bench";
            case "beekeeper" -> "honey_extractor";
            case "miner" -> "ore_sluice";
            default -> "chopping_block";
         }));
      };
   }

   static List<StructureTemplate.StructureBlockInfo> find(StructureTemplate t, Block b) {
      return t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), b);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void eachKingdomsStyleHasItsBuildingsInItsOwnVillages(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      var pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
      for (Map.Entry<String, String> look : LOOKS.entrySet()) {
         String style = look.getValue();
         List<Library.Entry> all = of(look.getKey());
         List<Library.Entry> homes = all.stream().filter(e -> e.kind().equals(Library.HOME)).toList();
         List<Library.Entry> shops = all.stream().filter(e -> e.kind().equals(Library.WORKSHOP)).toList();
         check(helper, homes.size() >= 3 && shops.size() == 3 && all.stream().filter(e -> e.kind().equals(Library.TOWN)).count() >= 3
            && all.stream().filter(e -> e.kind().equals(Library.CAPITAL)).count() == 1, look.getKey() + ": homes, three workshops, a town's, a capital's: " + all);
         var houses = (com.finndog.moogs_structures.mixins.structures.StructurePoolAccessor)pools.getValue(Identifier.withDefaultNamespace("village/" + style
            + "/houses"));
         List<String> in = houses.moogs_structures_getRawTemplates().stream().map(p -> Workshops.location(p.getFirst())).toList();
         for (Library.Entry e : all) {
            check(helper, e.styles().equals(List.of(style)), e.name() + " is of the " + style + " villages only: " + e.styles());
            StructureTemplate t = level.getStructureManager().get(e.template(style)).orElse(null);
            check(helper, t != null, e.name() + " is made");
            check(helper, find(t, Blocks.JIGSAW).stream().anyMatch(j -> j.pos().equals(e.door()) && j.nbt() != null
               && ("minecraft:village/" + style + "/streets").equals(j.nbt().getStringOr("pool", ""))), e.name() + "'s doorstep joins the streets");
            boolean house = e.kind().equals(Library.HOME) || e.kind().equals(Library.WORKSHOP) || e.kind().equals(Library.HOMESTEAD);
            check(helper, in.contains(e.template(style).toString()) == house, e.name() + (house ? " is" : " is not") + " among the village's houses");
            List<Block> stations = STATIONS.stream().filter(b -> !find(t, b).isEmpty()).toList();
            if (e.kind().equals(Library.HOME)) {
               check(helper, e.beds() >= 2, e.name() + " has beds for a couple: " + e.beds());
               check(helper, stations.isEmpty(), e.name() + " has no workstation to take a job at: " + stations);
            } else if (e.kind().equals(Library.WORKSHOP)) {
               Block mine = station(e.trade());
               check(helper, !find(t, mine).isEmpty(), e.name() + " has its " + e.trade() + "'s workstation");
               check(helper, stations.stream().allMatch(b -> b == mine), e.name() + " has no other trade's workstation: " + stations);
            }
         }
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void everyBuildingOfEveryStyleStandsWholeWithADoorAndItsBeds(GameTestHelper helper) {
      Arena a = new Arena(helper, 333, 20, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      BlockPos at = helper.absolutePos(new BlockPos(-14, a.y + 1, -14));
      List<String> done = new ArrayList<>();
      for (String look : LOOKS.keySet()) {
         for (Library.Entry e : of(look)) {
            StructureTemplate t = level.getStructureManager().get(e.template(e.styles().getFirst())).orElseThrow();
            t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), 2);
            var size = t.getSize();
            int blocks = 0;
            int heads = 0;
            BlockPos door = null;
            for (BlockPos p : BlockPos.betweenClosed(at, at.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) {
               BlockState s = level.getBlockState(p);
               if (s.isAir()) {
                  continue;
               }

               blocks++;
               if (s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD) {
                  heads++;
               }

               if (s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && door == null) {
                  door = p.immutable();
               }
            }

            check(helper, blocks > 300, e.name() + " stands whole: " + blocks + " blocks");
            check(helper, heads >= e.beds(), e.name() + " has its " + e.beds() + " beds: " + heads);
            check(helper, door != null, e.name() + " has a door");
            // the way in: the doorstep, room to stand on it, and the door beside it
            BlockPos step = at.offset(e.door());
            check(helper, level.getBlockState(step).is(Blocks.JIGSAW) && level.getBlockState(step.above()).isAir()
               && level.getBlockState(step.above(2)).isAir(), e.name() + ": room to stand at its doorstep");
            done.add(e.name());
            for (BlockPos p : BlockPos.betweenClosed(at, at.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1))) {
               level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
         }
      }

      int all = LOOKS.keySet().stream().mapToInt(l -> of(l).size()).sum();
      check(helper, done.size() == all && all >= 50, "every building of every style: " + done.size() + " of " + all);
      a.done();
      helper.succeed();
   }
}
