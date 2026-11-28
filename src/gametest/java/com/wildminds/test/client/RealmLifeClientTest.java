package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.village.Library;
import com.wildminds.village.Realm;
import com.wildminds.village.RealmMap;
import com.wildminds.village.Routes;
import com.wildminds.village.Wilds;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * The realm's life (2.7), as it looks in the game. On flat land: each kingdom's homestead (a house and its watered field);
 * each kingdom's shrine, inn, guildhall, temple and manor; their landmarks. In a world of its own land: a town and its
 * hamlet, the road between them and a caravan on it; the town's bandit camp, its bandits gathered; its ruin; and the
 * realm's map, whole and zoomed in. Screenshots of each in the run's screenshots folder.
 */
public class RealmLifeClientTest implements FabricClientGameTest {
   static final List<String> LOOKS = StyleClientTest.LOOKS;
   static final List<String> ROLES = List.of("shrine", "inn", "guildhall", "temple", "manor");
   static final int[] BORDERS = new int[2];
   static final int[] LONELY = new int[2];

   static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      context.getInput().resizeWindow(1280, 720);
      this.buildings(context);
      this.realm(context);
   }

   // ---- on flat land: the buildings

   void buildings(ClientGameTestContext context) {
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         quiet(server);
         server.runCommand("gamemode spectator @a");
         // the homesteads, in two rows
         List<String> homesteads = new ArrayList<>();
         for (String look : LOOKS) {
            homesteads.add(Library.every().stream().filter(e -> e.name().startsWith(look + "_") && e.kind().equals(Library.HOMESTEAD)).findFirst().orElseThrow()
               .name());
         }

         this.shoot(context, world, homesteads.subList(0, 3), 12000, "wildminds-realm-homesteads-1");
         this.shoot(context, world, homesteads.subList(3, 5), 12200, "wildminds-realm-homesteads-2");
         // each kingdom's buildings of rank
         for (int i = 0; i < LOOKS.size(); i++) {
            String look = LOOKS.get(i);
            List<String> names = new ArrayList<>();
            for (String role : ROLES) {
               names.add(Library.every().stream().filter(e -> e.name().startsWith(look + "_") && role.equals(e.role())).findFirst().orElseThrow().name());
            }

            int wide = names.stream().mapToInt(n -> Library.every().stream().filter(e -> e.name().equals(n)).findFirst().orElseThrow().size()[0] + 4).sum();
            if (wide <= 110) {
               this.shoot(context, world, names, 12400 + i * 200, "wildminds-realm-halls-" + look);
            } else {
               // (too long a row to see whole in the haze: in two)
               this.shoot(context, world, names.subList(0, 3), 12400 + i * 200, "wildminds-realm-halls-" + look + "-1");
               this.shoot(context, world, names.subList(3, names.size()), 12500 + i * 200, "wildminds-realm-halls-" + look + "-2");
            }
         }

         // the landmarks: a column for each kingdom
         int z = 13600;
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < LOOKS.size(); i++) {
               String look = LOOKS.get(i);
               List<Library.Entry> marks = Library.every().stream().filter(e -> e.name().startsWith(look + "_") && e.kind().equals(Library.LANDMARK)).toList();
               for (int k = 0; k < marks.size(); k++) {
                  Library.Entry e = marks.get(k);
                  StructureTemplate t = level.getStructureManager().get(e.template(e.styles().getFirst())).orElseThrow();
                  BlockPos at = new BlockPos(i * 24 - e.door().getX(), -61 - e.door().getY(), z + k * 22 - e.door().getZ());
                  t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), 2);
               }
            }
         });
         server.runCommand("tp @a 48.5 -36 " + (z + 70.5) + " 180 24");
         settle(context, world);
         context.takeScreenshot("wildminds-realm-landmarks");
         // each kingdom's bandit camp, its bandits about the fire
         int cz = 14200;
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < LOOKS.size(); i++) {
               String look = LOOKS.get(i);
               Library.Entry e = Library.every().stream().filter(o -> o.name().startsWith(look + "_") && o.kind().equals(Library.CAMP)).findFirst().orElseThrow();
               StructureTemplate t = level.getStructureManager().get(e.template(e.styles().getFirst())).orElseThrow();
               BlockPos at = new BlockPos(i * 22 - e.door().getX(), -61 - e.door().getY(), cz - e.door().getZ());
               t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), 2);
               for (int k = 0; k < 3; k++) {
                  var m = (k == 2 ? net.minecraft.world.entity.EntityTypes.VINDICATOR : net.minecraft.world.entity.EntityTypes.PILLAGER).create(level,
                     net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                  double a = Math.PI * 2.0 * k / 3.0 + 0.4;
                  m.snapTo(i * 22 + 0.5 + Math.cos(a) * 3.0, -60, cz + 0.5 + Math.sin(a) * 3.0, (float)Math.toDegrees(a) + 90.0F, 0.0F);
                  m.setNoAi(true);
                  m.setPersistenceRequired();
                  level.addFreshEntity(m);
               }
            }
         });
         server.runCommand("tp @a 44.5 -47 " + (cz + 27.5) + " 180 28");
         settle(context, world);
         context.takeScreenshot("wildminds-realm-camps");
         for (String kind : List.of(Library.CAMP, Library.RUIN)) {
            int bz = Library.CAMP.equals(kind) ? 15000 : 15200;
            server.runOnServer(s -> {
               ServerLevel level = s.overworld();
               Library.Entry e = Library.every().stream().filter(o -> o.name().startsWith("hearthwood_") && o.kind().equals(kind)).findFirst().orElseThrow();
               for (int side = 0; side < 2; side++) {
                  int cx = side * 64;
                  hill(level, cx, bz);
                  put(level, e, cx, bz, side == 1);
               }
            });
            for (int side = 0; side < 2; side++) {
               server.runCommand("tp @a " + (side * 64 - 3.5) + " -46 " + (bz + 24.5) + " 180 26");
               settle(context, world);
               context.takeScreenshot("wildminds-blend-" + kind + (side == 0 ? "-before" : "-after"));
            }
         }
      }
   }

   /** The buildings named in a row, their fronts on a street at {@code zz}; a screenshot from across it. */
   void shoot(ClientGameTestContext context, TestSingleplayerContext world, List<String> names, int zz, String shot) {
      TestServerContext server = world.getServer();
      int[] width = server.computeOnServer(s -> new int[] {row(s.overworld(), names, zz)});
      double back = Math.max(26.0, width[0] * 0.42);
      server.runCommand("tp @a " + (width[0] / 2.0) + " " + (-50 + width[0] * 0.06) + " " + (zz + back) + " 180 14");
      settle(context, world);
      context.takeScreenshot(shot);
   }

   static int row(ServerLevel level, List<String> names, int zz) {
      int x = 0;
      int ground = -61;
      for (String n : names) {
         Library.Entry e = Library.every().stream().filter(o -> o.name().equals(n)).findFirst().orElseThrow();
         String style = e.styles().getFirst();
         StructureTemplate t = level.getStructureManager().get(e.template(style)).orElseThrow();
         var size = t.getSize();
         BlockPos at = new BlockPos(x, ground, zz - size.getZ());
         t.placeInWorld(level, at, at, new StructurePlaceSettings(), level.getRandom(), 2);
         for (StructureTemplate.StructureBlockInfo j : t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW)) {
            level.setBlock(at.offset(j.pos()), StyleClientTest.finalState(level, j.nbt()), 2);
         }

         x += size.getX() + 4;
      }

      for (int sx = -2; sx < x; sx++) {
         for (int sz = zz; sz < zz + 3; sz++) {
            level.setBlock(new BlockPos(sx, ground, sz), Blocks.DIRT_PATH.defaultBlockState(), 2);
         }
      }

      return x;
   }

   /** How many separate patches (of a kingdom, joined side to side) {@code grid} holds. */
   static int patches(Realm.Kingdom[][] grid) {
      int n = grid.length;
      boolean[][] seen = new boolean[n][n];
      int count = 0;
      for (int i = 0; i < n; i++) {
         for (int j = 0; j < n; j++) {
            if (seen[i][j] || grid[i][j] == null) {
               continue;
            }

            count++;
            java.util.ArrayDeque<int[]> todo = new java.util.ArrayDeque<>();
            todo.add(new int[] {i, j});
            seen[i][j] = true;
            while (!todo.isEmpty()) {
               int[] c = todo.poll();
               for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                  int a = c[0] + d[0];
                  int b = c[1] + d[1];
                  if (a >= 0 && b >= 0 && a < n && b < n && !seen[a][b] && grid[a][b] == grid[c[0]][c[1]]) {
                     seen[a][b] = true;
                     todo.add(new int[] {a, b});
                  }
               }
            }
         }
      }

      return count;
   }

   /** A hillside rising eastward about ({@code cx}, {@code cz}), up to seven blocks, a tree or two on it. */
   static void hill(ServerLevel level, int cx, int cz) {
      for (int x = -30; x <= 30; x++) {
         for (int z = -26; z <= 26; z++) {
            // (rising eastward, falling away at its sides and its far end, as a hill does)
            double fade = Math.max(0.0, Math.min(1.0, (26 - Math.abs(z)) / 10.0)) * Math.max(0.0, Math.min(1.0, (30 - x) / 8.0));
            int rise = (int)Math.round(rise(x) * fade);
            for (int y = 1; y <= rise; y++) {
               level.setBlock(new BlockPos(cx + x, -61 + y, cz + z), (y == rise ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), 2);
            }
         }
      }

      for (int[] t : new int[][] {{-4, -3}, {5, 4}, {-14, 12}}) {
         int x = cx + t[0];
         int z = cz + t[1];
         int base = -60 + rise(t[0]);
         for (int y = 0; y < 5; y++) {
            level.setBlock(new BlockPos(x, base + y, z), Blocks.OAK_LOG.defaultBlockState(), 2);
         }

         for (BlockPos p : BlockPos.betweenClosed(x - 2, base + 3, z - 2, x + 2, base + 5, z + 2)) {
            if (level.getBlockState(p).isAir() && p.distManhattan(new BlockPos(x, base + 4, z)) <= 3) {
               level.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, 1), 2);
            }
         }
      }
   }

   static int rise(int x) {
      return Math.max(0, Math.min(7, (x + 12) / 3));
   }

   /** {@code e} set down with its ground layer half way up the hill: as it was set down before, or settled into the land. */
   static void put(ServerLevel level, Library.Entry e, int cx, int cz, boolean settled) {
      StructureTemplate t = level.getStructureManager().get(e.template(e.styles().getFirst())).orElseThrow();
      int groundY = -61 + rise(0);
      BlockPos origin = new BlockPos(cx - e.door().getX(), groundY - e.door().getY(), cz - e.door().getZ());
      StructurePlaceSettings settings = new StructurePlaceSettings();
      var box = t.getBoundingBox(settings, origin);
      if (settled) {
         com.wildminds.village.Blend.clear(level, box, groundY);
      }

      t.placeInWorld(level, origin, origin, settings, level.getRandom(), 2);
      if (settled) {
         java.util.Set<Long> hollow = new java.util.HashSet<>();
         for (StructureTemplate.StructureBlockInfo b : ((com.finndog.moogs_structures.mixins.structures.TemplateAccessor)t).moogs_structures_getPalettes()
            .getFirst().blocks()) {
            if (b.pos().getY() < e.door().getY()) {
               hollow.add(BlockPos.asLong(origin.getX() + b.pos().getX(), 0, origin.getZ() + b.pos().getZ()));
            }
         }

         com.wildminds.village.Blend.settle(level, box, groundY, Library.RUIN.equals(e.kind()) ? com.wildminds.village.Blend.Kind.RUIN
            : com.wildminds.village.Blend.Kind.CAMP, hollow::contains, net.minecraft.util.RandomSource.create(11L));
      }
   }

   static void quiet(TestServerContext server) {
      // (bandits about: not a peaceful world)
      server.runCommand("difficulty normal");
      server.runCommand("gamerule advance_time false");
      server.runCommand("time set 2500");
      server.runCommand("gamerule spawn_mobs false");
      server.runCommand("gamerule send_command_feedback false");
   }

   static void settle(ClientGameTestContext context, TestSingleplayerContext world) {
      context.waitTicks(40);
      world.getConnection().waitForChunksRender();
      context.waitTicks(40);
      world.getConnection().waitForChunksRender();
      context.waitTicks(20);
      clean(context);
   }

   /** No settlement's name, crossing or news across the picture. */
   static void clean(ClientGameTestContext context) {
      context.runOnClient(mc -> {
         mc.gui.hud.clearTitles();
         mc.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.empty(), false);
         mc.gui.hud.getChat().clearMessages(false);
      });
      context.waitTicks(1);
   }

   // ---- in a world of its own land: the realm

   void realm(ClientGameTestContext context) {
      try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed("wildminds-realm")).create()) {
         TestServerContext server = world.getServer();
         quiet(server);
         server.runCommand("gamemode creative @a");
         settle(context, world);
         double land = Config.get.villages.landSize;
         Object[] made = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            // (a smaller land, so the town's camp and ruin are among the chunks loaded about it)
            Config.get.villages.landSize = 0.5;
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            BlockPos bell = surface(level, p.getBlockX(), p.getBlockZ());
            Realm.Kingdom k = kingdom(level, bell);
            level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
            // (a town with a bandit camp about it: two in five have)
            Realm.Settlement found = null;
            for (int i = 0; i < 40 && (found == null || !Wilds.wants(found).contains(Library.CAMP)); i++) {
               if (found != null) {
                  Realm.unfound(level, found.id());
               }

               found = Realm.foundAs(level, bell, k);
            }

            Realm.Settlement town = found;
            Realm.rank(level, town.id(), "town");
            int placed = Wilds.place(level, Realm.byId(level, town.id()));
            // its hamlet, a hundred blocks off on dry land
            BlockPos hb = null;
            for (int a = 0; a < 16 && hb == null; a++) {
               double t = Math.PI * 2.0 * a / 16.0;
               BlockPos c = surface(level, bell.getX() + (int)Math.round(Math.cos(t) * 100.0), bell.getZ() + (int)Math.round(Math.sin(t) * 100.0));
               if (level.getFluidState(c.below()).isEmpty() && Math.abs(c.getY() - bell.getY()) < 12) {
                  hb = c;
               }
            }

            Realm.Settlement hamlet = null;
            if (hb != null) {
               level.setBlock(hb, Blocks.BELL.defaultBlockState(), 3);
               hamlet = Realm.foundAs(level, hb, k);
               Realm.rank(level, hamlet.id(), "hamlet");
               Routes.ONLY.add(hamlet.id());
               Routes.plan(level);
               for (int i = 0; i < 8; i++) {
                  Routes.lay(level);
               }
            }

            // the realm about it: a settlement where each kingdom's villages are, its rank by chance
            String[] ranks = {"hamlet", "village", "village", "town", "hamlet", "city"};
            int n = 0;
            for (int x = -960; x <= 960; x += 240) {
               for (int z = -960; z <= 960; z += 240) {
                  BlockPos at = new BlockPos(bell.getX() + x + (n * 37) % 90 - 45, bell.getY(), bell.getZ() + z + (n * 53) % 90 - 45);
                  if (at.distSqr(bell) < 260.0 * 260.0) {
                     continue;
                  }

                  int c = RealmMap.country(level.getBiome(at));
                  if (c > 0) {
                     Realm.Settlement o = Realm.foundAs(level, at, kingdom(level, at));
                     Realm.rank(level, o.id(), ranks[n % ranks.length]);
                     n++;
                  }
               }
            }

            // (how whole the kingdoms are: of the places about the town where villages grow, a place every 128 blocks, how
            // often two within 600 blocks of each other are of the same kingdom; by the kind of village each grows, as
            // before, and by country)
            List<BlockPos> spots = new ArrayList<>();
            for (int i = -16; i < 16; i++) {
               for (int j = -16; j < 16; j++) {
                  BlockPos c0 = new BlockPos(bell.getX() + i * 128, 70, bell.getZ() + j * 128);
                  if (com.wildminds.village.Regions.of(level.getBiome(c0)) != null) {
                     spots.add(c0);
                  }
               }
            }

            int pairs = 0;
            int sameBiome = 0;
            int sameCountry = 0;
            for (int i = 0; i < spots.size(); i++) {
               for (int j = i + 1; j < spots.size(); j++) {
                  BlockPos a = spots.get(i);
                  BlockPos b = spots.get(j);
                  if (a.distSqr(b) <= 600.0 * 600.0) {
                     pairs++;
                     sameBiome += com.wildminds.village.Regions.of(level.getBiome(a)) == com.wildminds.village.Regions.of(level.getBiome(b)) ? 1 : 0;
                     sameCountry += com.wildminds.village.Regions.at(level, a) == com.wildminds.village.Regions.at(level, b) ? 1 : 0;
                  }
               }
            }

            // (and how many are lonely: none of their kingdom within 600 blocks)
            int lonelyBiome = 0;
            int lonelyCountry = 0;
            for (BlockPos a : spots) {
               boolean kinB = false;
               boolean kinC = false;
               for (BlockPos b : spots) {
                  if (a != b && a.distSqr(b) <= 600.0 * 600.0) {
                     kinB |= com.wildminds.village.Regions.of(level.getBiome(a)) == com.wildminds.village.Regions.of(level.getBiome(b));
                     kinC |= com.wildminds.village.Regions.at(level, a) == com.wildminds.village.Regions.at(level, b);
                  }
               }

               lonelyBiome += kinB ? 0 : 1;
               lonelyCountry += kinC ? 0 : 1;
            }

            LONELY[0] = lonelyBiome;
            LONELY[1] = lonelyCountry;
            int byBiome = pairs == 0 ? 0 : sameBiome * 100 / pairs;
            int byCountry = pairs == 0 ? 0 : sameCountry * 100 / pairs;
            BORDERS[0] = byBiome;
            BORDERS[1] = byCountry;
            Wilds.Feature camp = Wilds.features(level).stream().filter(f -> f.kind().equals(Library.CAMP)).findFirst().orElse(null);
            Wilds.Feature ruin = Wilds.features(level).stream().filter(f -> f.kind().equals(Library.RUIN)).findFirst().orElse(null);
            Wilds.Feature mark = Wilds.features(level).stream().filter(f -> f.kind().equals(Library.LANDMARK)).findFirst().orElse(null);
            Routes.Route road = hamlet == null ? null : Routes.routes(level).stream().filter(r -> r.to().equals(town.id())).findFirst().orElse(null);
            return new Object[] {bell, placed, camp, ruin, mark, road, n, k.said};
         });
         BlockPos bell = (BlockPos)made[0];
         System.out.println("[realm] places for villages within 600 blocks of each other of the same kingdom: " + BORDERS[0] + "% by biome, " + BORDERS[1]
            + "% by country; places with none of their kingdom within 600 blocks: " + LONELY[0] + " by biome, " + LONELY[1] + " by country");
         check(BORDERS[1] > BORDERS[0] && LONELY[1] * 2 <= LONELY[0], "a kingdom's places lie together: " + BORDERS[1] + "% of near places of one kingdom, not "
            + BORDERS[0] + "%; " + LONELY[1] + " lonely, not " + LONELY[0]);
         Wilds.Feature camp = (Wilds.Feature)made[2];
         Wilds.Feature ruin = (Wilds.Feature)made[3];
         Routes.Route road = (Routes.Route)made[5];
         System.out.println("[realm] town of " + made[7] + " at " + bell + ": " + made[1] + " wilds placed, camp " + camp + ", ruin " + ruin + ", landmark "
            + made[4] + "; road " + (road == null ? null : road.done() + " " + road.trail().size()) + "; " + made[6] + " settlements about");
         // the camp: a player comes near, and its bandits gather about the fire
         if (camp != null) {
            BlockPos c = camp.centre();
            server.runCommand("tp @a " + (c.getX() + 10.5) + " " + (c.getY() + 1) + " " + (c.getZ() + 10.5));
            settle(context, world);
            context.waitTicks(60);
            // (gathered, the camera above: a spectator, so no hand in the picture)
            server.runCommand("gamemode spectator @a");
            server.runCommand("tp @a " + (c.getX() + 9.5) + " " + (c.getY() + 11) + " " + (c.getZ() + 9.5));
            context.waitTicks(20);
            context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(c)));
            context.waitTicks(5);
            clean(context);
            context.takeScreenshot("wildminds-realm-camp");
         }

         if (ruin != null) {
            BlockPos c = ruin.centre();
            server.runCommand("gamemode spectator @a");
            server.runCommand("tp @a " + (c.getX() + 16.5) + " " + (c.getY() + 16) + " " + (c.getZ() + 16.5));
            settle(context, world);
            context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(c).add(0.0, 8.0, 0.0)));
            context.waitTicks(5);
            clean(context);
            context.takeScreenshot("wildminds-realm-ruin");
         }

         if (road != null && road.trail().size() > 6) {
            server.runCommand("gamemode spectator @a");
            BlockPos[] at = new BlockPos[2];
            BlockPos from = road.trail().get(road.trail().size() / 3);
            // (there first: the caravan sets out only where the world is going on)
            server.runCommand("tp @a " + (from.getX() + 0.5) + " " + (from.getY() + 8) + " " + (from.getZ() + 0.5));
            settle(context, world);
            WanderingTrader[] m = new WanderingTrader[1];
            server.runOnServer(s -> m[0] = Routes.setOut(s.overworld(), road, road.trail().size() / 3, 1));
            check(m[0] != null, "the caravan set out");
            context.waitTicks(10);
            // ahead of it on the road, a little up and to the side, looking back at it as it comes
            server.runOnServer(s -> {
               at[0] = m[0].blockPosition();
               int k = Math.min(road.trail().size() - 1, Routes.nearestOnTrail(road, at[0]) + 3);
               at[1] = road.trail().get(k);
            });
            BlockPos a = at[0];
            BlockPos b = at[1];
            double dx = b.getX() - a.getX();
            double dz = b.getZ() - a.getZ();
            double l = Math.max(1.0, Math.sqrt(dx * dx + dz * dz));
            server.runCommand("tp @a " + (a.getX() + 0.5 + dx / l * 10.0 - dz / l * 3.0) + " " + (a.getY() + 9) + " " + (a.getZ() + 0.5 + dz / l * 10.0 + dx / l * 3.0));
            context.waitTicks(10);
            world.getConnection().waitForChunksRender();
            server.runCommand("title @a clear");
            Vec3[] now = new Vec3[1];
            server.runOnServer(s -> now[0] = m[0].position());
            context.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, now[0].add(0.0, 1.0, 0.0)));
            context.waitTicks(3);
            clean(context);
            context.takeScreenshot("wildminds-realm-caravan");
         }

         // the realm's map, from the town's bell
         server.runCommand("tp @a " + (bell.getX() + 0.5) + " " + (bell.getY() + 1) + " " + (bell.getZ() + 2.5) + " 0 0");
         context.waitTicks(10);
         server.runCommand("title @a clear");
         int[] sent = new int[1];
         server.runOnServer(s -> sent[0] = RealmMap.send(s.overworld(), s.getPlayerList().getPlayers().getFirst()));
         check(sent[0] == 1, "the map is sent");
         context.waitTicks(20);
         boolean open = context.computeOnClient(mc -> mc.gui.screen() instanceof com.wildminds.client.RealmMapScreen);
         check(open, "the realm's map is open");
         context.getInput().setCursorPos(4.0, 4.0);
         context.waitTicks(5);
         clean(context);
         context.takeScreenshot("wildminds-realm-map");
         context.getInput().setCursorPos(640.0, 360.0);
         context.getInput().scroll(1.0);
         context.waitTicks(2);
         context.getInput().scroll(1.0);
         context.getInput().setCursorPos(4.0, 4.0);
         context.waitTicks(5);
         clean(context);
         context.takeScreenshot("wildminds-realm-map-zoomed");
         context.runOnClient(mc -> mc.gui.setScreen(null));
         Config.get.villages.landSize = land;
         server.runOnServer(s -> {
            Routes.forgetAll(s.overworld());
            Wilds.forgetAll(s.overworld());
            Routes.ONLY.clear();
         });
      }
   }

   static BlockPos surface(ServerLevel level, int x, int z) {
      return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
   }

   /** The kingdom a settlement founded at {@code at} would be of (as the game founds them: its country's). */
   static Realm.Kingdom kingdom(ServerLevel level, BlockPos at) {
      if (com.wildminds.village.Regions.on()) {
         return com.wildminds.village.Regions.at(level, at);
      }

      int c = RealmMap.country(level.getBiome(at));
      return c > 0 ? Realm.Kingdom.values()[c - 1] : Realm.Kingdom.ALDERMERE;
   }
}
