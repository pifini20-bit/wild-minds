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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Villagers' jobs: jobless villagers take up Wild Minds' own workstations (the bread oven makes a baker), and no more
 * than two of them the same trade, the rest finding other work; a weaponsmith makes an iron sword from the iron and
 * sticks in the chest by its grindstone, into the chest; a player orders one in chat, pays, and is handed it when it is
 * made; asked for arrows, a smith sends them to the fletcher; and what each is making and has been asked for is saved.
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
      Villager v = a.put(EntityTypes.VILLAGER, x, z, m -> true);
      v.setVillagerData(v.getVillagerData().withProfession(job(job)).withLevel(1));
      v.setVillagerXp(1);
      v.refreshBrain(helper.getLevel());
      return v;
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
         all.add(a.put(EntityTypes.VILLAGER, -3 + 2 * i, 0, m -> true));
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
      boolean[] sawWork = {false};
      helper.onEachTick(() -> {
         String doing = Workshop.doing(smith);
         if (doing != null && doing.startsWith("Forging an iron sword")) {
            sawWork[0] = true;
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
      check(helper, Products.trade("minecraft:armorer").products().get(1).some(1).equals("a pair of iron boots"), "a pair of iron boots");
      helper.succeed();
   }
}
