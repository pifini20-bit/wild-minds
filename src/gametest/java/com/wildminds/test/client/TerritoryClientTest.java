package com.wildminds.test.client;

import com.wildminds.village.Land;
import com.wildminds.village.Realm;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Territories in play: two hamlets of two kingdoms, a road between them. Where the road leaves the first one's land, a
 * border post stands (the first kingdom's banner on a fence post). Walking on over the border, the player is told they
 * are in the other kingdom; going off into the wild, that they have left the settled lands; /wildminds land tells them
 * where they are. Screenshots of each land in the run's screenshots folder.
 */
public class TerritoryClientTest implements FabricClientGameTest {
   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      context.getInput().resizeWindow(1280, 720);
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 3000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("tp @a 0.5 -60 6000.5 -90 10");
         context.waitTicks(40);
         world.getConnection().waitForChunksRender();
         // two hamlets, a hundred blocks apart: Aldermere's, with a road east to Thornwald's
         Object[] made = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockPos bell = s.getPlayerList().getPlayers().get(0).blockPosition();
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            for (int x = 1; x <= 100; x++) {
               level.setBlock(bell.offset(x, -1, 0), Blocks.DIRT_PATH.defaultBlockState(), 3);
            }

            for (int i = 0; i < 3; i++) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               v.snapTo(bell.getX() - 2.5 + i * 2, bell.getY(), bell.getZ() + 3.5, 180.0F, 0.0F);
               v.setPersistenceRequired();
               level.addFreshEntity(v);
               v.getBrain().setMemory(MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), bell));
            }

            Realm.Settlement one = Realm.foundAs(level, bell, Realm.Kingdom.ALDERMERE);
            Realm.rank(level, one.id(), "hamlet");
            BlockPos far = bell.offset(100, 0, 0);
            level.setBlock(far, Blocks.BELL.defaultBlockState(), 3);
            Realm.Settlement two = Realm.foundAs(level, far, Realm.Kingdom.THORNWALD);
            Realm.rank(level, two.id(), "hamlet");
            if (Land.POSTS_ONLY != null) {
               Land.POSTS_ONLY.add(one.id());
            }

            int set = Land.posts(level, Realm.byId(level, one.id()));
            List<BlockPos> posts = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(bell.offset(1, 0, -3), bell.offset(100, 2, 3))) {
               if (level.getBlockState(p).is(net.minecraft.tags.BlockTags.BANNERS)) {
                  posts.add(p.immutable());
               }
            }

            return new Object[] {bell, set, posts, two.name(), one.name()};
         });
         BlockPos bell = (BlockPos)made[0];
         @SuppressWarnings("unchecked")
         List<BlockPos> posts = (List<BlockPos>)made[2];
         check((int)made[1] >= 1 && posts.size() == 1, "a border post where the road leaves Aldermere's hamlet: " + made[1] + ", " + posts);
         BlockPos post = posts.getFirst();
         // on the road, coming up to the border post
         server.runCommand("tp @a " + (post.getX() - 5.5) + " " + bell.getY() + " " + (bell.getZ() + 0.5) + " -90 5");
         context.waitTicks(30);
         world.getConnection().waitForChunksRender();
         context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(post).add(0.0, 0.2, 0.0)));
         // (the hamlet's name, shown coming into its land, faded)
         context.waitTicks(90);
         context.takeScreenshot("wildminds-territory-post");
         // over the border: Thornwald
         server.runOnServer(s -> Land.TOLD.clear());
         server.runCommand("tp @a " + (post.getX() + 6.5) + " " + bell.getY() + " " + (bell.getZ() + 0.5) + " -90 5");
         String over = null;
         for (int t = 0; t < 60 && over == null; t++) {
            context.waitTicks(1);
            over = server.computeOnServer(s -> Land.TOLD.get(s.getPlayerList().getPlayers().get(0).getUUID()));
         }

         check(over != null && over.contains("Thornwald"), "told they are over the border: " + over);
         context.waitTicks(5);
         context.takeScreenshot("wildminds-territory-border");
         context.waitTicks(90);
         // off into the wild
         server.runOnServer(s -> Land.TOLD.clear());
         server.runCommand("tp @a " + (post.getX() + 6.5) + " " + bell.getY() + " " + (bell.getZ() + 140.5) + " 0 5");
         String out = null;
         for (int t = 0; t < 60; t++) {
            context.waitTicks(1);
            out = server.computeOnServer(s -> Land.TOLD.get(s.getPlayerList().getPlayers().get(0).getUUID()));
            if (out != null && out.contains("the wild")) {
               break;
            }
         }

         check(out != null && out.contains("the wild"), "told they have left for the wild: " + out);
         context.waitTicks(5);
         context.takeScreenshot("wildminds-territory-wild");
         // back home: /wildminds land
         server.runCommand("tp @a " + (bell.getX() + 6.5) + " " + bell.getY() + " " + (bell.getZ() + 0.5) + " 90 5");
         context.waitTicks(100);
         context.runOnClient(mc -> mc.player.connection.sendCommand("wildminds land"));
         context.waitTicks(10);
         context.takeScreenshot("wildminds-territory-land");
      }
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
