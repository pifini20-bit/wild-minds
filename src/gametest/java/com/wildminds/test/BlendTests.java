package com.wildminds.test;

import com.wildminds.Config;
import com.wildminds.village.Blend;
import com.wildminds.village.Library;
import com.wildminds.village.Realm;
import com.wildminds.village.Regions;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Settled into the land (2.8): a camp set down on a hillside, a tree where it goes, has the tree felled whole, its floor
 * carried down to the ground where the hill falls away, the ground about it sloped to meet it (no cliff at its edge, no
 * step of more than a block or two going out), the land's own grass and flowers about it; and the kingdoms hold whole
 * countries: a settlement founded is of the country it stands in, the same every time.
 */
public class BlendTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void aCampOnAHillsideIsSettledIntoIt(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos o = RealmLifeTests.far(helper, 100000, 0);
      Runnable release = RealmLifeTests.hold(level, o.getX() - 48, o.getZ() - 48, o.getX() + 48, o.getZ() + 48);
      int flat = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, o.getX(), o.getZ()) - 1;
      try {
         // a hill rising eastward: a block every three, up to seven above the plain
         for (int x = -40; x <= 40; x++) {
            int rise = Math.max(0, Math.min(7, (x + 12) / 3));
            for (int z = -40; z <= 40; z++) {
               for (int y = 1; y <= rise; y++) {
                  level.setBlock(new BlockPos(o.getX() + x, flat + y, o.getZ() + z), (y == rise ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
               }
            }
         }

         Library.Entry e = Library.every().stream().filter(x -> x.kind().equals(Library.CAMP) && x.styles().contains("plains")).findFirst().orElseThrow();
         StructureTemplate t = level.getStructureManager().get(e.template("plains")).orElseThrow();
         // set down with its floor half way up the hill
         int groundY = flat + 4;
         BlockPos origin = new BlockPos(o.getX() - e.door().getX(), groundY - e.door().getY(), o.getZ() - e.door().getZ());
         StructurePlaceSettings settings = new StructurePlaceSettings();
         BoundingBox box = t.getBoundingBox(settings, origin);
         // a tree where it goes: a trunk, its crown (some of it reaching out past the camp)
         BlockPos trunk = new BlockPos(box.minX() + 2, groundY + 1, box.minZ() + 2);
         int tree = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, trunk.getX(), trunk.getZ());
         for (int y = 0; y < 5; y++) {
            level.setBlock(new BlockPos(trunk.getX(), tree + y, trunk.getZ()), Blocks.OAK_LOG.defaultBlockState(), 2);
         }

         for (BlockPos p : BlockPos.betweenClosed(trunk.getX() - 3, tree + 3, trunk.getZ() - 3, trunk.getX() + 3, tree + 6, trunk.getZ() + 3)) {
            if (level.getBlockState(p).isAir()) {
               level.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false), 2);
            }
         }

         Blend.clear(level, box, groundY);
         int logs = 0;
         int leaves = 0;
         for (BlockPos p : BlockPos.betweenClosed(trunk.getX() - 4, tree - 1, trunk.getZ() - 4, trunk.getX() + 4, tree + 8, trunk.getZ() + 4)) {
            BlockState s = level.getBlockState(p);
            logs += s.is(BlockTags.LOGS) ? 1 : 0;
            leaves += s.is(BlockTags.LEAVES) ? 1 : 0;
         }

         check(helper, logs == 0 && leaves == 0, "the tree felled whole, its crown too: " + logs + " logs, " + leaves + " leaves left");
         t.placeInWorld(level, origin, origin, settings, RandomSource.create(7L), 2);
         Blend.settle(level, box, groundY, Blend.Kind.CAMP, c -> false, RandomSource.create(7L));
         // its floor carried down to the ground: nothing hangs over air
         int hanging = 0;
         for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
               if (!level.getBlockState(new BlockPos(x, groundY, z)).isAir() && level.getBlockState(new BlockPos(x, groundY - 1, z)).isAir()) {
                  hanging++;
               }
            }
         }

         check(helper, hanging == 0, "its floor carried down to the ground everywhere: " + hanging + " columns over air");
         // the ground about it: level with its floor beside it, and no step of more than two going out
         int steep = 0;
         int off = 0;
         StringBuilder why = new StringBuilder("floor " + (groundY - flat) + ", box " + (box.minX() - o.getX()) + ".." + (box.maxX() - o.getX()));
         int plants = 0;
         for (int z = box.minZ() - 4; z <= box.maxZ() + 4; z++) {
            boolean beside = z >= box.minZ() && z <= box.maxZ();
            for (int side = 0; side < 2; side++) {
               int edge = side == 0 ? box.minX() : box.maxX();
               int dir = side == 0 ? -1 : 1;
               int last = groundY;
               for (int d = 1; d <= 6; d++) {
                  int x = edge + dir * d;
                  int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                  BlockState above = level.getBlockState(new BlockPos(x, h + 1, z));
                  plants += !above.isAir() && above.canBeReplaced() || above.is(BlockTags.FLOWERS) ? 1 : 0;
                  if (d == 1 && beside && Math.abs(h - groundY) > 1) {
                     off++;
                     if (off <= 4) {
                        why.append(" (").append(x - o.getX()).append(",").append(z - o.getZ()).append(": ").append(h - flat).append(" ")
                           .append(level.getBlockState(new BlockPos(x, h, z)).getBlock().getDescriptionId()).append(")");
                     }
                  }

                  if (beside && Math.abs(h - last) > 2) {
                     steep++;
                  }

                  last = h;
               }
            }
         }

         check(helper, off == 0, "beside it, the ground is level with its floor: " + off + " columns off; " + why);
         check(helper, steep == 0, "the ground eases away from it, no step over two: " + steep + " steep steps");
         check(helper, plants >= 8, "the land's grass and flowers grow about it: " + plants);
      } finally {
         release.run();
      }

      helper.succeed();
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 20)
   public void kingdomsHoldWholeCountries(GameTestHelper helper) {
      ServerLevel level = helper.getLevel();
      BlockPos a = helper.absolutePos(new BlockPos(0, 220, 0)).offset(-60000, 0, 0);
      // the same every time, and of a piece: the land about a place mostly of its country
      Realm.Kingdom here = Regions.at(level, a);
      check(helper, Regions.at(level, a) == here, "the same country every time");
      int same = 0;
      for (int i = 0; i < 16; i++) {
         double t = Math.PI * 2.0 * i / 16.0;
         same += Regions.at(level, a.offset((int)(Math.cos(t) * 64.0), 0, (int)(Math.sin(t) * 64.0))) == here ? 1 : 0;
      }

      check(helper, same >= 12, "the land about it mostly the same country: " + same + " of 16");
      Realm.Settlement s = Realm.found(level, a);
      try {
         check(helper, s.realm() == here, "a settlement founded is of the country it stands in: " + s.realm() + ", " + here);
         // (and bigger countries: the same about a place further out)
         double was = Config.get.villages.kingdomSize;
         Config.get.villages.kingdomSize = 2.0;
         Realm.Kingdom wide = Regions.at(level, a);
         Config.get.villages.kingdomSize = was;
         check(helper, wide != null, "countries twice as wide: " + wide);
      } finally {
         Realm.unfound(level, s.id());
      }

      helper.succeed();
   }
}
