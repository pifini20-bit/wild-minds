package com.wildminds.test;

import com.wildminds.job.Counter;
import com.wildminds.job.Products;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.net.CounterNet;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * The workshop counter: each smith makes every kind of its things in every material the game has (stone to netherite),
 * each with its price, time, materials, the level it takes and how it is made, step by step; at the counter, a player
 * orders a netherite sword (refused until they bring a netherite ingot; then paid for, ingot and all, the smith gaining a
 * trade's experience), calls it off (everything back), orders an iron sword and sees it made step by step (heating,
 * hammering, quenching, grinding, fitting: what the smith holds changing with them, the counter told each step), and
 * collects it there.
 */
public class CounterTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
      return p.getInventory().clearOrCountMatchingItems(s -> s.is(item), 0, p.inventoryMenu.getCraftSlots());
   }

   @GameTest(environment = "wildminds-test:day")
   public void eachSmithMakesEveryKindInEveryMaterial(GameTestHelper helper) {
      Map<String, List<String>> expect = Map.of(
         "minecraft:toolsmith", List.of("pickaxe", "axe", "shovel", "hoe"),
         "minecraft:weaponsmith", List.of("sword", "axe", "spear"),
         "minecraft:armorer", List.of("helmet", "chestplate", "leggings", "boots"));
      for (Map.Entry<String, List<String>> e : expect.entrySet()) {
         Products.Trade trade = Products.trade(e.getKey());
         Map<String, Set<String>> found = new TreeMap<>();
         for (Products.Product p : trade.products()) {
            if (!p.material().isEmpty()) {
               found.computeIfAbsent(p.kind(), k -> new LinkedHashSet<>()).add(p.material());
               String id = BuiltInRegistries.ITEM.getKey(p.make().get().getItem()).getPath();
               check(helper, id.equals(p.key()), e.getKey() + ": " + p.key() + " makes " + id);
               check(helper, com.wildminds.job.Steps.of(e.getKey().equals("minecraft:armorer") ? Products.trade("minecraft:armorer") : Products.trade(e.getKey()), p)
                  .size() >= 2, p.key() + " is made in steps");
               check(helper, (p.brought() == Items.NETHERITE_INGOT) == p.material().equals("netherite"), p.key() + ": brought " + p.brought());
               int lvl = switch (p.material()) {
                  case "gold" -> 2;
                  case "diamond" -> 4;
                  case "netherite" -> 5;
                  default -> 1;
               };
               check(helper, p.level() == lvl, p.key() + " at level " + p.level() + ", not " + lvl);
            }
         }

         Set<String> metals = e.getKey().equals("minecraft:armorer") ? Set.of("chainmail", "copper", "iron", "gold", "diamond", "netherite")
            : Set.of("stone", "copper", "iron", "gold", "diamond", "netherite");
         for (String kind : e.getValue()) {
            check(helper, found.containsKey(kind) && found.get(kind).equals(metals), e.getKey() + " makes " + kind + " in " + found.get(kind) + ", not " + metals);
         }
      }

      // dearer and slower as the material is finer; every thing of every trade has its steps
      Products.Trade tools = Products.trade("minecraft:toolsmith");
      Products.Product stone = Products.product(tools, "stone_pickaxe");
      Products.Product iron = Products.product(tools, "iron_pickaxe");
      Products.Product diamond = Products.product(tools, "diamond_pickaxe");
      check(helper, stone.price() < iron.price() && iron.price() < diamond.price(), "prices: " + stone.price() + " < " + iron.price() + " < " + diamond.price());
      check(helper, stone.ticks() < iron.ticks() && iron.ticks() < diamond.ticks(), "times: " + stone.ticks() + " < " + iron.ticks() + " < " + diamond.ticks());
      var ironSteps = com.wildminds.job.Steps.of(tools, iron).stream().map(com.wildminds.job.Steps.Step::doing).toList();
      var stoneSteps = com.wildminds.job.Steps.of(tools, stone).stream().map(com.wildminds.job.Steps.Step::doing).toList();
      var diamondSteps = com.wildminds.job.Steps.of(tools, diamond).stream().map(com.wildminds.job.Steps.Step::doing).toList();
      var netherSteps = com.wildminds.job.Steps.of(tools, Products.product(tools, "netherite_pickaxe")).stream().map(com.wildminds.job.Steps.Step::doing)
         .toList();
      var goldSteps = com.wildminds.job.Steps.of(tools, Products.product(tools, "golden_pickaxe")).stream().map(com.wildminds.job.Steps.Step::doing)
         .toList();
      check(helper, ironSteps.getFirst().equals("heating the iron") && goldSteps.getFirst().equals("heating the gold"), "metal heated as itself: "
         + ironSteps + " / " + goldSteps);
      check(helper, stoneSteps.getFirst().equals("knapping the stone") && diamondSteps.getFirst().equals("cutting the diamonds")
         && netherSteps.contains("fusing the netherite"), "each material its own way: " + stoneSteps + " / " + diamondSteps + " / " + netherSteps);
      for (Products.Trade t : Products.all().values()) {
         for (Products.Product p : t.products()) {
            check(helper, !com.wildminds.job.Steps.of(t, p).isEmpty(), t.job() + "'s " + p.key() + " has steps");
         }
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2000)
   public void anOrderAtTheCounterIsPaidMadeStepByStepAndCollected(GameTestHelper helper) {
      Arena a = new Arena(helper, 310);
      JobTests.set(helper, a, 0, -3, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      Villager smith = JobTests.worker(helper, a, VillagerProfession.WEAPONSMITH, 0, 0);
      smith.setVillagerData(smith.getVillagerData().withLevel(5));
      smith.setVillagerXp(250);
      ServerPlayer p = ChatTests.facing(helper, a, smith, 0, 3, "customer");
      p.getInventory().add(new ItemStack(Items.EMERALD, 64));
      // (no forgetting of others' offers here: the chat order test runs alongside, and its offer must stand)
      List<String> story = new ArrayList<>();
      Set<String> steps = new LinkedHashSet<>();
      Set<String> held = new LinkedHashSet<>();
      Set<Integer> told = new LinkedHashSet<>();
      int id = smith.getId();
      helper.runAfterDelay(5, () -> {
         Counter.open(p, smith);
         List<CounterNet.Open> opens = new ArrayList<>();
         for (var payload : TestPlayers.payloads(p)) {
            if (payload instanceof CounterNet.Open o) {
               opens.add(o);
            }
         }

         check(helper, opens.size() == 1, "the counter opens: " + opens.size());
         List<String> keys = opens.getFirst().offers().stream().map(CounterNet.Offer::key).toList();
         check(helper, keys.containsAll(List.of("stone_sword", "copper_sword", "iron_sword", "golden_sword", "diamond_sword", "netherite_sword", "iron_spear")),
            "it offers every sword: " + keys);
         check(helper, Counter.viewing(p, smith), "the player is at its counter");
         // a netherite sword: not without a netherite ingot
         int before = count(p, Items.EMERALD);
         Counter.commission(p, id, "netherite_sword", 1);
         check(helper, Work.of(smith).orders().isEmpty() && count(p, Items.EMERALD) == before, "no netherite ingot, no order: " + Work.of(smith).orders());
         // with one: the ingot and the emeralds taken, and a trade's experience for the smith
         p.getInventory().add(new ItemStack(Items.NETHERITE_INGOT));
         int xp = smith.getVillagerXp();
         Counter.commission(p, id, "netherite_sword", 1);
         check(helper, Work.of(smith).orders().size() == 1 && Work.of(smith).orders().getFirst().brought() == 1, "the netherite sword ordered: "
            + Work.of(smith).orders());
         check(helper, count(p, Items.NETHERITE_INGOT) == 0 && count(p, Items.EMERALD) < before, "paid: " + count(p, Items.EMERALD) + " emeralds left, "
            + count(p, Items.NETHERITE_INGOT) + " ingots");
         check(helper, smith.getVillagerXp() > xp, "the smith gains experience: " + xp + " -> " + smith.getVillagerXp());
         // called off: everything back
         Counter.cancel(p, id, 0);
         check(helper, Work.of(smith).orders().isEmpty() && count(p, Items.EMERALD) == before && count(p, Items.NETHERITE_INGOT) == 1,
            "called off, all back: " + count(p, Items.EMERALD) + " emeralds, " + count(p, Items.NETHERITE_INGOT) + " ingots");
         // an iron sword, to be made
         Counter.commission(p, id, "iron_sword", 1);
         check(helper, Work.of(smith).orders().size() == 1, "the iron sword ordered: " + Work.of(smith).orders());
         story.add("ordered");
      });
      helper.onEachTick(() -> {
         if (helper.getTick() < 10) {
            return;
         }

         String doing = Workshop.doing(smith);
         Products.Trade trade = Products.of(smith);
         Products.Product sword = Products.product(trade, "iron_sword");
         if (doing != null && doing.startsWith("Forging an iron sword") && Workshop.stage(smith, trade, sword) >= 0) {
            steps.add(Workshop.stepsOf(trade, sword).get(Workshop.stage(smith, trade, sword)).doing());
            held.add(BuiltInRegistries.ITEM.getKey(smith.getMainHandItem().getItem()).getPath());
         }

         for (var payload : TestPlayers.payloads(p)) {
            if (payload instanceof CounterNet.Live l) {
               for (CounterNet.Job j : l.jobs()) {
                  if (j.key().equals("iron_sword") && j.stage() >= 0) {
                     told.add(j.stage());
                  }
               }
            }
         }

         Work w = Work.of(smith);
         if (!story.contains("ready") && !w.orders().isEmpty() && w.orders().getFirst().ready()) {
            story.add("ready");
            // at the counter, it is collected there (not thrown)
            check(helper, count(p, Items.IRON_SWORD) == 0, "not handed over while they are at the counter");
            Counter.collect(p, id);
            check(helper, count(p, Items.IRON_SWORD) == 1 && w.orders().isEmpty(), "collected at the counter: " + count(p, Items.IRON_SWORD) + ", "
               + w.orders());
            check(helper, steps.size() >= 4 && new ArrayList<>(steps).getFirst().equals("heating the iron") && steps.contains("quenching the blade"),
               "made step by step: " + steps);
            check(helper, held.contains("iron_ingot") && held.contains("iron_sword"), "holding the iron, then the sword: " + held);
            check(helper, told.size() >= 3, "the counter told each step: " + told);
            Counter.forget();
            smith.discard();
            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(1990, () -> check(helper, false, "timed out: " + story + "; doing " + Workshop.doing(smith) + " / " + Workshop.waiting(smith)
         + "; steps " + steps + " held " + held + " told " + told + "; orders " + Work.of(smith).orders()));
   }
}
