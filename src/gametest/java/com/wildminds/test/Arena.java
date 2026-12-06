package com.wildminds.test;

import com.wildminds.fauna.FaunaMind;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A field for a test, up over the arenas (their barrier roofs and walls are near the ground): a stone floor 25 blocks
 * across at its own height, in chunks kept loaded; and creatures of a temper wanted put on it.
 */
final class Arena {
   final GameTestHelper helper;
   final int y;
   private final Runnable release;

   Arena(GameTestHelper helper, int y) {
      this(helper, y, 12, Blocks.STONE);
   }

   /** A floor {@code radius} blocks out from its middle each way, of {@code floor}. */
   Arena(GameTestHelper helper, int y, int radius, net.minecraft.world.level.block.Block floor) {
      this.helper = helper;
      this.y = y;
      ServerLevel level = helper.getLevel();
      BlockPos c = helper.absolutePos(new BlockPos(0, y, 0));
      for (int x = -radius; x <= radius; x++) {
         for (int z = -radius; z <= radius; z++) {
            level.setBlock(c.offset(x, 0, z), floor.defaultBlockState(), 2);
         }
      }

      int cx = c.getX() >> 4;
      int cz = c.getZ() >> 4;
      int chunks = radius / 16 + 2;
      for (int x = cx - chunks; x <= cx + chunks; x++) {
         for (int z = cz - chunks; z <= cz + chunks; z++) {
            TestChunks.hold(level, x, z);
         }
      }

      this.release = () -> {
         for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
               for (int dy = 0; dy <= (radius > 12 ? 10 : 0); dy++) {
                  level.setBlock(c.offset(x, dy, z), Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }

         for (int x = cx - chunks; x <= cx + chunks; x++) {
            for (int z = cz - chunks; z <= cz + chunks; z++) {
               TestChunks.release(level, x, z);
            }
         }
      };
   }

   /** A point on the floor, {@code x}, {@code z} from its middle (absolute). */
   Vec3 at(double x, double z) {
      return this.helper.absoluteVec(new Vec3(x + 0.5, this.y + 1, z + 0.5));
   }

   /** A {@code type} of a temper like {@code like} (its id drawn till one is), on the floor at {@code x}, {@code z}. */
   <T extends Mob> T put(EntityType<T> type, double x, double z, Predicate<FaunaMind> like) {
      ServerLevel level = this.helper.getLevel();
      T mob = null;
      for (int i = 0; i < 2000 && mob == null; i++) {
         T c = type.create(level, EntitySpawnReason.COMMAND);
         c.setUUID(UUID.randomUUID());
         Vec3 p = this.at(x, z);
         c.snapTo(p.x, p.y, p.z, 0.0F, 0.0F);
         c.setPersistenceRequired();
         level.addFreshEntity(c);
         if (FaunaMind.of(c) == null && c instanceof net.minecraft.world.entity.PathfinderMob pm) {
            // (its chunk not loaded yet at the test's first tick: no load event so far)
            com.wildminds.animal.AnimalMinds.install(pm);
         }

         FaunaMind m = FaunaMind.of(c);
         if (m == null && c instanceof com.wildminds.folk.WildFolk v) {
            m = com.wildminds.villager.People.mind(v);
         }

         // (the game's own villagers have no mind: they are left as the game has them)
         if (c instanceof net.minecraft.world.entity.npc.villager.Villager && !(c instanceof com.wildminds.folk.WildFolk) || m != null && like.test(m)) {
            mob = c;
         } else {
            c.discard();
         }
      }

      this.helper.assertTrue(mob != null, Component.literal("a " + type + " of the temper wanted"));
      return mob;
   }

   void done() {
      this.release.run();
   }
}
