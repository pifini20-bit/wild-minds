package com.wildminds.test;

import com.wildminds.smithing.Grade;
import com.wildminds.smithing.Material;
import com.wildminds.smithing.Part;
import com.wildminds.smithing.PartItem;
import com.wildminds.smithing.Smithing;
import com.wildminds.smithing.Smithy;
import com.wildminds.smithing.SmithyBlock;
import com.wildminds.smithing.ToolData;
import com.wildminds.smithing.ToolType;
import com.wildminds.smithing.Tools;
import com.wildminds.smithing.Tongs;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Smithing: a smeltery melts copper and gold, alloys them into rose gold, and pours it through a faucet into an ingot
 * cast; a tool station puts parts together into a pickaxe that mines as its head's metal, and a diamond makes it mine
 * as diamond; and a piece of iron is forged by hand: heated at a smith's forge (its bellows worked), struck into a pick
 * head on a smithing anvil, quenched in a cauldron of water and polished at a grindstone.
 */
public class SmithingTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** {@code p} uses the block at {@code pos} with {@code stack} in hand (crouching, or not), as a player would. */
   public static void use(ServerPlayer p, BlockPos pos, ItemStack stack, boolean crouch) {
      p.setItemInHand(InteractionHand.MAIN_HAND, stack);
      p.setShiftKeyDown(crouch);
      p.gameMode.useItemOn(p, p.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
      p.setShiftKeyDown(false);
   }

   static void put(ServerLevel level, BlockPos at, BlockState s) {
      level.setBlock(at, s, 3);
   }

   public static BlockState smithy(Smithy k, Direction facing) {
      return Smithing.block(k).defaultBlockState().setValue(SmithyBlock.FACING, facing);
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 1600)
   public void aSmelteryMeltsAlloysAndCastsAnIngot(GameTestHelper helper) {
      Arena a = new Arena(helper, 300);
      ServerLevel level = helper.getLevel();
      BlockPos c = helper.absolutePos(new BlockPos(0, a.y + 1, 0));
      // a seared floor 3 by 3, walls round a hollow one high: the controller facing south, a tank west, a drain east
      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            put(level, c.offset(x, 0, z), Smithing.SEARED_BRICKS.defaultBlockState());
         }
      }

      for (int i = -1; i <= 1; i++) {
         put(level, c.offset(i, 1, -2), Smithing.SEARED_BRICKS.defaultBlockState());
         put(level, c.offset(i, 1, 2), Smithing.SEARED_BRICKS.defaultBlockState());
         put(level, c.offset(-2, 1, i), Smithing.SEARED_BRICKS.defaultBlockState());
         put(level, c.offset(2, 1, i), Smithing.SEARED_BRICKS.defaultBlockState());
      }

      BlockPos controller = c.offset(0, 1, 2);
      BlockPos tank = c.offset(-2, 1, 0);
      BlockPos drain = c.offset(2, 1, 0);
      BlockPos faucet = c.offset(3, 1, 0);
      BlockPos table = c.offset(3, 0, 0);
      put(level, controller, smithy(Smithy.CONTROLLER, Direction.SOUTH));
      put(level, tank, smithy(Smithy.TANK, Direction.WEST));
      put(level, drain, smithy(Smithy.DRAIN, Direction.EAST));
      put(level, faucet, smithy(Smithy.FAUCET, Direction.EAST));
      put(level, table, smithy(Smithy.CASTING_TABLE, Direction.EAST));
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, a.y + 1.0, 4.5, "smith");
      helper.runAfterDelay(5, () -> {
         use(p, tank, new ItemStack(Items.LAVA_BUCKET), false);
         check(helper, p.getMainHandItem().is(Items.BUCKET), "the lava poured into the tank: " + p.getMainHandItem());
         use(p, controller, new ItemStack(Items.COPPER_INGOT, 2), false);
         use(p, controller, new ItemStack(Items.GOLD_INGOT, 2), false);
         check(helper, p.getMainHandItem().isEmpty(), "the gold went in to melt");
      });
      boolean[] poured = {false};
      helper.onEachTick(() -> {
         if (helper.getTick() < 10) {
            return;
         }

         var s = level.getBlockEntity(controller);
         check(helper, level.getBlockState(controller).getBlock() == Smithing.block(Smithy.CONTROLLER), "the controller stands");
         if (!poured[0] && s != null && s.saveCustomOnly(level.registryAccess()).toString().contains("rose_gold")) {
            poured[0] = true;
            use(p, table, new ItemStack(Smithing.cast("ingot")), false);
            use(p, faucet, ItemStack.EMPTY, false);
         }

         if (poured[0]) {
            var t = level.getBlockEntity(table);
            String saved = t == null ? "" : t.saveCustomOnly(level.registryAccess()).toString();
            if (saved.contains("rose_gold_ingot") && saved.contains("output")) {
               use(p, table, ItemStack.EMPTY, false);
               boolean got = false;
               for (ItemStack i : p.getInventory().getNonEquipmentItems()) {
                  got |= i.is(Smithing.ingot(Material.ROSE_GOLD));
               }

               if (got) {
                  a.done();
                  helper.succeed();
               }
            }
         }
      });
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void aToolStationPutsTogetherAPickaxeThatMinesAsItsHead(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      var reg = level.registryAccess();
      // parts laid in the station's slots, in any order
      var o = com.wildminds.smithing.ToolStationMenu.make(List.of(PartItem.of(Part.TOOL_BINDING, Material.FLINT), PartItem.of(Part.PICK_HEAD,
         Material.IRON), PartItem.of(Part.TOOL_HANDLE, Material.WOOD), ItemStack.EMPTY, ItemStack.EMPTY), false, "smith", reg);
      ItemStack pick = o.made();
      check(helper, pick.getItem() == Smithing.tool(ToolType.PICKAXE), "a pickaxe was put together: " + o.why());
      check(helper, pick.getHoverName().getString().equals("Iron Pickaxe"), "named for its head: " + pick.getHoverName().getString());
      ToolData d = Tools.data(pick);
      check(helper, d != null && d.material(0) == Material.IRON && d.material(1) == Material.WOOD && d.material(2) == Material.FLINT,
         "its materials in its parts' order: " + (d == null ? null : d.materials()));
      check(helper, d.has(com.wildminds.smithing.Trait.MAGNETIC) && d.has(com.wildminds.smithing.Trait.JAGGED), "its parts' traits: " + d.traits());
      BlockState iron = Blocks.IRON_ORE.defaultBlockState();
      BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
      check(helper, pick.isCorrectToolForDrops(iron) && !pick.isCorrectToolForDrops(obsidian), "it mines as iron does");
      check(helper, pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) > 4.0F, "it digs stone quickly: "
         + pick.getDestroySpeed(Blocks.STONE.defaultBlockState()));
      // a diamond: it mines as diamond
      var better = com.wildminds.smithing.ToolStationMenu.make(List.of(pick, new ItemStack(Items.DIAMOND), ItemStack.EMPTY, ItemStack.EMPTY,
         ItemStack.EMPTY), false, "smith", reg).made();
      check(helper, better.isCorrectToolForDrops(obsidian), "with a diamond it mines obsidian");
      check(helper, better.getMaxDamage() > 500, "and lasts longer: " + better.getMaxDamage());
      // a broad tool takes a tool forge
      List<ItemStack> sledge = List.of(PartItem.of(Part.HAMMER_HEAD, Material.STEEL), PartItem.of(Part.TOUGH_HANDLE, Material.WOOD),
         PartItem.of(Part.LARGE_PLATE, Material.IRON), PartItem.of(Part.LARGE_PLATE, Material.IRON), ItemStack.EMPTY);
      check(helper, com.wildminds.smithing.ToolStationMenu.make(sledge, false, "smith", reg).made().isEmpty(), "no sledge hammer at a station");
      ItemStack hammer = com.wildminds.smithing.ToolStationMenu.make(sledge, true, "smith", reg).made();
      check(helper, hammer.getItem() == Smithing.tool(ToolType.SLEDGE_HAMMER), "a sledge hammer at a tool forge");
      // a mattock mines dirt and wood both
      ItemStack mattock = Tools.make(ToolType.MATTOCK, List.of(Material.IRON, Material.WOOD, Material.IRON), reg);
      check(helper, mattock.isCorrectToolForDrops(Blocks.DIRT.defaultBlockState()) && mattock.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) > 2.0F,
         "a mattock digs and chops");
      // broken: its model shows it without its head; mended with its head's material
      ToolData worn = Tools.data(pick).withBroken(true);
      pick.set(Smithing.TOOL_DATA, worn);
      Tools.rebuild(pick, reg);
      check(helper, !pick.isCorrectToolForDrops(iron), "a broken pickaxe mines nothing");
      var mended = com.wildminds.smithing.ToolStationMenu.make(List.of(pick, new ItemStack(Items.IRON_INGOT, 4), ItemStack.EMPTY, ItemStack.EMPTY,
         ItemStack.EMPTY), false, "smith", reg).made();
      check(helper, !mended.isEmpty() && !Tools.data(mended).broken() && mended.isCorrectToolForDrops(iron), "mended with iron, it works again");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void overTwoHundredItemsAndOtherModsMetalsMeltAndCast(GameTestHelper helper) {
      int n = Smithing.items().size();
      StringBuilder ids = new StringBuilder();
      for (var item : Smithing.items()) {
         ids.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath()).append(' ');
      }

      com.wildminds.WildMinds.LOGGER.info("ITEMS {} {}", n, ids);
      check(helper, n >= 200, "at least two hundred items: " + n);
      for (var item : Smithing.items()) {
         check(helper, item.getDescriptionId() != null, "every item has a name");
      }

      // another mod's tin (the test pack calls echo shards tin ingots, and sculk tin ore)
      check(helper, Material.TIN.available() && !Material.SILVER.available(), "tin is to be had, silver not");
      var ingot = com.wildminds.smithing.Molten.melt(new ItemStack(Items.ECHO_SHARD));
      check(helper, ingot != null && ingot.into() == com.wildminds.smithing.Molten.TIN && ingot.mb() == 90, "a tin ingot melts into 90 mB of tin: "
         + ingot);
      var ore = com.wildminds.smithing.Molten.melt(new ItemStack(Items.SCULK));
      check(helper, ore != null && ore.into() == com.wildminds.smithing.Molten.TIN && ore.mb() == 180, "tin ore melts into two ingots' worth");
      check(helper, com.wildminds.smithing.Molten.TIN.ingot() == Items.ECHO_SHARD, "molten tin casts into the mod's tin ingot");
      check(helper, Material.repairing(new ItemStack(Items.ECHO_SHARD)) == Material.TIN, "and mends tin tools");
      // the game's own and the alloys melt and cast too
      check(helper, com.wildminds.smithing.Molten.melt(new ItemStack(Items.RAW_IRON)).mb() == 135, "raw iron melts to half as much again");
      check(helper, com.wildminds.smithing.Molten.STEEL.block() == Smithing.storage(Material.STEEL), "steel casts into its block");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void plateArmourAndTheNewToolsAreMadeAtTheStation(GameTestHelper helper) {
      var reg = helper.getLevel().registryAccess();
      ItemStack chest = com.wildminds.smithing.ToolStationMenu.make(List.of(PartItem.of(Part.MAILLE, Material.IRON),
         PartItem.of(Part.CHESTPLATE_PLATING, Material.COBALT), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY), false, "smith", reg).made();
      check(helper, chest.getItem() == Smithing.tool(ToolType.CHESTPLATE), "a plate chestplate");
      var eq = chest.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
      check(helper, eq != null && eq.slot() == net.minecraft.world.entity.EquipmentSlot.CHEST, "worn on the chest");
      double[] armor = {0};
      chest.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
         net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).forEach(net.minecraft.world.entity.EquipmentSlot.CHEST, (a, m) -> {
            if (a.equals(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) {
               armor[0] += m.amount();
            }
         });
      check(helper, armor[0] >= 4.0, "it protects: " + armor[0]);
      ItemStack pan = com.wildminds.smithing.ToolStationMenu.make(List.of(PartItem.of(Part.PAN, Material.IRON), PartItem.of(Part.TOOL_HANDLE,
         Material.WOOD), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY), false, "smith", reg).made();
      check(helper, pan.getItem() == Smithing.tool(ToolType.FRYING_PAN), "a frying pan");
      ItemStack katana = com.wildminds.smithing.ToolStationMenu.make(List.of(PartItem.of(Part.BROAD_BLADE, Material.STEEL),
         PartItem.of(Part.TOUGH_HANDLE, Material.WOOD), PartItem.of(Part.WIDE_GUARD, Material.GOLD), PartItem.of(Part.TOUGH_BINDING, Material.BONE),
         ItemStack.EMPTY), true, "smith", reg).made();
      check(helper, katana.getItem() == Smithing.tool(ToolType.KATANA), "a katana at the tool forge");
      ItemStack blaze = Tools.make(ToolType.PICKAXE, List.of(Material.BLAZE, Material.WOOD, Material.CACTUS), reg);
      ToolData d = Tools.data(blaze);
      check(helper, d.has(com.wildminds.smithing.Trait.AUTOSMELT) && d.has(com.wildminds.smithing.Trait.PRICKLY), "new materials' traits");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 200)
   public void aPartBuilderMakesAPartFromAPatternAndPlanks(GameTestHelper helper) {
      Object[] made = com.wildminds.smithing.PartBuilderMenu.make(new ItemStack(Smithing.BLANK_PATTERN), new ItemStack(Items.OAK_PLANKS, 5),
         Part.PICK_HEAD, "smith");
      ItemStack head = (ItemStack)made[0];
      check(helper, head.getItem() == Smithing.part(Part.PICK_HEAD) && PartItem.material(head) == Material.WOOD, "a wooden pick head");
      check(helper, ((ItemStack)com.wildminds.smithing.PartBuilderMenu.make(ItemStack.EMPTY, new ItemStack(Items.OAK_PLANKS, 5), Part.PICK_HEAD,
         "smith")[0]).isEmpty(), "none without a pattern");
      check(helper, ((ItemStack)com.wildminds.smithing.PartBuilderMenu.make(new ItemStack(Smithing.BLANK_PATTERN), new ItemStack(Items.OAK_PLANKS, 1),
         Part.PICK_HEAD, "smith")[0]).isEmpty(), "none without enough planks");
      check(helper, ((ItemStack)com.wildminds.smithing.PartBuilderMenu.make(new ItemStack(Smithing.BLANK_PATTERN), new ItemStack(Items.IRON_INGOT, 5),
         Part.PICK_HEAD, "smith")[0]).isEmpty(), "metal is cast, not built");
      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:work", maxTicks = 2400)
   public void anIronPickHeadIsForgedByHandQuenchedAndPolished(GameTestHelper helper) {
      Arena a = new Arena(helper, 310);
      ServerLevel level = helper.getLevel();
      BlockPos forge = helper.absolutePos(new BlockPos(-1, a.y + 1, 0));
      BlockPos anvil = helper.absolutePos(new BlockPos(1, a.y + 1, 0));
      BlockPos water = helper.absolutePos(new BlockPos(0, a.y + 1, -2));
      BlockPos wheel = helper.absolutePos(new BlockPos(0, a.y + 1, 2));
      put(level, forge, smithy(Smithy.FORGE, Direction.SOUTH));
      put(level, anvil, smithy(Smithy.ANVIL, Direction.SOUTH));
      put(level, water, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
      put(level, wheel, Blocks.GRINDSTONE.defaultBlockState());
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, a.y + 1.0, 0.5, "smith");
      ItemStack tongs = new ItemStack(Smithing.IRON_TONGS);
      ItemStack hammer = new ItemStack(BuiltInRegistriesHelper.item("wildminds:iron_smithing_hammer"));
      int[] stage = {0};
      long[] at = {0};
      helper.onEachTick(() -> {
         long t = helper.getTick();
         switch (stage[0]) {
            case 0 -> {
               // fuel, three ingots, and the bellows
               use(p, forge, new ItemStack(Items.COAL, 4), false);
               use(p, forge, new ItemStack(Items.IRON_INGOT), false);
               use(p, forge, new ItemStack(Items.IRON_INGOT), false);
               stage[0] = 1;
            }
            case 1 -> {
               if (t % 20 == 0) {
                  use(p, forge, ItemStack.EMPTY, true);
               }

               if (t > 200) {
                  use(p, forge, tongs, false);
                  Tongs.piece(tongs);
                  check(helper, Tongs.piece(tongs) != null && Tongs.piece(tongs).units() == 2, "two ingots of iron, hot, in the tongs");
                  check(helper, Tongs.piece(tongs).heatNow(level.getGameTime()) > 0.7F, "heated hot by the bellows: "
                     + Tongs.piece(tongs).heatNow(level.getGameTime()));
                  use(p, anvil, tongs, false);
                  // the shape: a pick head (the first)
                  use(p, anvil, ItemStack.EMPTY, false);
                  use(p, anvil, hammer, false);
                  stage[0] = 2;
                  at[0] = t;
               }
            }
            case 2 -> {
               if ((t - at[0]) % 8 == 0) {
                  // heavy blows (crouching): twice the work, before it cools
                  use(p, anvil, hammer, true);
               }

               if (t - at[0] > 400) {
                  check(helper, false, "it never got shaped");
               }

               var be = level.getBlockEntity(anvil);
               String saved = be == null ? "" : be.saveCustomOnly(level.registryAccess()).toString();
               int needed = 4 + 3 * 2;
               if (saved.contains("strikes:" + needed)) {
                  use(p, anvil, tongs, false);
                  check(helper, Tongs.piece(tongs) != null && Tongs.piece(tongs).shaped(), "the shaped piece in the tongs");
                  use(p, water, tongs, false);
                  stage[0] = 3;
                  at[0] = t;
               }
            }
            case 3 -> {
               // lifted out as the hissing stops
               float h = Tongs.piece(tongs) == null ? 0 : 1;
               if (t - at[0] == 70) {
                  use(p, water, tongs, false);
                  ItemStack head = ItemStack.EMPTY;
                  for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
                     if (s.getItem() == Smithing.part(Part.PICK_HEAD)) {
                        head = s;
                     }
                  }

                  check(helper, !head.isEmpty() && PartItem.material(head) == Material.IRON, "an iron pick head came out of the water " + h);
                  Grade g = head.get(Smithing.GRADE);
                  check(helper, g != null && !g.polished() && g.maker().equals("smith") && g.anvil() > 0 && g.forge() > 0,
                     "graded by its making, unpolished, marked: " + g);
                  use(p, wheel, head, true);
                  check(helper, head.get(Smithing.GRADE).polished(), "polished at the grindstone");
                  a.done();
                  helper.succeed();
               }
            }
            default -> {
            }
         }
      });
   }

   /** Items by id (the hammers are not fields). */
   static final class BuiltInRegistriesHelper {
      static net.minecraft.world.item.Item item(String id) {
         return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));
      }
   }

   static List<String> unused() {
      return List.of();
   }
}
