package com.wildminds.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wildminds.Config;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;

/**
 * Territories. Each settlement holds land about its bell, more as it grows: a hamlet three chunks each way, a village
 * five, a town seven, a city ten. Where two settlements' lands meet, the border runs between them (each holds what is
 * nearer its bell than the other's); the kingdoms' lands are their settlements'; between them is the wild.
 * <ul>
 * <li>A player crossing is told so: coming into a settlement's land, its name and kingdom (as before); over a border
 * into another kingdom; out into the wild.</li>
 * <li>Where a road leaves a settlement's land, it sets a border post: a fence post of its kingdom's wood, a banner of
 * its kingdom's colour on top (a map marks it like any banner).</li>
 * <li>Its people mind what is theirs: a player breaking the village's buildings (not the fields, not the wild) in front
 * of its people is told off and thought the worse of; again and again, and the whole settlement turns against them as a
 * vandal (and so its golems).</li>
 * <li>A player may buy a plot of its land (a chunk away from its houses) from any of its people who think well enough of
 * them, for emeralds: it is theirs to build on and dig as they like, nobody minds there, and coming onto it they are
 * told it is their land.</li>
 * <li>Its people say whose land this is and how far it reaches; /wildminds land tells a player where they are.</li>
 * </ul>
 * Plots and border posts are saved with the world; the lands themselves come of the settlements (their bells and sizes).
 */
