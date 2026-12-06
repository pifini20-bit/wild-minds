package com.wildminds.test;

import com.wildminds.job.Jobs;
import com.wildminds.job.Orders;
import com.wildminds.job.Products;
import com.wildminds.job.Work;
import com.wildminds.job.Workshop;
import com.wildminds.job.Workstations;
import com.wildminds.villager.ChatTalk;
import com.wildminds.villager.Names;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Villagers' jobs: jobless villagers take up Wild Minds' own workstations (the bread oven makes a baker), and no more
 * than two of them the same trade, the rest finding other work; a weaponsmith makes an iron sword from the iron and
 * sticks in the chest by its grindstone, into the chest; a player orders one in chat, pays, and is handed it when it is
 * made; asked for arrows, a smith sends them to the fletcher; a miner washes gravel for the iron a smith's order waits
 * on and brings it, and the smith forges with it; a lumberjack fells a tree that grew (never logs someone set up),
 * plants a sapling, and brings the wood to a carpenter waiting on it; and what each is making and has been asked for is saved.
 */
public class JobTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static Holder<VillagerProfession> job(ResourceKey<VillagerProfession> key) {
      return BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(key);
   }

   static long count(List<Villager> all, ResourceKey<VillagerProfession> job) {
      return all.stream().filter(v -> v.getVillagerData().profession().is(job)).count();
   }

   /** A villager of {@code job} (kept in it: some experience), on the floor at {@code x}, {@code z}. */
   static Villager worker(GameTestHelper helper, Arena a, ResourceKey<VillagerProfession> job, double x, double z) {
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, x, z, m -> true);
      v.setVillagerData(v.getVillagerData().withProfession(job(job)).withLevel(1));
      v.setVillagerXp(1);
      v.refreshBrain(helper.getLevel());
      return v;
   }

   /**
    * {@code v} takes its workstation at {@code site} at once (before a jobless villager of another test, close by, can:
    * the tests stand closer together than villages do).
    */
   static void claim(GameTestHelper helper, Villager v, BlockPos site) {
      ServerLevel level = helper.getLevel();
      level.getPoiManager().take(h -> true, (h, p) -> p.equals(site), site, 1);
      v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE, net.minecraft.core.GlobalPos.of(level.dimension(), site));
   }

   static void set(GameTestHelper helper, Arena a, int x, int z, Block block) {
      set(helper, a, x, z, block.defaultBlockState());
   }

   static void set(GameTestHelper helper, Arena a, int x, int z, BlockState state) {
      helper.getLevel().setBlock(helper.absolutePos(new BlockPos(x, a.y + 1, z)), state, 3);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void joblessTakeUpOvensButOnlyTwoBakeTheRestFindOtherWork(GameTestHelper helper) {
      Arena a = new Arena(helper, 285);
      set(helper, a, -6, -6, Workstations.BREAD_OVEN);
      set(helper, a, 0, -6, Workstations.BREAD_OVEN);
      set(helper, a, 6, -6, Workstations.BREAD_OVEN);
      set(helper, a, 0, 6, Blocks.LECTERN);
      List<Villager> all = new java.util.ArrayList<>();
      for (int i = 0; i < 4; i++) {
         all.add(a.put(com.wildminds.folk.Folk.WILD_FOLK, -3 + 2 * i, 0, m -> true));
      }

      int[] most = {0};
      int[] settled = {0};
      java.util.Map<Villager, String> was = new java.util.HashMap<>();
      List<String> story = new java.util.ArrayList<>();
      helper.onEachTick(() -> {
         for (Villager v : all) {
            String now = v.getVillagerData().profession().getRegisteredName() + " job=" + v.getBrain().getMemory(
               net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> g.pos().toShortString()).orElse("-") + " potential="
               + v.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.POTENTIAL_JOB_SITE).map(g -> g.pos().toShortString()).orElse("-");
            if (!now.equals(was.put(v, now))) {
               story.add("t" + helper.getTick() + " " + all.indexOf(v) + ": " + now);
            }
         }

         long bakers = count(all, Workstations.BAKER);
         most[0] = (int)Math.max(most[0], bakers);
         check(helper, bakers <= 2, "never more than two bakers: " + bakers + "; " + String.join(" | ", story));
         if (bakers == 2 && count(all, VillagerProfession.LIBRARIAN) == 1) {
            if (++settled[0] == 200) {
               // the fourth: no trade free for it here (a third oven stands empty)
               Villager left = all.stream().filter(v -> v.getVillagerData().profession().is(VillagerProfession.NONE)).findFirst().orElse(null);
               check(helper, left != null, "the fourth has no trade");
               ServerLevel level = helper.getLevel();
               var oven = level.getPoiManager().getType(helper.absolutePos(new BlockPos(6, a.y + 1, -6)));
               check(helper, oven.isPresent(), "the third oven is a workstation");
               check(helper, !Jobs.mayTake(left, oven.get()), "and it may not take it up: bakers near it "
                  + Jobs.count(level, left, BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(Workstations.BAKER), oven.get().unwrapKey().orElseThrow())
                  + "; " + String.join(" | ", story));
               check(helper, Workshop.job(all.stream().filter(v -> v.getVillagerData().profession().is(Workstations.BAKER)).findFirst().orElseThrow())
                  .equals(Component.translatable("entity.wildminds.villager.baker")), "a baker is called a baker");
               all.forEach(Villager::discard);
               a.done();
               helper.succeed();
            }
         } else {
            settled[0] = 0;
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1600)
   public void aSmithMakesASwordFromWhatIsInTheChestIntoTheChest(GameTestHelper helper) {
      Arena a = new Arena(helper, 295);
      set(helper, a, 0, -3, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      set(helper, a, 1, -3, Blocks.CHEST);
      BlockPos chestAt = helper.absolutePos(new BlockPos(1, a.y + 1, -3));
      ChestBlockEntity chest = (ChestBlockEntity)helper.getLevel().getBlockEntity(chestAt);
      chest.setItem(0, new ItemStack(Items.IRON_INGOT, 2));
      chest.setItem(1, new ItemStack(Items.STICK, 1));
      Villager smith = worker(helper, a, VillagerProfession.WEAPONSMITH, 0, 1);
      // a customer at its elbow, emeralds in hand (the game would have it show its wares)
      ServerPlayer customer = TestPlayers.inLevel(helper, GameType.SURVIVAL, 1.5, a.y + 1.0, -1.5, "customer");
      customer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.EMERALD, 8));
      int[] atWork = {0, 0};
      boolean[] sawWork = {false};
      helper.runAfterDelay(1590, () -> check(helper, false, "no sword: smith at " + helper.relativePos(smith.blockPosition()) + " alive " + smith.isAlive()
         + " site " + smith.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> helper.relativePos(g.pos()).toString()).orElse("-")
         + " block " + helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(0, a.y + 1, -3))).getBlock() + " doing " + Workshop.doing(smith)
         + " / " + Workshop.waiting(smith) + " task " + Work.of(smith).task() + " making " + Work.of(smith).making() + " " + Work.of(smith).source()
         + " activity " + smith.getBrain().getActiveNonCoreActivity() + " chest " + chest.getItem(0) + " " + chest.getItem(1)));
      helper.onEachTick(() -> {
         String doing = Workshop.doing(smith);
         if (doing != null && doing.startsWith("Forging an iron sword")) {
            sawWork[0] = true;
         }

         customer.lookAt(EntityAnchorArgument.Anchor.EYES, smith.getEyePosition());
         if (Workshop.atBench(smith)) {
            atWork[0]++;
            // (the iron while it heats it, then the sword taking shape)
            atWork[1] += smith.getMainHandItem().is(Items.IRON_SWORD) || smith.getMainHandItem().is(Items.IRON_INGOT) ? 1 : 0;
         }

         boolean sword = false;
         for (int i = 0; i < chest.getContainerSize(); i++) {
            sword |= chest.getItem(i).is(Items.IRON_SWORD);
         }

         if (sword) {
            check(helper, sawWork[0], "it was seen forging it");
            int iron = 0;
            int sticks = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
               iron += chest.getItem(i).is(Items.IRON_INGOT) ? chest.getItem(i).getCount() : 0;
               sticks += chest.getItem(i).is(Items.STICK) ? chest.getItem(i).getCount() : 0;
            }

            check(helper, iron == 0 && sticks == 0, "made of what was in the chest: " + iron + " iron, " + sticks + " sticks left");
            check(helper, atWork[0] > 100 && atWork[1] >= atWork[0] * 9 / 10, "at its bench it held up the iron it worked, then the sword it was making, "
               + "not its wares: " + atWork[1] + " of " + atWork[0] + " ticks");
            String ledger = com.wildminds.job.Ledger.line(helper.getLevel(), smith).getString();
            check(helper, ledger.startsWith(Names.of(smith)) && (ledger.contains("(level 1)") || ledger.contains("(novice")), "the village ledger names it: " + ledger);
            smith.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1800)
   public void anOrderInChatIsPaidMadeAndHandedOver(GameTestHelper helper) {
      Arena a = new Arena(helper, 305);
      set(helper, a, 0, -3, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      set(helper, a, 6, 6, Blocks.FLETCHING_TABLE);
      Villager smith = worker(helper, a, VillagerProfession.WEAPONSMITH, 0, 0);
      Villager fletcher = worker(helper, a, VillagerProfession.FLETCHER, 6, 4);
      ServerPlayer p = ChatTests.facing(helper, a, smith, 0, 3, "buyer");
      p.getInventory().add(new ItemStack(Items.EMERALD, 5));
      Orders.forget();
      List<String> heard = ChatTests.answers(helper, smith, 1790);
      helper.runAfterDelay(5, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, smith.getEyePosition());
         ChatTalk.heard(p, "Can you make me an iron sword?");
      });
      helper.runAfterDelay(60, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains("emerald") && l.contains("Deal")), "it names a price: " + heard);
         ChatTalk.heard(p, "yes please");
      });
      helper.runAfterDelay(110, () -> {
         int emeralds = p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
         check(helper, emeralds == 2, "three emeralds paid: " + emeralds + " left; " + heard);
         check(helper, Work.of(smith).orders().size() == 1, "and the order taken: " + Work.of(smith).orders());
         ChatTalk.heard(p, "Could you make me some arrows?");
      });
      helper.runAfterDelay(160, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains(Names.of(fletcher))), "asked for arrows, it sends them to " + Names.of(fletcher) + ": " + heard);
         // what it is making and has been asked for, saved and read back
         var saved = smith.getAttached(Work.WORK);
         var tag = Work.Saved.CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow();
         var back = Work.Saved.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
         check(helper, back.orders().equals(saved.orders()), "its orders saved: " + back.orders());
      });
      helper.runAfterDelay(1790, () -> check(helper, false, "timed out: smith " + Workshop.doing(smith) + " / waiting " + Workshop.waiting(smith) + "; site "
         + smith.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> helper.relativePos(g.pos()).toShortString()).orElse("-")
         + " at " + helper.relativePos(smith.blockPosition()).toShortString() + ", activity " + smith.getBrain().getActiveNonCoreActivity() + "; orders "
         + Work.of(smith).orders() + "; level " + smith.getVillagerData().level() + " xp " + smith.getVillagerXp() + "; heard " + heard));
      helper.onEachTick(() -> {
         if (helper.getTick() < 170) {
            return;
         }

         // handed over: thrown to them, theirs alone to pick up (or picked up)
         boolean thrown = !helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(8.0),
            e -> e.getItem().is(Items.IRON_SWORD) && e.getOwner() == smith).isEmpty();
         boolean has = p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.IRON_SWORD), 0, p.inventoryMenu.getCraftSlots()) > 0;
         if (thrown || has) {
            check(helper, Work.of(smith).orders().isEmpty(), "the order done with");
            check(helper, heard.stream().anyMatch(l -> l.contains("ready") || l.contains("done") || l.contains("Finished")),
               "it said it was ready: " + heard);
            smith.discard();
            fletcher.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 3600)
   public void aMinerBringsIronToTheSmithWhoForgesTheOrderWithIt(GameTestHelper helper) {
      // (well away from the lumberjack's test: its lumberjack would be this village's too)
      Arena a = new Arena(helper, 205);
      set(helper, a, 0, -4, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      set(helper, a, -6, 4, Workstations.ORE_SLUICE);
      Villager smith = worker(helper, a, VillagerProfession.WEAPONSMITH, 0, -2);
      Villager miner = worker(helper, a, Workstations.MINER, -6, 2);
      Work.of(smith).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "iron_sword", 1, 0, 3, 0));
      boolean[] saw = new boolean[3];
      List<String> story = new java.util.ArrayList<>();
      String[] was = {"", ""};
      helper.onEachTick(() -> {
         String a1 = smith.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "/"
            + helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(0, a.y + 1, -4))).getBlock() + " floor "
            + helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(0, a.y, -4))).getBlock() + " at " + helper.relativePos(smith.blockPosition()).getY()
            + "/" + Workshop.waiting(smith) + "/"
            + (Workshop.doing(smith) == null ? null : Workshop.doing(smith).replaceAll(" \\(.*", "")) + "/" + Work.of(smith).supplies();
         String b1 = miner.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "/"
            + (Workshop.doing(miner) == null ? null : Workshop.doing(miner).replaceAll(" \\(.*", "")) + "/" + Work.of(miner).carry();
         if (!a1.equals(was[0])) {
            story.add("t" + helper.getTick() + " smith " + a1);
            was[0] = a1;
         }

         if (!b1.equals(was[1])) {
            story.add("t" + helper.getTick() + " miner " + b1);
            was[1] = b1;
         }
      });
      helper.runAfterDelay(3590, () -> check(helper, false, String.join(" | ", story) + " -- the order not done: smith " + Workshop.waiting(smith) + " / " + Workshop.doing(smith)
         + " " + Work.of(smith).supplies() + " making " + Work.of(smith).making() + " " + Work.of(smith).progress() + "; miner " + Workshop.doing(miner)
         + " carries " + Work.of(miner).carry() + " task " + Work.of(miner).task() + "; saw " + java.util.Arrays.toString(saw)));
      helper.onEachTick(() -> {
         String waiting = Workshop.waiting(smith);
         saw[0] |= waiting != null && waiting.equals("Waiting for iron from " + Names.of(miner));
         String doing = Workshop.doing(miner);
         saw[1] |= doing != null && doing.startsWith("Washing gravel for iron");
         saw[2] |= Work.of(smith).supplies().getOrDefault("iron", 0) >= 2;
         if (Work.of(smith).orders().getFirst().ready()) {
            check(helper, saw[0], "the smith waited for the miner's iron");
            check(helper, saw[1], "the miner washed gravel for it");
            check(helper, saw[2], "and brought it over");
            smith.discard();
            miner.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void aLumberjackFellsAGrownTreeNotABuiltOneReplantsAndSuppliesTheCarpenter(GameTestHelper helper) {
      Arena a = new Arena(helper, 275);
      ServerLevel level = helper.getLevel();
      set(helper, a, 0, -4, Workstations.CHOPPING_BLOCK);
      set(helper, a, 6, -6, Workstations.JOINERY_BENCH);
      // a tree that grew: a trunk on soil, crowned with leaves the world grew
      BlockPos grown = helper.absolutePos(new BlockPos(-6, a.y, 4));
      // and one someone built: logs on soil, under placed leaves
      BlockPos built = helper.absolutePos(new BlockPos(6, a.y, 4));
      for (BlockPos base : List.of(grown, built)) {
         level.setBlock(base, Blocks.DIRT.defaultBlockState(), 3);
         for (int y = 1; y <= 5; y++) {
            level.setBlock(base.above(y), Blocks.OAK_LOG.defaultBlockState(), 3);
         }

         for (BlockPos q : BlockPos.betweenClosed(base.offset(-2, 4, -2), base.offset(2, 6, 2))) {
            if (level.getBlockState(q).isAir()) {
               level.setBlock(q, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1)
                  .setValue(LeavesBlock.PERSISTENT, base == built), 2);
            }
         }
      }

      Villager lumberjack = worker(helper, a, Workstations.LUMBERJACK, 0, -2);
      Villager carpenter = worker(helper, a, Workstations.CARPENTER, 6, -4);
      Work.of(carpenter).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "chest", 1, 0, 1, 0));
      boolean[] saw = new boolean[2];
      helper.runAfterDelay(2390, () -> check(helper, false, "timed out: lumberjack " + Workshop.doing(lumberjack) + " at "
         + helper.relativePos(lumberjack.blockPosition()) + " carries " + Work.of(lumberjack).carry() + " task " + Work.of(lumberjack).task()
         + "; carpenter " + Workshop.doing(carpenter) + " / " + Workshop.waiting(carpenter) + " has " + Work.of(carpenter).supplies()
         + "; grown " + level.getBlockState(grown.above()) + "; saw " + saw[0] + saw[1] + "; removed " + lumberjack.getRemovalReason() + "/"
         + carpenter.getRemovalReason() + "; statuses " + com.wildminds.villager.Status.doing(level, lumberjack) + " / "
         + com.wildminds.villager.Status.doing(level, carpenter) + "; families " + com.wildminds.villager.Families.said(lumberjack) + " / "
         + com.wildminds.villager.Families.said(carpenter) + "; sites " + lumberjack.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)
         .isPresent() + "/" + carpenter.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "; activity "
         + lumberjack.getBrain().getActiveNonCoreActivity() + "; clock " + (level.getOverworldClockTime() % 24000L)));
      helper.onEachTick(() -> {
         saw[0] |= "Waiting for wood from " .concat(Names.of(lumberjack)).equals(Workshop.waiting(carpenter));
         saw[1] |= Work.of(carpenter).supplies().getOrDefault("wood", 0) >= 8;
         if (Work.of(carpenter).orders().getFirst().ready()) {
            // (where its wood came from first: waited for and brought by the lumberjack, not fetched itself)
            check(helper, saw[0], "the carpenter waited for the lumberjack's wood (it has " + Work.of(carpenter).supplies() + ", the lumberjack "
               + Workshop.doing(lumberjack) + " / task " + Work.of(lumberjack).task() + ")");
            check(helper, saw[1], "and was brought it (it has " + Work.of(carpenter).supplies() + ")");
            for (int y = 1; y <= 5; y++) {
               int column = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, grown.getX(), grown.getZ());
               check(helper, !level.getBlockState(grown.above(y)).is(Blocks.OAK_LOG), "the grown tree is felled: a log left at " + y + " (column top "
                  + column + ", tree base " + grown.getY() + ", found now " + com.wildminds.job.Lumber.find(level, helper.absolutePos(new BlockPos(0, a.y + 1, -4)))
                  + ", lumberjack's last " + Workshop.doing(lumberjack) + ")");
               check(helper, level.getBlockState(built.above(y)).is(Blocks.OAK_LOG), "the built one stands: no log at " + y);
            }

            check(helper, level.getBlockState(grown.above()).is(Blocks.OAK_SAPLING), "a sapling planted where it stood: "
               + level.getBlockState(grown.above()));
            lumberjack.discard();
            carpenter.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void aFarmerBringsItsHarvestToTheBakerWhoBakesTheOrderWithIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 135);
      set(helper, a, 0, -6, Workstations.BREAD_OVEN);
      set(helper, a, -6, 6, Blocks.COMPOSTER);
      Villager baker = worker(helper, a, Workstations.BAKER, 0, -4);
      Villager farmer = worker(helper, a, VillagerProfession.FARMER, -6, 4);
      farmer.getInventory().addItem(new ItemStack(Items.WHEAT, 24));
      Work.of(baker).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "bread", 1, 0, 1, 0));
      boolean[] saw = new boolean[2];
      helper.onEachTick(() -> {
         saw[1] |= Work.of(baker).supplies().getOrDefault("grain", 0) >= 9;
         if (Work.of(baker).orders().getFirst().ready()) {
            // (it may have waited for it, or had it before it looked)
            int left = farmer.getInventory().countItem(Items.WHEAT);
            check(helper, left <= 6, "the farmer took its harvest from its stores (keeping a little): " + left + " wheat left");
            check(helper, saw[1], "and brought it to the baker");
            baker.discard();
            farmer.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void aShepherdShearsItsSheepAndBringsTheWoolToTheLeatherworker(GameTestHelper helper) {
      Arena a = new Arena(helper, 155);
      set(helper, a, -6, -6, Blocks.LOOM);
      set(helper, a, 6, -6, Blocks.CAULDRON);
      Villager shepherd = worker(helper, a, VillagerProfession.SHEPHERD, -6, -4);
      Villager leatherworker = worker(helper, a, VillagerProfession.LEATHERWORKER, 6, -4);
      leatherworker.setVillagerData(leatherworker.getVillagerData().withLevel(2));
      List<net.minecraft.world.entity.animal.sheep.Sheep> flock = new java.util.ArrayList<>();
      for (int i = 0; i < 2; i++) {
         flock.add(a.put(EntityTypes.SHEEP, -3 + 2 * i, 3, m -> true));
      }

      Work.of(leatherworker).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "bundle", 1, 0, 2, 0));
      boolean[] saw = new boolean[2];
      helper.runAfterDelay(2390, () -> check(helper, false, "timed out: shepherd " + Workshop.doing(shepherd) + " at "
         + helper.relativePos(shepherd.blockPosition()) + " carries " + Work.of(shepherd).carry() + " task " + Work.of(shepherd).task() + " site "
         + shepherd.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "; leatherworker "
         + Workshop.doing(leatherworker) + " / " + Workshop.waiting(leatherworker) + " has " + Work.of(leatherworker).supplies() + " site "
         + leatherworker.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "; sheep "
         + flock.stream().map(sh -> helper.relativePos(sh.blockPosition()).toShortString() + (sh.isSheared() ? " shorn" : "")).toList()));
      helper.onEachTick(() -> {
         saw[0] |= flock.stream().anyMatch(net.minecraft.world.entity.animal.sheep.Sheep::isSheared);
         saw[1] |= Work.of(leatherworker).supplies().getOrDefault("wool", 0) >= 1;
         if (Work.of(leatherworker).orders().getFirst().ready()) {
            check(helper, saw[0], "the shepherd sheared a sheep");
            check(helper, saw[1], "and brought the leatherworker its wool");
            shepherd.discard();
            leatherworker.discard();
            flock.forEach(net.minecraft.world.entity.animal.sheep.Sheep::discard);
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 3600)
   public void aMinerDigsOreLyingOpenAndTheSmithForgesWithIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 125);
      ServerLevel level = helper.getLevel();
      set(helper, a, 0, -6, Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR));
      set(helper, a, -6, -6, Workstations.ORE_SLUICE);
      // a face of rock with iron in it, open to the arena
      BlockPos face = helper.absolutePos(new BlockPos(6, a.y + 1, 6));
      for (BlockPos p : BlockPos.betweenClosed(face.offset(0, 0, -1), face.offset(2, 2, 1))) {
         level.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
      }

      level.setBlock(face, Blocks.IRON_ORE.defaultBlockState(), 2);
      level.setBlock(face.above(), Blocks.IRON_ORE.defaultBlockState(), 2);
      Villager smith = worker(helper, a, VillagerProfession.WEAPONSMITH, 0, -4);
      Villager miner = worker(helper, a, Workstations.MINER, -6, -4);
      Work.of(smith).orders().add(new Work.Order(java.util.UUID.randomUUID(), "tester", "iron_sword", 1, 0, 3, 0));
      boolean[] saw = new boolean[1];
      helper.runAfterDelay(3590, () -> check(helper, false, "timed out: miner " + Workshop.doing(miner) + " at " + helper.relativePos(miner.blockPosition())
         + " carries " + Work.of(miner).carry() + " task " + Work.of(miner).task() + " site " + miner.getBrain().getMemory(
            net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent() + "; smith " + Workshop.doing(smith) + " / " + Workshop.waiting(smith)
         + " has " + Work.of(smith).supplies() + " site " + smith.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).isPresent()
         + " ore " + level.getBlockState(face) + "; saw " + saw[0] + "; removed " + smith.getRemovalReason() + "/" + miner.getRemovalReason()));
      helper.onEachTick(() -> {
         String doing = Workshop.doing(miner);
         saw[0] |= doing != null && doing.equals("Mining iron");
         if (Work.of(smith).orders().getFirst().ready()) {
            check(helper, saw[0], "the miner went out mining iron");
            check(helper, !level.getBlockState(face).is(Blocks.IRON_ORE) && !level.getBlockState(face.above()).is(Blocks.IRON_ORE),
               "and dug the ore out of the rock");
            check(helper, level.getBlockState(face.east()).is(Blocks.STONE), "leaving the rock about it");
            for (BlockPos p : BlockPos.betweenClosed(face.offset(0, 0, -1), face.offset(2, 2, 1))) {
               level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }

            smith.discard();
            miner.discard();
            a.done();
            helper.succeed();
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void anArmourerWithoutAnAnvilOrWaterBuildsThemInItsVillage(GameTestHelper helper) {
      Arena a = new Arena(helper, 322);
      ServerLevel level = helper.getLevel();
      // (its workstation, a blast furnace, is its fire too)
      set(helper, a, 0, -3, Blocks.BLAST_FURNACE);
      // a village: its bell; and a wall behind the workstation
      set(helper, a, 7, 7, Blocks.BELL);
      for (int x = -4; x <= 4; x++) {
         set(helper, a, x, -6, Blocks.COBBLESTONE);
      }

      Villager smith = worker(helper, a, VillagerProfession.ARMORER, 0, 0);
      claim(helper, smith, helper.absolutePos(new BlockPos(0, a.y + 1, -3)));
      Work.of(smith).supplies().put("iron", 20);
      Work.of(smith).supplies().put("stone", 20);
      BlockPos site = helper.absolutePos(new BlockPos(0, a.y + 1, -3));
      helper.onEachTick(() -> {
         boolean fire = true;
         boolean anvil = false;
         boolean water = false;
         for (BlockPos p : BlockPos.betweenClosed(site.offset(-6, -2, -6), site.offset(6, 2, 6))) {
            BlockState s = level.getBlockState(p);
            fire &= !s.is(Blocks.FURNACE);
            anvil |= s.is(net.minecraft.tags.BlockTags.ANVIL);
            water |= s.is(Blocks.WATER_CAULDRON);
         }

         if (fire && anvil && water) {
            var left = Work.of(smith).supplies();
            check(helper, left.getOrDefault("iron", 0) <= 10 && left.getOrDefault("stone", 0) == 20, "built from its iron (no furnace: its own will do): "
               + left);
            check(helper, com.wildminds.job.Steps.missing(level, smith, site, com.wildminds.job.Products.of(smith)).isEmpty(), "its workshop wants nothing more");
            smith.discard();
            for (BlockPos p : BlockPos.betweenClosed(site.offset(-6, -1, -6), site.offset(6, 2, 6))) {
               level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }

            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(2390, () -> check(helper, false, "timed out: " + Workshop.doing(smith) + " / " + Workshop.waiting(smith) + " has "
         + Work.of(smith).supplies() + "; missing " + com.wildminds.job.Steps.missing(level, smith, site, com.wildminds.job.Products.of(smith))
         + "; status " + com.wildminds.villager.Status.doing(level, smith) + ", job " + smith.getVillagerData().profession().unwrapKey().orElse(null)
         + ", site " + smith.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE).map(g -> helper.relativePos(g.pos())).orElse(null)
         + ", at " + helper.relativePos(smith.blockPosition()) + ", market " + com.wildminds.village.Market.selling(smith) + ", task " + Work.of(smith).task()
         + ", stock " + Work.of(smith).stock() + ", activity " + smith.getBrain().getActiveNonCoreActivity()));
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void childrenWatchTheWorkersAndNovicesLearnFromAMaster(GameTestHelper helper) {
      Arena a = new Arena(helper, 326);
      ServerLevel level = helper.getLevel();
      set(helper, a, -4, -3, Blocks.SMITHING_TABLE);
      set(helper, a, 4, -3, Blocks.SMITHING_TABLE);
      // a master toolsmith and a novice, both at work (with iron and wood to work)
      Villager master = worker(helper, a, VillagerProfession.TOOLSMITH, -4, -1);
      master.setVillagerData(master.getVillagerData().withLevel(5));
      master.setVillagerXp(250);
      Villager novice = worker(helper, a, VillagerProfession.TOOLSMITH, 4, -1);
      novice.setVillagerXp(9);
      claim(helper, master, helper.absolutePos(new BlockPos(-4, a.y + 1, -3)));
      claim(helper, novice, helper.absolutePos(new BlockPos(4, a.y + 1, -3)));
      for (Villager v : List.of(master, novice)) {
         Work.of(v).supplies().put("iron", 40);
         Work.of(v).supplies().put("wood", 40);
         Work.of(v).supplies().put("stone", 40);
      }

      // a child about the place
      Villager child = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 3, m -> true);
      child.setAge(-24000);
      // and a young villager grown, who watched a weaponsmith long enough as a child, taking up the trade
      Villager grown = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 6, m -> true);
      grown.setAttached(com.wildminds.job.Apprentices.LEARNED, new com.wildminds.job.Apprentices.Learned(
         java.util.Map.of("minecraft:weaponsmith", com.wildminds.job.Apprentices.JOURNEYMAN + 100), java.util.Map.of("minecraft:weaponsmith", "Hester")));
      boolean[] seen = new boolean[3];
      helper.runAfterDelay(5, () -> {
         grown.setVillagerData(grown.getVillagerData().withProfession(job(VillagerProfession.WEAPONSMITH)).withLevel(1));
         // (kept in it: a villager with no experience and no workstation goes back to having no trade)
         grown.setVillagerXp(1);
      });
      helper.onEachTick(() -> {
         // the child: watching someone at work, learning their trade
         seen[0] |= com.wildminds.job.Apprentices.mentor(child) != null
            && com.wildminds.job.Apprentices.watched(child, "minecraft:toolsmith") > 0;
         // the grown child: an apprentice straight away (the game's own rise), not a novice, with an apprentice's trades, and
         // knowing as much as a journeyman (one tomorrow: a level a day)
         seen[1] |= grown.getVillagerData().level() == 2 && grown.getVillagerXp() >= 70 && !grown.hasAttached(com.wildminds.job.Apprentices.LEARNED);
         // the novice: up a level from working by the master
         seen[2] |= novice.getVillagerData().level() == 2;
         if (seen[0] && seen[1] && seen[2]) {
            check(helper, grown.getOffers().size() > 2, "with an apprentice's trades: " + grown.getOffers().size());
            for (Villager v : List.of(master, novice, child, grown)) {
               v.discard();
            }

            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(2390, () -> check(helper, false, "timed out: child watching " + com.wildminds.job.Apprentices.mentor(child) + " learned "
         + com.wildminds.job.Apprentices.watched(child, "minecraft:toolsmith") + "; grown " + grown.getVillagerData().level() + " xp " + grown.getVillagerXp() + " "
         + grown.hasAttached(com.wildminds.job.Apprentices.LEARNED) + "; novice " + novice.getVillagerData().level() + " xp " + novice.getVillagerXp()
         + " at bench " + Workshop.atBench(novice) + "/" + Workshop.atBench(master) + " (" + Workshop.doing(novice) + " / " + Workshop.doing(master) + ")"));
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1600)
   public void onMarketDayTheBakerSellsAtAStallAndATraderBuys(GameTestHelper helper) {
      Arena a = new Arena(helper, 314);
      ServerLevel level = helper.getLevel();
      set(helper, a, 0, 0, Blocks.BELL);
      set(helper, a, 7, -7, Workstations.BREAD_OVEN);
      BlockPos bell = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      Villager baker = worker(helper, a, Workstations.BAKER, 7, -5);
      // (cakes enough that the trader, buying, has not had them all by the time the baker is at its stall)
      Work.of(baker).stock().put("cake", 8);
      ServerPlayer p = ChatTests.facing(helper, a, baker, -6, 6, "shopper");
      var cake = Products.product(Products.of(baker), "cake");
      int usual = com.wildminds.job.Orders.price(baker, p, cake, 1);
      var trader = net.minecraft.world.entity.EntityTypes.WANDERING_TRADER.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      trader.snapTo(bell.getX() - 8.5, bell.getY(), bell.getZ() + 8.5, 0.0F, 0.0F);
      level.addFreshEntity(trader);
      com.wildminds.village.Market.FORCED.add(bell);
      boolean[] seen = new boolean[3];
      helper.onEachTick(() -> {
         if (com.wildminds.village.Market.selling(baker) && baker.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(bell)) < 7.5
            && String.valueOf(com.wildminds.village.Market.doing(baker)).startsWith("Selling")) {
            if (!seen[0]) {
               seen[0] = true;
               int market = com.wildminds.job.Orders.price(baker, p, cake, 1);
               check(helper, market < usual, "a quarter off on market day: " + market + " (usually " + usual + "); shelf " + Work.of(baker).stock() + ", regard "
                  + com.wildminds.villager.Greet.regard(baker, p) + ", level " + baker.getVillagerData().level());
               check(helper, com.wildminds.villager.Status.doing(level, baker).startsWith("Selling cakes"), "its status: "
                  + com.wildminds.villager.Status.doing(level, baker));
            }
         }

         seen[1] |= com.wildminds.village.Market.bought(trader) > 0;
         seen[2] |= Work.of(baker).stock().getOrDefault("cake", 0) < 8;
         if (seen[0] && seen[1] && seen[2]) {
            com.wildminds.village.Market.FORCED.remove(bell);
            trader.discard();
            baker.discard();
            a.done();
            helper.succeed();
         }
      });
      helper.runAfterDelay(1590, () -> {
         com.wildminds.village.Market.FORCED.remove(bell);
         check(helper, false, "timed out: selling " + com.wildminds.village.Market.selling(baker) + " " + com.wildminds.village.Market.doing(baker) + " at "
            + baker.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(bell)) + " from the bell; trader " + com.wildminds.village.Market.doing(trader)
            + " bought " + com.wildminds.village.Market.bought(trader) + " (alive " + trader.isAlive() + " removed " + trader.getRemovalReason() + " at "
            + trader.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(bell)) + "); stock " + Work.of(baker).stock());
      });
   }

   @GameTest(environment = "wildminds-test:day")
   public void everyNewTradeOffersItsTradesAtEveryLevel(GameTestHelper helper) {
      for (var job : List.of(Workstations.BAKER, Workstations.CARPENTER, Workstations.BEEKEEPER, Workstations.MINER, Workstations.LUMBERJACK)) {
         for (int lvl = 1; lvl <= 5; lvl++) {
            Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            v.setVillagerData(v.getVillagerData().withProfession(job(job)).withLevel(lvl));
            int n;
            try {
               n = v.getOffers().size();
            } catch (RuntimeException e) {
               throw new AssertionError(job.identifier() + " at level " + lvl + ": " + e, e);
            }

            check(helper, n > 0, job.identifier() + " at level " + lvl + " offers trades: " + n);
            for (var offer : v.getOffers()) {
               // (an empty thing in a trade cannot be sent to a player's game: it would drop them from the world)
               check(helper, !offer.getResult().isEmpty() && !offer.getCostA().isEmpty(), job.identifier() + " at level " + lvl
                  + ": a trade with nothing in it: " + offer.getCostA() + " -> " + offer.getResult());
            }
            v.discard();
         }
      }

      // a trade with nothing in it (as one already kept by a villager in an older world) is dropped, never shown
      Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
      v.setVillagerData(v.getVillagerData().withProfession(job(Workstations.BAKER)).withLevel(1));
      int before = v.getOffers().size();
      v.getOffers().add(new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 5),
         ItemStack.EMPTY, 12, 30, 0.05F));
      check(helper, v.getOffers().size() == before, "an empty trade is dropped: " + v.getOffers().size() + " trades, " + before + " before");
      v.discard();
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day")
   public void ordersAreReadFromWhatIsSaid(GameTestHelper helper) {
      var smith = Products.trade("minecraft:weaponsmith");
      var fletcher = Products.trade("minecraft:fletcher");
      var named = Products.named(" can you make me an iron pickaxe ", smith);
      check(helper, !named.isEmpty() && named.getFirst().product().key().equals("iron_pickaxe"), "an iron pickaxe: " + named);
      named = Products.named(" i need 16 arrows ", smith);
      check(helper, !named.isEmpty() && named.getFirst().trade() == fletcher, "arrows are the fletcher's: " + named);
      check(helper, Products.named(" how much for a sword ", smith).getFirst().product().key().equals("iron_sword"), "a sword: an iron one");
      check(helper, Products.named(" a cake please ", smith).getFirst().trade() == Products.trade("wildminds:baker"), "a cake: the baker's");
      check(helper, Products.trade("minecraft:fletcher").products().getFirst().some(2).equals("16 arrows"), "two makings of arrows are 16");
      check(helper, Products.product(Products.trade("minecraft:armorer"), "iron_boots").some(1).equals("a pair of iron boots"), "a pair of iron boots");
      check(helper, Products.named(" a diamond pickaxe please ", smith).getFirst().product().key().equals("diamond_pickaxe"), "a diamond pickaxe");
      check(helper, Products.named(" some copper leggings ", smith).getFirst().product().key().equals("copper_leggings"), "copper leggings");
      helper.succeed();
   }
}
