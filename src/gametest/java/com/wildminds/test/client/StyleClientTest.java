package com.wildminds.test.client;

import com.wildminds.village.Library;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The mod's own styles, as they look in the game: for each kingdom's style, a street of its homes and workshops, and
 * its town's and capital's buildings, placed as a village would place them (the doorsteps and villagers' places made
 * what they stand for), villagers about; and its shaped ones. Screenshots of each in the run's screenshots folder.
 */
public class StyleClientTest implements FabricClientGameTest {
   static final List<String> LOOKS = List.of("hearthwood", "mossbough", "rimehold", "dustfront", "lanterncourt");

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
         server.runCommand("time set 2500");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamerule send_command_feedback false");
         server.runCommand("gamemode spectator @a");
         for (int i = 0; i < LOOKS.size(); i++) {
            String look = LOOKS.get(i);
            int z = 8000 + i * 200;
            for (int row = 0; row < 3; row++) {
               int zz = z + row * 60;
               List<String> names = row == 0 ? List.of("home_1", "home_2", "workshop_1", "workshop_2") : row == 1 ? List.of("town_1", "town_2", "capital_1")
                  : shaped(look);
               int[] width = server.computeOnServer(s -> new int[] {street(s.overworld(), look, names, zz)});
               int mid = width[0] / 2;
               // the camera: across the street, up a little, looking at the middle of the row
               server.runCommand("tp @a " + (mid + 0.5) + " -51 " + (zz + 25.5) + " 180 6");
               context.waitTicks(40);
               world.getConnection().waitForChunksRender();
               context.waitTicks(40);
               context.takeScreenshot("wildminds-style-" + look + "-" + (row == 0 ? "street" : row == 1 ? "town" : "shaped"));
            }
         }
      }
   }

   /** The style's shaped buildings (numbered after its box-shaped homes and town buildings). */
   static List<String> shaped(String look) {
      return Library.every().stream().map(Library.Entry::name).filter(n -> n.startsWith(look + "_"))
         .map(n -> n.substring(look.length() + 1)).filter(n -> n.matches("home_[3-9]|town_[3-9]")).sorted().toList();
   }

   /** The style's buildings named, in a row along x from 0, their fronts on a street at zz; returns the row's length. */
   static int street(ServerLevel level, String look, List<String> names, int zz) {
      int x = 0;
      int ground = -61;
      for (String n : names) {
         Library.Entry e = Library.every().stream().filter(o -> o.name().equals(look + "_" + n)).findFirst().orElseThrow();
         String style = e.styles().getFirst();
         StructureTemplate t = level.getStructureManager().get(e.template(style)).orElseThrow();
         var size = t.getSize();
         // the front (south) at the street
         BlockPos at = new BlockPos(x, ground, zz - size.getZ());
         t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), 2);
         for (StructureTemplate.StructureBlockInfo j : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW)) {
            BlockState st = finalState(level, j.nbt());
            level.setBlock(at.offset(j.pos()), st, 2);
            if (j.nbt() != null && j.nbt().getStringOr("pool", "").endsWith("/villagers")) {
               Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
               BlockPos p = at.offset(j.pos()).above();
               v.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.0F, 0.0F);
               v.setPersistenceRequired();
               v.setNoAi(true);
               level.addFreshEntity(v);
            }
         }

         x += size.getX() + 3;
      }

      // the street, and folk on it
      for (int sx = -2; sx < x; sx++) {
         for (int sz = zz; sz < zz + 3; sz++) {
            level.setBlock(new BlockPos(sx, ground, sz), Blocks.DIRT_PATH.defaultBlockState(), 2);
         }
      }

      for (int k = 0; k < 3; k++) {
         Villager v = com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND);
         v.snapTo(x * (k + 1) / 4.0, ground + 1, zz + 1.5, 90.0F * k, 0.0F);
         v.setPersistenceRequired();
         v.setNoAi(true);
         level.addFreshEntity(v);
      }

      return x;
   }

   static BlockState finalState(ServerLevel level, net.minecraft.nbt.CompoundTag nbt) {
      String text = nbt == null ? "minecraft:air" : nbt.getStringOr("final_state", "minecraft:air");
      try {
         return net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK), text, false).blockState();
      } catch (Exception e) {
         return Blocks.AIR.defaultBlockState();
      }
   }
}
