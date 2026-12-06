package com.wildminds.test;

import com.wildminds.job.Work;
import com.wildminds.village.Crown;
import com.wildminds.village.Growth;
import com.wildminds.village.Library;
import com.wildminds.village.Realm;
import com.wildminds.village.Workshops;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The structure library, with the test builds (tools/fixtures.py: four small buildings exported as a builder would,
 * run through tools/library.py): it is read, each in the five styles (made in the desert's sandstone there), with its
 * door joined to the streets; its homes and workshops are among the game's village houses, its town and capital
 * buildings not. A capital builds its Sovereign a hall from it, and, a town, its tavern. A village lacking a trade
 * builds that trade's workshop, and a traveller comes for the work.
 */
public class LibraryTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void theLibraryIsReadAndItsHomesAndWorkshopsJoinTheVillages(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      Library.Entry home = Library.byName("test_family_home");
      Library.Entry forge = Library.byName("test_forge");
      Library.Entry tavern = Library.byName("test_tavern");
      Library.Entry hall = Library.byName("test_great_hall");
      check(helper, home != null && forge != null && tavern != null && hall != null, "the four test builds are read: " + Library.all());
      check(helper, home.kind().equals(Library.HOME) && home.beds() == 2, "a home with two beds: " + home);
      check(helper, forge.kind().equals(Library.WORKSHOP) && forge.trade().equals("minecraft:armorer"), "a workshop, an armourer's: " + forge);
      check(helper, tavern.kind().equals(Library.TOWN) && hall.kind().equals(Library.CAPITAL), "a town's tavern, a capital's hall");
      for (String style : Workshops.STYLES) {
         for (Library.Entry e : List.of(home, forge, tavern, hall)) {
            StructureTemplate t = level.getStructureManager().get(e.template(style)).orElse(null);
            check(helper, t != null, "made in " + style + ": " + e.name());
         }
      }

      // in the desert, of sandstone; joined to the desert's streets at its door
      StructureTemplate desert = level.getStructureManager().get(home.template("desert")).orElseThrow();
      List<StructureTemplate.StructureBlockInfo> blocks = desert.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem
         .StructurePlaceSettings(), Blocks.SMOOTH_SANDSTONE);
      check(helper, !blocks.isEmpty() && desert.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
         Blocks.OAK_PLANKS).isEmpty(), "in the desert, its oak is sandstone");
      List<StructureTemplate.StructureBlockInfo> jigsaws = desert.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem
         .StructurePlaceSettings(), Blocks.JIGSAW);
      check(helper, jigsaws.stream().anyMatch(j -> j.pos().equals(home.door()) && j.nbt() != null
         && "minecraft:village/desert/streets".equals(j.nbt().getStringOr("pool", ""))), "its doorstep joined to the desert's streets: " + home.door());
      // its homes and workshops among the houses of the game's villages; its town and capital buildings not
      var pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
      var houses = (com.finndog.moogs_structures.mixins.structures.StructurePoolAccessor)pools.getValue(Identifier.withDefaultNamespace("village/plains/houses"));
      List<String> in = houses.moogs_structures_getRawTemplates().stream().map(p -> Workshops.location(p.getFirst())).toList();
      check(helper, in.contains("wildminds:library/plains/test_family_home") && in.contains("wildminds:library/plains/test_forge"),
         "its home and workshop are among the plains village's houses");
      check(helper, !in.contains("wildminds:library/plains/test_tavern") && !in.contains("wildminds:library/plains/test_great_hall"),
         "its town and capital buildings are not");
      helper.succeed();
   }

   /** A village of {@code n} masons (wood and stone their own), about a bell, with beds to spare; the bell's place. */
   static BlockPos village(GameTestHelper helper, Arena a, int n, List<Villager> people) {
      ServerLevel level = helper.getLevel();
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      // (a bed each, and two to spare: nobody wants for a home)
      for (int i = 0; i < n + 2; i++) {
         BlockPos head = helper.absolutePos(new BlockPos(-3 + 2 * i, a.y + 1, -4));
         level.setBlock(head, Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.HEAD).setValue(BedBlock.FACING,
            net.minecraft.core.Direction.NORTH), 3);
         level.setBlock(head.south(), Blocks.BED.white().defaultBlockState().setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.FACING,
            net.minecraft.core.Direction.NORTH), 3);
      }

      for (int i = 0; i < n; i++) {
         Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, -4 + 2 * i, 3, m -> true);
         v.setVillagerData(v.getVillagerData().withProfession(BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(VillagerProfession.MASON)).withLevel(2));
         v.setVillagerXp(20);
         v.refreshBrain(level);
         Work.of(v).supplies().put("wood", 600);
         Work.of(v).supplies().put("stone", 600);
         v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
         BlockPos bed = helper.absolutePos(new BlockPos(-3 + 2 * i, a.y + 1, -4));
         level.getPoiManager().take(h -> true, (h, at) -> at.equals(bed), bed, 1);
         v.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
         people.add(v);
      }

      return bell;
   }

   static void undo(GameTestHelper helper, Arena a, BlockPos bell, List<Villager> people, List<BlockPos> sites) {
      ServerLevel level = helper.getLevel();
      people.forEach(net.minecraft.world.entity.Entity::discard);
      for (BlockPos site : sites) {
         VillageTests.clearHouse(level, site, 9);
      }

      VillageTests.unsettle(level, bell);
      level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
      for (int i = 0; i < people.size() + 2; i++) {
         BlockPos head = helper.absolutePos(new BlockPos(-3 + 2 * i, a.y + 1, -4));
         level.setBlock(head, Blocks.AIR.defaultBlockState(), 2 | 16);
         level.setBlock(head.south(), Blocks.AIR.defaultBlockState(), 2 | 16);
      }

      VillageTests.wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, false);
      a.done();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 7000)
   public void aCapitalBuildsItsSovereignAHallAndATownItsTavern(GameTestHelper helper) {
      Arena a = new Arena(helper, 180, 30, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      VillageTests.wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, true);
      List<Villager> people = new ArrayList<>();
      // (four of them: too few to send for a trade they lack)
      BlockPos bell = village(helper, a, 4, people);
      Realm.Settlement town = Realm.found(level, bell);
      Realm.rank(level, town.id(), "town");
      Crown.capital(level, town);
      VillageTests.building();
      List<BlockPos> sites = new ArrayList<>();
      List<String> story = new ArrayList<>();
      helper.runAfterDelay(6990, () -> check(helper, false, "timed out (" + VillageTests.built0() + "): " + story + "; projects "
         + Growth.projects(level).stream().filter(p -> p.bell().equals(bell)).toList() + "; vote " + Growth.RESULTS.get(bell) + "; need "
         + Growth.need(level, bell)));
      helper.onEachTick(() -> {
         Growth.Project now = Growth.projects(level).stream().filter(p -> p.bell().equals(bell)).findFirst().orElse(null);
         if (now != null) {
            if (!sites.contains(now.site())) {
               sites.add(now.site());
               story.add(now.why() + " " + now.piece());
            }

            return;
         }

         if (!sites.isEmpty() && "built".equals(Growth.SETTLED.get(sites.getLast()))) {
            if (story.size() == 2) {
               VillageTests.built();
               check(helper, story.equals(List.of("hall test_great_hall", "civic test_tavern")), "the capital's hall first, then the town's tavern: " + story);
               check(helper, Growth.need(level, bell) == null, "and it wants for nothing more: " + Growth.need(level, bell));
               Crown.reset(level, town.realm());
               undo(helper, a, bell, people, sites);
               helper.succeed();
               return;
            }
         }

         if (helper.getTick() % 200 == 40) {
            people.forEach(v -> v.snapTo(bell.getX() + 0.5 + v.getRandom().nextInt(5) - 2, bell.getY(), bell.getZ() + 2.5, 0.0F, 0.0F));
            // (a town, though only four live here: counted, it would be a hamlet)
            Realm.rank(level, town.id(), "town");
            Growth.callVote(level, bell);
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 4000)
   public void aVillageLackingATradeBuildsItsWorkshopAndATravellerComesForIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 240, 30, Blocks.GRASS_BLOCK);
      ServerLevel level = helper.getLevel();
      VillageTests.wall(level, helper.absolutePos(new BlockPos(0, a.y, 0)), 30, true);
      List<Villager> people = new ArrayList<>();
      // (five of them: enough to send for a trade)
      BlockPos bell = village(helper, a, 5, people);
      VillageTests.building();
      BlockPos[] site = new BlockPos[1];
      Growth.Project[] project = new Growth.Project[1];
      helper.runAfterDelay(3990, () -> check(helper, false, "timed out (" + VillageTests.built0() + "): " + (project[0] == null ? "no project" : project[0])
         + "; vote " + Growth.RESULTS.get(bell) + "; need " + Growth.need(level, bell)));
      helper.onEachTick(() -> {
         if (site[0] == null) {
            Growth.projects(level).stream().filter(p -> p.bell().equals(bell)).findFirst().ifPresent(p -> {
               site[0] = p.site();
               project[0] = p;
            });
            if (site[0] == null && helper.getTick() % 300 == 40) {
               people.forEach(v -> v.snapTo(bell.getX() + 0.5 + v.getRandom().nextInt(5) - 2, bell.getY(), bell.getZ() + 2.5, 0.0F, 0.0F));
               Growth.callVote(level, bell);
            }

            return;
         }

         java.util.UUID traveller = Growth.ARRIVED.get(site[0]);
         if (traveller == null) {
            return;
         }

         VillageTests.built();
         Growth.Project p = project[0];
         check(helper, Growth.TRADE.equals(p.why()) && !p.trade().isEmpty(), "a workshop, for a trade it had nobody of: " + p);
         // its workstation stands in it
         var job = BuiltInRegistries.VILLAGER_PROFESSION.listElements().filter(j -> j.key().identifier().getPath().equals(p.trade().replace(' ', '_')))
            .findFirst().orElseThrow();
         long stations = level.getPoiManager().getCountInRange(job.value().heldJobSite(), site[0], 9,
            net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY);
         check(helper, stations > 0, "with its workstation in it (" + p.trade() + ")");
         check(helper, level.getEntity(traveller) instanceof com.wildminds.folk.WildFolk v && v.isAlive(), "and a traveller came for the work");
         level.getEntity(traveller).discard();
         undo(helper, a, bell, people, List.of(site[0]));
         helper.succeed();
      });
   }
}