public final class Land {
   /** A plot of a settlement's land a player holds: its chunk, its holder (and their name), and whose land it was. */
   public record Plot(long chunk, UUID owner, String name, UUID settlement) {
      static final Codec<Plot> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.LONG.fieldOf("chunk").forGetter(Plot::chunk),
         UUIDUtil.CODEC.fieldOf("owner").forGetter(Plot::owner),
         Codec.STRING.optionalFieldOf("name", "").forGetter(Plot::name),
         UUIDUtil.CODEC.fieldOf("settlement").forGetter(Plot::settlement)
      ).apply(i, Plot::new));
   }

   /** What a world holds of its lands: the plots players hold, and the border posts set. */
   public record Saved(List<Plot> plots, List<BlockPos> posts) {
      static final Codec<Saved> CODEC = RecordCodecBuilder.create(i -> i.group(
         Plot.CODEC.listOf().optionalFieldOf("plots", List.of()).forGetter(Saved::plots),
         BlockPos.CODEC.listOf().optionalFieldOf("posts", List.of()).forGetter(Saved::posts)
      ).apply(i, Saved::new));
   }

   public static final AttachmentType<Saved> LAND = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "land"),
      b -> b.persistent(Saved.CODEC));
   /** Each settlement's land, by size: how many chunks it reaches from its bell's. */
   static final Map<String, Integer> REACH = Map.of("hamlet", 3, "village", 5, "town", 7, "city", 10);
   /** Up or down from its bell, its land reaches so far (beyond, another level of the world: not its). */
   static final int DEPTH = 48;
   /** The lands of each world: for each chunk, the settlements reaching it (made again when the settlements change). */
   private static final Map<ServerLevel, Lands> LANDS = new java.util.WeakHashMap<>();

   record Lands(List<Realm.Settlement> from, Map<Long, List<Realm.Settlement>> reach) {
   }

   private Land() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(LAND);
   }

   public static boolean on() {
      return Config.get.villages.territories && Realm.on();
   }

   static Saved saved(ServerLevel level) {
      return level.getAttachedOrElse(LAND, new Saved(List.of(), List.of()));
   }

   static void save(ServerLevel level, List<Plot> plots, List<BlockPos> posts) {
      level.setAttached(LAND, new Saved(List.copyOf(plots), List.copyOf(posts)));
   }

   // ---- whose land

   /** How many chunks {@code s}'s land reaches from its bell's. */
   public static int reach(Realm.Settlement s) {
      return Math.max(1, (int)Math.round(REACH.getOrDefault(s.size(), 5) * Config.get.villages.landSize));
   }

   static Lands lands(ServerLevel level) {
      List<Realm.Settlement> all = Realm.settlements(level);
      Lands l = LANDS.get(level);
      if (l != null && l.from() == all) {
         return l;
      }

      Map<Long, List<Realm.Settlement>> reach = new HashMap<>();
      for (Realm.Settlement s : all) {
         int r = reach(s);
         int cx = s.bell().getX() >> 4;
         int cz = s.bell().getZ() >> 4;
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dz * dz <= r * r + r) {
                  reach.computeIfAbsent(ChunkPos.pack(cx + dx, cz + dz), k -> new ArrayList<>()).add(s);
               }
            }
         }
      }

      l = new Lands(all, reach);
      LANDS.put(level, l);
      return l;
   }

   /** The settlement whose land {@code pos} is in (of those reaching it, the one whose bell is nearest); null: the wild. */
   public static Realm.@Nullable Settlement at(ServerLevel level, BlockPos pos) {
      List<Realm.Settlement> here = lands(level).reach().get(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4));
      if (here == null) {
         return null;
      }

      Realm.Settlement best = null;
      double bestD = Double.MAX_VALUE;
      for (Realm.Settlement s : here) {
         if (Math.abs(s.bell().getY() - pos.getY()) >= DEPTH) {
            continue;
         }

         double dx = s.bell().getX() - pos.getX();
         double dz = s.bell().getZ() - pos.getZ();
         double d = dx * dx + dz * dz;
         if (d < bestD) {
            bestD = d;
            best = s;
         }
      }

      return best;
   }

   /** How many chunks {@code s}'s land holds (as near as it is told: where its land and others' meet, half each). */
   public static int chunks(ServerLevel level, Realm.Settlement s) {
      int n = 0;
      for (Map.Entry<Long, List<Realm.Settlement>> e : lands(level).reach().entrySet()) {
         if (e.getValue().contains(s)) {
            BlockPos middle = new BlockPos(ChunkPos.getX(e.getKey()) * 16 + 8, s.bell().getY(), ChunkPos.getZ(e.getKey()) * 16 + 8);
            Realm.Settlement owner = at(level, middle);
            if (owner != null && owner.id().equals(s.id())) {
               n++;
            }
         }
      }

      return n;
   }

   // ---- plots

   /** The plot {@code pos} is in, if a player holds it. */
   public static @Nullable Plot plot(ServerLevel level, BlockPos pos) {
      long c = ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
      for (Plot p : saved(level).plots()) {
         if (p.chunk() == c) {
            return p;
         }
      }

      return null;
   }

   /** What a plot of {@code s}'s land costs {@code p}: by its size (more in a town, more again in the capital), half for a knight of its kingdom. */
   public static int price(ServerLevel level, Realm.Settlement s, Player p) {
      double price = Config.get.villages.plotPrice * switch (s.size()) {
         case "town" -> 1.5;
         case "city" -> 2.5;
         default -> 1.0;
      };
      if (Crown.isCapital(level, s)) {
         price *= 1.5;
      }

      if (Crown.knighted(level, s.realm(), p)) {
         price *= 0.5;
      }

      return Math.max(1, (int)Math.round(price));
   }

   /** Whether the chunk of {@code pos} has the village's own places in it (its homes, workplaces or bell): not to be sold. */
   static boolean lived(ServerLevel level, BlockPos pos) {
      int x = (pos.getX() >> 4) * 16;
      int z = (pos.getZ() >> 4) * 16;
      BlockPos middle = new BlockPos(x + 8, pos.getY(), z + 8);
      return level.getPoiManager().findAll(h -> h.is(PoiTypes.HOME) || h.is(PoiTypes.MEETING) || h.is(net.minecraft.tags.PoiTypeTags.ACQUIRABLE_JOB_SITE),
         b -> b.getX() >= x && b.getX() < x + 16 && b.getZ() >= z && b.getZ() < z + 16 && Math.abs(b.getY() - pos.getY()) <= 12, middle, 24,
         PoiManager.Occupancy.ANY).findAny().isPresent();
   }

   /** An offer of a plot: which, whose, for how much, by whom, till when. */
   record Offer(long chunk, UUID settlement, int price, UUID seller, long until) {
   }

   private static final Map<UUID, Offer> OFFERS = new HashMap<>();

   /** {@code p} is given the plot of {@code chunk}, of {@code s}'s land (tests, and a sale). */
   public static void grant(ServerLevel level, Realm.Settlement s, long chunk, Player p) {
      Saved saved = saved(level);
      List<Plot> plots = new ArrayList<>(saved.plots());
      plots.removeIf(x -> x.chunk() == chunk);
      plots.add(new Plot(chunk, p.getUUID(), p.getName().getString(), s.id()));
      save(level, plots, saved.posts());
   }

   // ---- telling of it, and selling it

   /**
    * What {@code v} says of land: whose this is, how far its settlement's reaches; asked for a plot, its price (or why
    * not); a plot offered, and taken (paid for). Null if it was not asked of land.
    */
   public static @Nullable String heard(ServerLevel level, Villager v, ServerPlayer p, String norm) {
      if (!on()) {
         return null;
      }

      String padded = " " + norm.trim() + " ";
      RandomSource r = v.getRandom();
      Realm.Settlement s = at(level, p.blockPosition());
      Offer offer = OFFERS.get(p.getUUID());
      long now = level.getGameTime();
      if (offer != null && now > offer.until()) {
         OFFERS.remove(p.getUUID());
         offer = null;
      }

      if (offer != null && offer.seller().equals(v.getUUID()) && Realm.has(padded, "yes", "deal", "sure", "ok", "okay", "agreed", "i ll take it",
         "ill take it", "done", "yes please", "lets do it")) {
         OFFERS.remove(p.getUUID());
         Realm.Settlement of = Realm.byId(level, offer.settlement());
         if (of == null) {
            return "Hm. Whose land was that again?";
         }

         int have = p.getInventory().clearOrCountMatchingItems(st -> st.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
         if (have < offer.price() && !p.getAbilities().instabuild) {
            return "You're " + (offer.price() - have) + " emerald" + (offer.price() - have == 1 ? "" : "s") + " short, " + p.getName().getString() + ".";
         }

         if (!p.getAbilities().instabuild) {
            p.getInventory().clearOrCountMatchingItems(st -> st.is(Items.EMERALD), offer.price(), p.inventoryMenu.getCraftSlots());
            p.containerMenu.broadcastChanges();
         }

         grant(level, of, offer.chunk(), p);
         v.getGossips().add(p.getUUID(), GossipType.TRADING, 4);
         Component news = Component.literal(p.getName().getString() + " now holds a plot of " + of.name() + "'s land.").withStyle(of.realm().colour);
         for (ServerPlayer o : level.players()) {
            if (o.distanceTo(v) < 48.0) {
               o.sendSystemMessage(news);
            }
         }

         return pick(r, "It's yours! Build well, " + p.getName().getString() + ".", "Done. Welcome to " + of.name() + ", neighbour!");
      }

      if (Realm.has(padded, "can i have some land", "can i have land", "can i buy land", "can i buy some land", "buy some land", "buy a plot",
         "buy this land", "buy this plot", "sell me land", "sell me some land", "sell me this land", "may i settle", "can i settle", "can i build here",
         "can i live here", "i want land", "i want some land", "a plot of land", "may i buy", "can i have this land")) {
         if (s == null) {
            return pick(r, "Out here? It's nobody's land. Build where you like.", "This is the wild, friend. Nobody's to sell it.");
         }

         Plot held = plot(level, p.blockPosition());
         if (held != null) {
            return held.owner().equals(p.getUUID()) ? "It's yours already!" : "That plot's " + held.name() + "'s. Ask them.";
         }

         if (lived(level, p.blockPosition())) {
            return pick(r, "Not here, that's where we live! Further from the houses, maybe.", "Here? Folk live here. Somewhere further out.");
         }

         if (v.getPlayerReputation(p) < 0 && !Crown.knighted(level, s.realm(), p)) {
            return pick(r, "Land? For you? No.", "We don't sell to the likes of you.");
         }

         int price = price(level, s, p);
         OFFERS.put(p.getUUID(), new Offer(ChunkPos.pack(p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4), s.id(), price, v.getUUID(),
            now + 1200L));
         return pick(r, "This plot? It's yours for " + price + " emerald" + (price == 1 ? "" : "s") + ". Deal?",
            "A plot of " + s.name() + "'s land... " + price + " emerald" + (price == 1 ? "" : "s") + ", and it's yours. Shall we shake on it?");
      }

      if (Realm.has(padded, "whose land", "who owns this", "who owns this land", "whose is this land", "is this your land", "whose plot")) {
         Plot held = plot(level, p.blockPosition());
         if (held != null) {
            return held.owner().equals(p.getUUID()) ? "Yours, of course!" : "That's " + held.name() + "'s plot. Bought it fair and square.";
         }

         return s == null ? pick(r, "Nobody's. It's the wild out here.", "Nobody's, as far as I know.")
            : "This is " + s.name() + "'s land, in " + s.realm().full() + ".";
      }

      if (Realm.has(padded, "where is the border", "wheres the border", "how far does your land", "how far does the land", "where does your land end",
         "how big is your land", "where does the land end", "how far is the border")) {
         Realm.Settlement home = Realm.of(level, v);
         if (home == null) {
            return "Land? We've no land to speak of.";
         }

         return home.name() + "'s land runs about " + reach(home) * 16 + " blocks out from the bell. Past the border posts, it's the wild"
            + (borders(level, home).isEmpty() ? "." : ", or " + String.join(" and ", borders(level, home)) + "'s.");
      }

      return null;
   }

   /** The other kingdoms {@code s}'s land borders on, by name ("Thornwald"). */
   static List<String> borders(ServerLevel level, Realm.Settlement s) {
      List<String> out = new ArrayList<>();
      for (List<Realm.Settlement> here : lands(level).reach().values()) {
         if (!here.contains(s)) {
            continue;
         }

         for (Realm.Settlement o : here) {
            if (o.realm() != s.realm() && !out.contains(o.realm().said)) {
               out.add(o.realm().said);
            }
         }
      }

      return out;
   }

   // ---- crossing

   /** Where each player was: the settlement's land (its id), its kingdom, and whether their own plot. */
   private static final Map<UUID, String[]> WHERE = new HashMap<>();
   /** What each player was last told of their crossing (tests). */
   public static final Map<UUID, String> TOLD = new HashMap<>();

   /** {@code p} where they are: crossing into the wild, over a border into another kingdom, onto their plot (told above their hotbar). */
   public static void cross(ServerLevel level, ServerPlayer p) {
      if (!on()) {
         return;
      }

      Realm.Settlement s = at(level, p.blockPosition());
      Plot plot = s == null ? null : plot(level, p.blockPosition());
      // (in the wild, whose country it is: the kingdoms hold the land between their settlements too)
      Realm.Kingdom country = s != null ? s.realm() : Regions.on() ? Regions.at(level, p.blockPosition()) : null;
      String[] now = {s == null ? "" : s.id().toString(), country == null ? "" : country.key, plot != null && plot.owner().equals(p.getUUID()) ? "own" : ""};
      String[] was = WHERE.put(p.getUUID(), now);
      if (was == null || java.util.Arrays.equals(was, now)) {
         return;
      }

      Component said = null;
      if (now[2].equals("own") && !was[2].equals("own")) {
         said = Component.literal("Your land, in " + s.name()).withStyle(ChatFormatting.GREEN);
      } else if (s == null && !was[0].isEmpty()) {
         Realm.Settlement left = Realm.byId(level, UUID.fromString(was[0]));
         said = Component.literal("Leaving " + (left == null ? "the settled lands" : left.name() + "'s land") + ": the wild"
            + (country == null ? "" : " of " + country.said)).withStyle(ChatFormatting.GRAY);
      } else if (s != null && !was[1].isEmpty() && !was[1].equals(now[1])) {
         said = Component.literal("Over the border, into " + s.realm().full()).withStyle(s.realm().colour);
      } else if (s == null && was[0].isEmpty() && country != null && !was[1].isEmpty() && !was[1].equals(now[1])) {
         said = Component.literal("Over the border: the wild of " + country.said).withStyle(country.colour);
      }

      if (said != null) {
         TOLD.put(p.getUUID(), said.getString());
         p.connection.send(new ClientboundSetActionBarTextPacket(said));
      }
   }

   public static void forget(ServerPlayer p) {
      WHERE.remove(p.getUUID());
      OFFERS.remove(p.getUUID());
      TOLD.remove(p.getUUID());
   }

   // ---- border posts

   /** Tests only: when set, only these settlements set border posts (the test world's arenas would have them everywhere). */
   public static java.util.@Nullable Set<UUID> POSTS_ONLY = null;

   /** Each kingdom's wood and colour, for its border posts. */
   static Block fence(Realm.Kingdom k) {
      return switch (k) {
         case THORNWALD, WHITECREST -> Blocks.SPRUCE_FENCE;
         case SUNREACH -> Blocks.JUNGLE_FENCE;
         case AMBERVALE -> Blocks.ACACIA_FENCE;
         default -> Blocks.OAK_FENCE;
      };
   }

   static Block banner(Realm.Kingdom k) {
      return switch (k) {
         case THORNWALD -> Blocks.BANNER.green();
         case WHITECREST -> Blocks.BANNER.lightBlue();
         case SUNREACH -> Blocks.BANNER.orange();
         case AMBERVALE -> Blocks.BANNER.red();
         default -> Blocks.BANNER.yellow();
      };
   }

   /**
    * Border posts for {@code s}: where a road (a path) crosses out of its land, in what of its edge is loaded, a fence post
    * with a banner of its kingdom beside the road, facing out (unless one stands there already). How many it set.
    */
   public static int posts(ServerLevel level, Realm.Settlement s) {
      if (!on() || !Config.get.villages.borderPosts || POSTS_ONLY != null && !POSTS_ONLY.contains(s.id())) {
         return 0;
      }

      int set = 0;
      int r = reach(s);
      int cx = s.bell().getX() >> 4;
      int cz = s.bell().getZ() >> 4;
      List<BlockPos> posts = new ArrayList<>(saved(level).posts());
      for (int dx = -r - 1; dx <= r + 1; dx++) {
         for (int dz = -r - 1; dz <= r + 1; dz++) {
            if (!level.hasChunk(cx + dx, cz + dz)) {
               continue;
            }

            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  int bx = (cx + dx) * 16 + x;
                  int bz = (cz + dz) * 16 + z;
                  BlockPos road = road(level, bx, bz, s.bell().getY());
                  if (road == null || !mine(level, s, road)) {
                     continue;
                  }

                  for (Direction out : Direction.Plane.HORIZONTAL) {
                     BlockPos next = road.relative(out);
                     BlockPos beyond = road(level, next.getX(), next.getZ(), road.getY());
                     if (beyond == null || mine(level, s, beyond)) {
                        continue;
                     }

                     // the road leaves its land here: a post beside it, unless one is near already
                     if (posts.stream().anyMatch(q -> q.distSqr(road) < 64.0)) {
                        continue;
                     }

                     BlockPos at = beside(level, road, out);
                     if (at == null) {
                        continue;
                     }

                     level.setBlock(at, fence(s.realm()).defaultBlockState(), 3);
                     level.setBlock(at.above(), banner(s.realm()).defaultBlockState().setValue(BannerBlock.ROTATION,
                        net.minecraft.world.level.block.state.properties.RotationSegment.convertToSegment(out)), 3);
                     posts.add(at.immutable());
                     set++;
                  }
               }
            }
         }
      }

      if (set > 0) {
         save(level, saved(level).plots(), posts);
      }

      return set;
   }

   /** Whether {@code pos} is in {@code s}'s land. */
   static boolean mine(ServerLevel level, Realm.Settlement s, BlockPos pos) {
      Realm.Settlement o = at(level, pos);
      return o != null && o.id().equals(s.id());
   }

   /** The road (a path block) at {@code x}, {@code z} near {@code near} up or down, as the ground; null if none. */
   static @Nullable BlockPos road(ServerLevel level, int x, int z, int near) {
      int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
      for (int y = Math.min(top, near + 8); y >= near - 8; y--) {
         BlockPos p = new BlockPos(x, y, z);
         if (level.getBlockState(p).is(Blocks.DIRT_PATH) && level.getBlockState(p.above()).isAir()) {
            return p;
         }
      }

      return null;
   }

   /** A place beside the road at {@code road} (crossing out {@code out}) for a post: firm ground, room above, off the road. */
   static @Nullable BlockPos beside(ServerLevel level, BlockPos road, Direction out) {
      for (Direction side : List.of(out.getClockWise(), out.getCounterClockWise())) {
         for (int k = 1; k <= 2; k++) {
            BlockPos ground = road.relative(side, k);
            for (int dy = 1; dy >= -1; dy--) {
               BlockPos g = ground.above(dy);
               BlockState below = level.getBlockState(g);
               if (below.is(Blocks.DIRT_PATH) || below.getCollisionShape(level, g).isEmpty()) {
                  continue;
               }

               BlockPos at = g.above();
               if ((level.getBlockState(at).isAir() || level.getBlockState(at).canBeReplaced()) && level.getBlockState(at.above()).isAir()
                  && level.getBlockState(at).getFluidState().isEmpty()) {
                  return at;
               }
            }
         }
      }

      return null;
   }

   // ---- minding what is theirs

   /** Each player's vandalism of each settlement lately: how often, and when last. */
   private static final Map<UUID, Map<UUID, long[]>> BROKE = new HashMap<>();
   /** Who each settlement holds a vandal (tests, and the ledger). */
   public static final Map<UUID, java.util.Set<UUID>> VANDALS = new HashMap<>();

   /** Whether {@code state} is something made (of a building), not of the land: what a village minds being broken. */
   static boolean made(BlockState state) {
      if (state.is(BlockTags.CROPS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)) {
         return false;
      }

      if (state.is(BlockTags.PLANKS) || state.is(BlockTags.STAIRS) || state.is(BlockTags.SLABS) || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS)
         || state.is(BlockTags.FENCES) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.WALLS) || state.is(BlockTags.BEDS) || state.is(BlockTags.WOOL)
         || state.is(BlockTags.WOOL_CARPETS) || state.is(BlockTags.BANNERS) || state.is(BlockTags.ALL_SIGNS) || state.is(BlockTags.ANVIL)) {
         return true;
      }

      Block b = state.getBlock();
      return b == Blocks.GLASS || b == Blocks.GLASS_PANE || b == Blocks.BELL || b == Blocks.LANTERN || b == Blocks.TORCH || b == Blocks.WALL_TORCH
         || b == Blocks.CHEST || b == Blocks.BARREL || b == Blocks.BOOKSHELF || b == Blocks.COBBLESTONE || b == Blocks.STONE_BRICKS || b == Blocks.BRICKS
         || b == Blocks.SMOOTH_SANDSTONE || b == Blocks.CUT_SANDSTONE || b == Blocks.CRAFTING_TABLE || b == Blocks.FURNACE || b == Blocks.FLOWER_POT
         || b == Blocks.TERRACOTTA || b == Blocks.HAY_BLOCK || b == Blocks.MOSSY_COBBLESTONE || b == Blocks.SMOOTH_STONE;
   }

   /** Whether {@code pos} is of the village's buildings: near its homes, workplaces or bell. */
   static boolean village(ServerLevel level, BlockPos pos) {
      return level.getPoiManager().findAll(h -> h.is(PoiTypes.HOME) || h.is(PoiTypes.MEETING) || h.is(net.minecraft.tags.PoiTypeTags.ACQUIRABLE_JOB_SITE),
         b -> true, pos, 12, PoiManager.Occupancy.ANY).findAny().isPresent();
   }

   /**
    * {@code p} broke {@code state} at {@code pos}: if it is of a settlement's buildings, in its land (not their own plot),
    * and its people saw it, they mind: told off, thought the worse of; again and again, and the whole settlement holds them
    * a vandal.
    */
   public static void broke(ServerLevel level, ServerPlayer p, BlockPos pos, BlockState state) {
      if (!on() || p.isCreative() || p.isSpectator() || !made(state)) {
         return;
      }

      Realm.Settlement s = at(level, pos);
      if (s == null) {
         return;
      }

      Plot plot = plot(level, pos);
      if (plot != null && plot.owner().equals(p.getUUID()) || !village(level, pos) && !state.is(Blocks.BELL)) {
         return;
      }

      List<Villager> saw = level.getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(16.0, 6.0, 16.0), v -> v.isAlive() && !v.isSleeping()
         && v.hasLineOfSight(p) && ours(level, s, v));
      if (saw.isEmpty()) {
         return;
      }

      long now = level.getGameTime();
      long[] tally = BROKE.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).computeIfAbsent(s.id(), k -> new long[] {0L, now});
      if (now - tally[1] > 6000L) {
         tally[0] = 0L;
      }

      tally[0]++;
      tally[1] = now;
      RandomSource r = p.getRandom();
      boolean vandal = tally[0] >= 3;
      for (Villager v : saw) {
         v.getGossips().add(p.getUUID(), GossipType.MINOR_NEGATIVE, 10);
      }

      Villager first = saw.getFirst();
      if (vandal && VANDALS.computeIfAbsent(s.id(), k -> new java.util.HashSet<>()).add(p.getUUID())) {
         // the whole settlement turns against them
         for (Villager v : level.getEntitiesOfClass(Villager.class, first.getBoundingBox().inflate(reach(s) * 16.0, DEPTH, reach(s) * 16.0),
            v -> v.isAlive() && ours(level, s, v))) {
            v.getGossips().add(p.getUUID(), GossipType.MAJOR_NEGATIVE, 20);
         }

         Speech.force(first, Net.SHOUT, Component.literal(pick(r, "Vandal! Get out of " + s.name() + "!", "That's it! Everyone, it's a vandal!")), 70, 0);
         Component news = Component.literal(s.name() + " holds " + p.getName().getString() + " a vandal.").withStyle(ChatFormatting.RED);
         for (ServerPlayer o : level.players()) {
            if (o.distanceTo(first) < 64.0) {
               o.sendSystemMessage(news);
            }
         }
      } else if (!Speech.spokeWithin(first, 60)) {
         Speech.force(first, Net.SHOUT, Component.literal(pick(r, "Hey! That's " + s.name() + "'s!", "Stop that! We built that!",
            "What do you think you're doing?!")), 60, 0);
      }
   }

   /** Whether {@code v} is of {@code s}. */
   static boolean ours(ServerLevel level, Realm.Settlement s, Villager v) {
      Realm.Settlement of = Realm.of(level, v);
      return of != null && of.id().equals(s.id());
   }

   /** Whether {@code s} holds {@code p} a vandal. */
   public static boolean vandal(Realm.Settlement s, Player p) {
      return VANDALS.getOrDefault(s.id(), java.util.Set.of()).contains(p.getUUID());
   }

   // ---- /wildminds land

   /** Where the player asking is: whose land, of what kingdom, how big, how far to its edge; their plot; or the wild. */
   public static int show(net.minecraft.commands.CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      BlockPos at = BlockPos.containing(source.getPosition());
      Realm.Settlement s = at(level, at);
      if (s == null) {
         Realm.Settlement near = null;
         double best = Double.MAX_VALUE;
         for (Realm.Settlement o : Realm.settlements(level)) {
            double d = o.bell().distSqr(at);
            if (d < best) {
               best = d;
               near = o;
            }
         }

         Realm.Settlement nearest = near;
         Realm.Kingdom country = Regions.on() ? Regions.at(level, at) : null;
         source.sendSuccess(() -> Component.literal("The wild: nobody's land" + (country == null ? "." : ", in " + country.full() + "'s country."))
            .withStyle(ChatFormatting.GRAY).append(nearest == null ? Component.empty()
            : Component.literal(" The nearest settlement is " + nearest.name() + ", " + (int)Math.sqrt(nearest.bell().distSqr(at)) + " blocks "
            + direction(at, nearest.bell()) + ".").withStyle(ChatFormatting.DARK_GRAY)), false);
         return 0;
      }

      Plot plot = plot(level, at);
      int edge = reach(s) * 16 - (int)Math.sqrt(Math.pow(s.bell().getX() - at.getX(), 2) + Math.pow(s.bell().getZ() - at.getZ(), 2));
      source.sendSuccess(() -> Component.literal(s.name() + "'s land").withStyle(s.realm().colour)
         .append(Component.literal(", " + sized(s.size()) + " of " + s.realm().full() + (Crown.isCapital(level, s) ? " (its capital)" : "") + ": "
            + chunks(level, s) + " chunks, reaching " + reach(s) * 16 + " blocks from its bell; its edge about " + Math.max(0, edge) + " blocks from here.")
            .withStyle(ChatFormatting.GRAY)), false);
      if (plot != null) {
         source.sendSuccess(() -> Component.literal(source.getEntity() != null && plot.owner().equals(source.getEntity().getUUID()) ? "This plot is yours."
            : "This plot is " + plot.name() + "'s.").withStyle(ChatFormatting.GREEN), false);
      }

      return 1;
   }

   static String sized(String size) {
      return com.wildminds.job.Products.article(size) + " " + size;
   }

   /** Which way {@code to} lies from {@code from}, by the compass ("north", "south-east" said as "southeast"). */
   public static String direction(BlockPos from, BlockPos to) {
      double dx = to.getX() - from.getX();
      double dz = to.getZ() - from.getZ();
      if (Math.abs(dx) > Math.abs(dz) * 2) {
         return dx > 0 ? "east" : "west";
      }

      if (Math.abs(dz) > Math.abs(dx) * 2) {
         return dz > 0 ? "south" : "north";
      }

      return (dz > 0 ? "south" : "north") + (dx > 0 ? "east" : "west");
   }

   static String pick(RandomSource r, String... lines) {
      return lines[r.nextInt(lines.length)];
   }

   /** The plots of a world (tests, the ledger). */
   public static List<Plot> plots(ServerLevel level) {
      return saved(level).plots();
   }

   /** Tests: the plot of {@code chunk} given back; and {@code s} forgets who it held a vandal. */
   public static void unplot(ServerLevel level, long chunk) {
      Saved saved = saved(level);
      List<Plot> plots = new ArrayList<>(saved.plots());
      plots.removeIf(x -> x.chunk() == chunk);
      save(level, plots, saved.posts());
   }

   public static void pardon(Realm.Settlement s) {
      VANDALS.remove(s.id());
      for (Map<UUID, long[]> m : BROKE.values()) {
         m.remove(s.id());
      }
   }

   /** Tests: the plots, posts and vandals of the world forgotten (the test world is kept from one run to the next). */
   public static void forgetAll(ServerLevel level) {
      level.setAttached(LAND, new Saved(List.of(), List.of()));
      VANDALS.clear();
      BROKE.clear();
      OFFERS.clear();
   }
}
