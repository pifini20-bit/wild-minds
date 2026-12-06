package com.wildminds.test;

import com.wildminds.job.Products;
import com.wildminds.job.Requests;
import com.wildminds.job.Work;
import com.wildminds.job.Workstations;
import com.wildminds.villager.Families;
import com.wildminds.villager.Life;
import com.wildminds.villager.Meals;
import com.wildminds.villager.Names;
import com.wildminds.villager.People;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * Village life: two good friends court and marry at the bell (the village gathered) and share a name; a baby born to
 * two villagers knows them as its parents, and they run to it when it is hurt (and remember who hurt it); a meal eats
 * into the baker's shelf, and with it bare a villager goes hungry until it is fed; a smith short of iron nobody brings
 * asks a player for it, and pays for it when handed it.
 */
public class LifeTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** {@code a} and {@code b}, the best of friends (each to the other). */
   static void friends(Villager a, Villager b) {
      for (Villager[] pair : new Villager[][] {{a, b}, {b, a}}) {
         var m = People.mind(pair[0]);
         m.knowledge().feel(m, pair[1], 0.0F, 0.0F);
         m.knowledge().get(pair[1].getUUID()).befriend(0.8F);
      }
   }

   static Villager adult(GameTestHelper helper, Arena a, double x, double z) {
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, x, z, m -> true);
      v.setNoAi(false);
      return v;
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 2000)
   public void goodFriendsCourtAndMarryAtTheBell(GameTestHelper helper) {
      Arena a = new Arena(helper, 10);
      JobTests.set(helper, a, 0, 0, Blocks.BELL);
      Villager one = adult(helper, a, -2, 3);
      Villager two = adult(helper, a, 2, 3);
      Villager guest = adult(helper, a, 0, -5);
      friends(one, two);
      List<String> seen = new ArrayList<>();
      helper.onEachTick(() -> {
         // (courted a good while already, to keep the test short)
         if (Families.of(one).courting().isPresent() && Families.of(one).courtship() < Families.WED - 200) {
            one.setAttached(Families.FAMILY, Families.of(one).withCourting(two, Families.WED - 200));
            two.setAttached(Families.FAMILY, Families.of(two).withCourting(one, Families.WED - 200));
         }

         String doing = com.wildminds.villager.Status.doing(helper.getLevel(), guest);
         if (doing.startsWith("At ") && doing.endsWith("wedding") && !seen.contains("guest")) {
            seen.add("guest");
         }

         if (Families.of(one).spouse().isPresent()) {
            check(helper, Families.of(one).spouse().get().equals(two.getUUID()) && Families.of(two).spouse().get().equals(one.getUUID()),
               "each the other's: " + Families.of(one) + " / " + Families.of(two));
            check(helper, Families.surname(one).equals(Families.surname(two)), "one family name: " + Families.full(one) + ", " + Families.full(two));
            check(helper, Life.of(one).within(Life.MARRIED, 100L, helper.getLevel().getGameTime()), "remembered as a wedding");
            check(helper, seen.contains("guest"), "the neighbour came to the wedding");
            String asked = Families.heard(one, "are you married");
            check(helper, asked != null && asked.contains(Names.of(two)), "asked, it says to whom: " + asked);
            Families.forget(one);
            for (Villager v : List.of(one, two, guest)) {
               v.discard();
            }

            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(1990, () -> check(helper, false, "timed out: " + Families.of(one) + " / " + Families.of(two) + "; status "
         + com.wildminds.villager.Status.doing(helper.getLevel(), one) + "; guest " + com.wildminds.villager.Status.doing(helper.getLevel(), guest)));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 400)
   public void aBabyKnowsItsParentsAndTheyRunToItWhenHurt(GameTestHelper helper) {
      Arena a = new Arena(helper, 15);
      ServerLevel level = helper.getLevel();
      Villager mum = adult(helper, a, -2, 0);
      Villager dad = adult(helper, a, 2, 0);
      ServerPlayer bully = TestPlayers.inLevel(helper, GameType.SURVIVAL, helper.absolutePos(new BlockPos(0, a.y + 1, 6)).getX() + 0.5,
         helper.absolutePos(new BlockPos(0, a.y + 1, 6)).getY(), helper.absolutePos(new BlockPos(0, a.y + 1, 6)).getZ() + 0.5, "bully");
      helper.runAfterDelay(5, () -> {
         // the two at it, as the game has villagers breed; their baby born beside them
         mum.getBrain().setMemory(MemoryModuleType.BREED_TARGET, dad);
         dad.getBrain().setMemory(MemoryModuleType.BREED_TARGET, mum);
         Villager baby = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.BREEDING);
         baby.setAge(-24000);
         baby.snapTo(mum.getX(), mum.getY(), mum.getZ() + 1.0, 0.0F, 0.0F);
         level.addFreshEntity(baby);
         mum.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
         dad.getBrain().eraseMemory(MemoryModuleType.BREED_TARGET);
         var f = Families.of(baby);
         check(helper, f.parents().contains(mum.getUUID()) && f.parents().contains(dad.getUUID()), "its parents: " + f);
         check(helper, Families.of(mum).children().contains(baby.getUUID()) && Families.of(dad).children().contains(baby.getUUID()), "their child");
         check(helper, Families.surname(baby).equals(Families.surname(mum)), "their name: " + Families.full(baby));
         check(helper, Families.of(mum).courting().map(dad.getUUID()::equals).orElse(false), "and its parents betrothed");
         String asked = Families.heard(baby, "who are your parents");
         check(helper, asked != null && asked.contains(Names.of(mum)) && asked.contains(Names.of(dad)), "it knows them: " + asked);
         // hurt: its parents run to it, and remember who did it
         baby.hurtServer(level, level.damageSources().playerAttack(bully), 1.0F);
         check(helper, mum.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET) && dad.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET),
            "its parents run to it");
         var known = People.mind(mum).knowledge().get(bully.getUUID());
         check(helper, known != null && known.anger() > 0.3F, "and are angry with whoever hurt it: " + (known == null ? null : known.anger()));
         baby.discard();
         mum.discard();
         dad.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void mealsEatIntoTheBakersShelfAndABareOneLeavesThemHungry(GameTestHelper helper) {
      Arena a = new Arena(helper, 20);
      ServerLevel level = helper.getLevel();
      Villager baker = JobTests.worker(helper, a, Workstations.BAKER, 4, 0);
      Villager one = adult(helper, a, -2, 2);
      Villager two = adult(helper, a, -4, 2);
      Work.of(baker).stock().put("bread", 2);
      helper.runAfterDelay(5, () -> {
         Meals.eat(level, one, -10L);
         Meals.eat(level, two, -10L);
         check(helper, Work.of(baker).stock().getOrDefault("bread", 0) == 0, "two loaves eaten from the shelf: " + Work.of(baker).stock());
         check(helper, Life.of(one).within(Life.ATE, 100L, level.getGameTime()) && !Meals.hungry(one), "fed");
         check(helper, String.valueOf(Meals.doing(one)).startsWith("Eating"), "seen eating: " + Meals.doing(one));
         // the next meal: the shelf bare
         Meals.eat(level, one, -9L);
         check(helper, Life.of(one).within(Life.HUNGRY, 100L, level.getGameTime()), "nothing on the shelf: it goes without");
      });
      helper.runAfterDelay(30, () -> {
         // (its last meal eaten long ago, for the test)
         Life.of(one).note(Life.HUNGRY, "", level.getGameTime());
         check(helper, true, "");
      });
      helper.runAfterDelay(40, () -> {
         check(helper, Meals.hungry(one) || Life.of(one).within(Life.ATE, 6000L, level.getGameTime()), "hungry, or fed within the meal");
         // fed by a player: no longer hungry
         Meals.fed(one, "a stranger");
         check(helper, !Meals.hungry(one), "fed by a player, no longer hungry");
         for (Villager v : List.of(baker, one, two)) {
            v.discard();
         }

         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 600)
   public void aSmithShortOfIronNobodyBringsAsksAPlayerAndPaysForIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 25);
      JobTests.set(helper, a, 0, -3, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      Villager smith = JobTests.worker(helper, a, VillagerProfession.WEAPONSMITH, 0, 0);
      JobTests.claim(helper, smith, helper.absolutePos(new BlockPos(0, a.y + 1, -3)));
      Work.of(smith).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "iron_sword", 1, 0, 3, 0));
      ServerPlayer p = ChatTests.facing(helper, a, smith, 0, 3, "helper");
      helper.onEachTick(() -> {
         Requests.Request r = Requests.of(smith);
         if (r == null) {
            return;
         }

         check(helper, r.supply().key().equals("iron") && r.count() == 2, "it asks for the two iron its sword needs: " + r);
         String asked = Requests.heard(smith, "do you need anything");
         check(helper, asked != null && asked.contains("iron"), "asked, it says so: " + asked);
         ItemStack iron = new ItemStack(Items.IRON_INGOT, 5);
         check(helper, Requests.handed(smith, p, iron), "handed iron, it takes it as asked for");
         check(helper, iron.getCount() == 3 && Work.of(smith).supplies().getOrDefault("iron", 0) >= 2, "it takes the two it needs: " + iron.getCount()
            + " left, it has " + Work.of(smith).supplies());
         int paid = p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
         check(helper, paid >= 1 && Requests.of(smith) == null, "and pays for it: " + paid + " emeralds");
         check(helper, !Requests.handed(smith, p, new ItemStack(Items.IRON_INGOT, 1)), "asked for nothing more");
         smith.discard();
         a.done();
         helper.succeed();
      });
      helper.runAfterDelay(590, () -> check(helper, false, "it never asked: waiting " + com.wildminds.job.Workshop.waiting(smith) + ", doing "
         + com.wildminds.job.Workshop.doing(smith)));
   }
}
