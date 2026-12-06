package com.wildminds.test;

import com.wildminds.Memories;
import com.wildminds.animal.AnimalMinds;
import com.wildminds.fauna.Drives;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.fauna.Representation;
import com.wildminds.fauna.Reservoirs;
import com.wildminds.fauna.Trait;
import com.wildminds.net.Speech;
import com.wildminds.villager.Life;
import com.wildminds.villager.Mood;
import com.wildminds.villager.Names;
import com.wildminds.villager.People;
import com.wildminds.villager.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * The deeper minds (Wild Minds 1.1): villagers have names of their own and say things (a trade is thanked, and
 * remembered); a death seen leaves them grieving; sheep fear wolves on sight; a hungry cow goes to grass and grazes; a
 * thirsty one to water and drinks; a wolf whose pup is hurt is furious; an animal's fright shows over its head; and
 * what an animal knows of a player is kept with it, and comes back to a mind made anew.
 */
public class DepthTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** What {@code who} says during the test. */
   static List<String> listen(GameTestHelper helper, net.minecraft.world.entity.Entity who, int until) {
      List<String> heard = new ArrayList<>();
      Consumer<Speech.Said> ear = s -> {
         if (s.who() == who) {
            heard.add(s.text().getString());
         }
      };
      Speech.LISTENERS.add(ear);
      helper.runAfterDelay(until, () -> Speech.LISTENERS.remove(ear));
      return heard;
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 30)
   public void aVillagerHasANameAndThanksATrade(GameTestHelper helper) {
      Arena a = new Arena(helper, 140);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 141.0, 2.5, "customer");
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      Villager twin = com.wildminds.folk.Folk.WILD_FOLK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
      twin.setUUID(v.getUUID());
      check(helper, Names.of(v).equals(Names.of(twin)) && !Names.of(v).isEmpty(), "a name of its own, the same each time: " + Names.of(v));
      List<String> heard = listen(helper, v, 25);
      helper.runAfterDelay(3, () -> {
         v.setTradingPlayer(p);
         v.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 4, 1, 0.05F));
         v.setTradingPlayer(null);
      });
      helper.runAfterDelay(6, () -> {
         check(helper, Life.of(v).within(Life.TRADED, 100L, helper.getLevel().getGameTime()), "the trade is remembered");
         check(helper, !heard.isEmpty(), "and thanked: " + heard);
         Representation r = People.mind(v).knowledge().get(p.getUUID());
         check(helper, r != null && r.familiarity() > 0.0F, "the customer a little better known: " + r);
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void aDeathSeenLeavesThemGrieving(GameTestHelper helper) {
      Arena a = new Arena(helper, 150);
      Villager dies = a.put(com.wildminds.folk.Folk.WILD_FOLK, -1, 0, m -> true);
      Villager sees = a.put(com.wildminds.folk.Folk.WILD_FOLK, 2, 0, m -> true);
      List<String> heard = listen(helper, sees, 70);
      // (no one to fear: a death by no hand)
      helper.runAfterDelay(8, () -> dies.kill(helper.getLevel()));
      helper.runAfterDelay(60, () -> {
         check(helper, Voice.mood(sees) == Mood.GRIEVING, "grieving: " + Voice.mood(sees));
         check(helper, heard.stream().anyMatch(l -> l.contains(Names.of(dies))), "and says so, by name: " + heard);
         sees.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void sheepFearAWolfOnSight(GameTestHelper helper) {
      Arena a = new Arena(helper, 160);
      Sheep s = a.put(EntityTypes.SHEEP, 0, 0, m -> m.trait(Trait.NERVOUSNESS) > 0.5F);
      Wolf w = a.put(EntityTypes.WOLF, 0, 8, m -> true);
      w.setNoAi(true);
      helper.runAfterDelay(40, () -> {
         Representation r = FaunaMind.of(s).knowledge().get(w.getUUID());
         check(helper, r != null && r.alarm() > 0.1F, "a wolf in sight frightens a sheep: " + r);
         s.discard();
         w.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 600)
   public void aHungryCowGoesToGrassAndGrazes(GameTestHelper helper) {
      Arena a = new Arena(helper, 170);
      BlockPos c = helper.absolutePos(new BlockPos(0, 170, 0));
      for (int x = 5; x <= 8; x++) {
         for (int z = -2; z <= 2; z++) {
            helper.getLevel().setBlock(c.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
         }
      }

      Cow cow = a.put(EntityTypes.COW, -4, 0, m -> m.trait(Trait.NERVOUSNESS) < 0.6F);
      FaunaMind m = FaunaMind.of(cow);
      m.reservoirs().set(Reservoirs.HUNGER, 1.0F);
      boolean[] reached = new boolean[1];
      HerdTests.poll(helper, 1, 590, () -> {
         // at the patch (on it, or at its edge, head down to it), at some time (grass it eats turns to dirt: the patch, not the grass)
         BlockPos at = helper.relativePos(cow.blockPosition());
         double dx = Math.max(0, Math.max(5 - at.getX(), at.getX() - 8));
         double dz = Math.max(0, Math.max(-2 - at.getZ(), at.getZ() - 2));
         reached[0] |= dx * dx + dz * dz <= 9.0 && Math.abs(at.getY() - 171) <= 2;

         if (reached[0] && m.reservoirs().level(Reservoirs.HUNGER) < 0.8F) {
            cow.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(595, () -> check(helper, false, "it goes to the grass and grazes: reached " + reached[0] + ", at " + helper.relativePos(cow.blockPosition())
         + " " + m.describe()));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 300)
   public void aThirstyCowGoesToWaterAndDrinks(GameTestHelper helper) {
      Arena a = new Arena(helper, 180);
      BlockPos c = helper.absolutePos(new BlockPos(0, 180, 0));
      for (int x = 6; x <= 7; x++) {
         for (int z = -1; z <= 1; z++) {
            helper.getLevel().setBlock(c.offset(x, 0, z), Blocks.WATER.defaultBlockState(), 2);
         }
      }

      Cow cow = a.put(EntityTypes.COW, -3, 0, m -> m.trait(Trait.NERVOUSNESS) < 0.6F);
      FaunaMind m = FaunaMind.of(cow);
      m.reservoirs().set(Reservoirs.THIRST, 1.0F);
      HerdTests.poll(helper, 20, 290, () -> {
         if (m.reservoirs().level(Reservoirs.THIRST) < 0.8F) {
            check(helper, m.holds(Drives.DRINK) || m.reservoirs().level(Reservoirs.THIRST) < 0.8F, "it drinks");
            cow.discard();
            for (int x = 6; x <= 7; x++) {
               for (int z = -1; z <= 1; z++) {
                  helper.getLevel().setBlock(c.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
               }
            }

            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(295, () -> check(helper, false, "it drinks: " + m.describe()));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 90)
   public void aWolfWhosePupIsHurtIsFurious(GameTestHelper helper) {
      Arena a = new Arena(helper, 190);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 191.0, 6.5, "pup-kicker");
      Wolf mother = a.put(EntityTypes.WOLF, -2, 0, m -> m.trait(Trait.SYMPATHY) > 0.7F);
      Wolf pup = a.put(EntityTypes.WOLF, 1, 0, m -> true);
      pup.setBaby(true);
      helper.runAfterDelay(8, () -> {
         pup.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F);
         pup.setLastHurtByMob(p);
      });
      // (furious within a few seconds; how fast its anger rises depends on its temper)
      HerdTests.poll(helper, 10, 70, () -> {
         Representation r = FaunaMind.of(mother).knowledge().get(p.getUUID());
         if (r == null || r.anger() <= 0.25F) {
            return false;
         }

         mother.discard();
         pup.discard();
         a.done();
         helper.succeed();
         return true;
      });
      helper.runAfterDelay(75, () -> check(helper, false, "its pup hurt, it is furious: " + FaunaMind.of(mother).knowledge().get(p.getUUID())));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 30)
   public void anAnimalsFrightShowsOverItsHead(GameTestHelper helper) {
      Arena a = new Arena(helper, 200);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 201.0, 4.5, "scarer");
      Sheep s = a.put(EntityTypes.SHEEP, 0, 0, m -> m.trait(Trait.BRAVERY) < 0.3F);
      List<String> heard = listen(helper, s, 25);
      helper.runAfterDelay(5, () -> s.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F));
      helper.runAfterDelay(15, () -> {
         check(helper, heard.contains("!"), "a \"!\" over it: " + heard);
         s.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 40)
   public void whatAnAnimalKnowsOfAPlayerIsKeptWithIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 210);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 211.0, 3.5, "keeper");
      Cow cow = a.put(EntityTypes.COW, 0, 0, m -> true);
      helper.runAfterDelay(5, () -> cow.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(p), 1.0F));
      helper.runAfterDelay(12, () -> {
         FaunaMind m = FaunaMind.of(cow);
         Memories.keepNow(m, cow);
         Memories.Saved saved = cow.getAttached(Memories.MEMORY);
         check(helper, saved != null && saved.known().stream().anyMatch(k -> k.id().equals(p.getUUID().toString()) && k.alarm() > 0.05F),
            "kept with it: " + saved);
         // a cow made anew with what it kept (as when the world loads it again)
         Cow again = EntityTypes.COW.create(helper.getLevel(), EntitySpawnReason.COMMAND);
         again.setAttached(Memories.MEMORY, saved);
         var at = a.at(3, 0);
         again.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
         helper.getLevel().addFreshEntity(again);
         if (FaunaMind.of(again) == null) {
            AnimalMinds.install(again);
         }

         Representation r = FaunaMind.of(again).knowledge().get(p.getUUID());
         check(helper, r != null && r.alarm() > 0.05F && "keeper".equals(r.name()), "it remembers who hurt it: " + r);
         cow.discard();
         again.discard();
         a.done();
         helper.succeed();
      });
   }
}
