package com.wildminds.village;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * The realm's map: the land about a player as a kingdom's mapmaker would draw it. Sea and rivers, mountains, forests, sand
 * and snow; each kingdom's country ({@link Regions}) washed in its colour and named, the land its settlements hold coloured
 * deeper; its settlements by their rank, the capital crowned; the trade routes laid so far;
 * camps, ruins and landmarks. Opened with the Realm Map (a compass and paper) or /wildminds map; drawn by the client.
 */
public final class RealmMap {
   /** Blocks each way from the player the map shows. */
   public static final int RADIUS = 1024;
   /** Blocks a cell of it is (a chunk). */
   public static final int CELL = 16;
   public static final byte PLAIN = 0;
   public static final byte WATER = 1;
   public static final byte MOUNTAIN = 2;
   public static final byte FOREST = 3;
   public static final byte SAND = 4;
   public static final byte SNOW = 5;

   /** A settlement on the map. */
   public record Place(int x, int z, String name, byte kingdom, byte rank, boolean capital) {
   }

   /** A route on the map: its trail, and whether it is laid all the way. */
   public record Road(int[] trail, boolean done) {
   }

   /** A camp (1), a ruin (2) or a landmark (0) on the map, and whether it is cleared. */
   public record Mark(int x, int z, byte kind, boolean cleared) {
   }

   /**
    * The map: its corner (x0, z0) and size in cells; each cell a byte: its land (bits 0-2), the kingdom whose country it is
    * (bits 3-5: 0 none, 1-5 by the kingdoms' order), held by a settlement (bit 6); the player where they stand.
    */
   public record Data(int x0, int z0, int w, int h, byte[] cells, List<Place> places, List<Road> roads, List<Mark> marks, int px, int pz)
      implements CustomPacketPayload {
      public static final Type<Data> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wildminds", "realm_map"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Data> CODEC = StreamCodec.of((buf, d) -> {
         buf.writeInt(d.x0);
         buf.writeInt(d.z0);
         buf.writeVarInt(d.w);
         buf.writeVarInt(d.h);
         buf.writeByteArray(d.cells);
         buf.writeVarInt(d.places.size());
         for (Place p : d.places) {
            buf.writeInt(p.x);
            buf.writeInt(p.z);
            buf.writeUtf(p.name, 64);
            buf.writeByte(p.kingdom);
            buf.writeByte(p.rank);
            buf.writeBoolean(p.capital);
         }

         buf.writeVarInt(d.roads.size());
         for (Road r : d.roads) {
            buf.writeVarIntArray(r.trail);
            buf.writeBoolean(r.done);
         }

         buf.writeVarInt(d.marks.size());
         for (Mark m : d.marks) {
            buf.writeInt(m.x);
            buf.writeInt(m.z);
            buf.writeByte(m.kind);
            buf.writeBoolean(m.cleared);
         }

         buf.writeInt(d.px);
         buf.writeInt(d.pz);
      }, buf -> {
         int x0 = buf.readInt();
         int z0 = buf.readInt();
         int w = buf.readVarInt();
         int h = buf.readVarInt();
         byte[] cells = buf.readByteArray(1 << 20);
         List<Place> places = new ArrayList<>();
         for (int i = buf.readVarInt(); i > 0; i--) {
            places.add(new Place(buf.readInt(), buf.readInt(), buf.readUtf(64), buf.readByte(), buf.readByte(), buf.readBoolean()));
         }

         List<Road> roads = new ArrayList<>();
         for (int i = buf.readVarInt(); i > 0; i--) {
            roads.add(new Road(buf.readVarIntArray(1 << 16), buf.readBoolean()));
         }

         List<Mark> marks = new ArrayList<>();
         for (int i = buf.readVarInt(); i > 0; i--) {
            marks.add(new Mark(buf.readInt(), buf.readInt(), buf.readByte(), buf.readBoolean()));
         }

         return new Data(x0, z0, w, h, cells, places, roads, marks, buf.readInt(), buf.readInt());
      });

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static Item ITEM;

   private RealmMap() {
   }

   public static void init() {
      net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(Data.TYPE, Data.CODEC);
      Identifier id = Identifier.fromNamespaceAndPath("wildminds", "realm_map");
      ITEM = Registry.register(BuiltInRegistries.ITEM, id, new MapItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(out -> out.insertAfter(Items.MAP, ITEM));
   }

   /** The Realm Map: used, it opens to the land about its holder. */
   static final class MapItem extends Item {
      MapItem(Properties properties) {
         super(properties);
      }

      @Override
      public InteractionResult use(Level level, Player player, InteractionHand hand) {
         if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            send(sl, sp);
         }

         return InteractionResult.SUCCESS;
      }
   }

   /** The map about {@code p}, sent to them (their client opens it). */
   public static int send(ServerLevel level, ServerPlayer p) {
      if (!ServerPlayNetworking.canSend(p, Data.TYPE)) {
         return 0;
      }

      ServerPlayNetworking.send(p, of(level, p.blockPosition()));
      return 1;
   }

   /** The map about {@code at}. */
   public static Data of(ServerLevel level, BlockPos at) {
      int cells = RADIUS * 2 / CELL;
      int x0 = (at.getX() >> 4 << 4) - RADIUS;
      int z0 = (at.getZ() >> 4 << 4) - RADIUS;
      byte[] out = new byte[cells * cells];
      for (int i = 0; i < cells; i++) {
         for (int j = 0; j < cells; j++) {
            int x = x0 + i * CELL + CELL / 2;
            int z = z0 + j * CELL + CELL / 2;
            BlockPos pos = new BlockPos(x, Math.max(level.getSeaLevel(), at.getY()), z);
            Holder<Biome> b = level.getBiome(pos);
            byte land = land(b);
            int kingdom = land == WATER ? 0 : Regions.on() ? Regions.at(level, x, z).ordinal() + 1 : country(b);
            boolean held = false;
            if (Land.on() && land != WATER) {
               Realm.Settlement s = Land.at(level, new BlockPos(x, at.getY(), z));
               if (s != null) {
                  kingdom = s.realm().ordinal() + 1;
                  held = true;
               }
            }

            out[j * cells + i] = (byte)(land | kingdom << 3 | (held ? 64 : 0));
         }
      }

      List<Place> places = new ArrayList<>();
      for (Realm.Settlement s : Realm.settlements(level)) {
         if (Math.abs(s.bell().getX() - at.getX()) <= RADIUS && Math.abs(s.bell().getZ() - at.getZ()) <= RADIUS) {
            places.add(new Place(s.bell().getX(), s.bell().getZ(), s.name(), (byte)(s.realm().ordinal() + 1),
               (byte)Math.max(0, java.util.Arrays.asList(Realm.RANKS).indexOf(s.rank())), Crown.on() && Crown.isCapital(level, s)));
         }
      }

      List<Road> roads = new ArrayList<>();
      if (Routes.on()) {
         for (Routes.Route r : Routes.routes(level)) {
            int[] trail = new int[r.trail().size() * 2];
            for (int k = 0; k < r.trail().size(); k++) {
               trail[k * 2] = r.trail().get(k).getX();
               trail[k * 2 + 1] = r.trail().get(k).getZ();
            }

            roads.add(new Road(trail, r.done()));
         }
      }

      List<Mark> marks = new ArrayList<>();
      if (Wilds.on()) {
         for (Wilds.Feature f : Wilds.features(level)) {
            byte kind = (byte)(Library.CAMP.equals(f.kind()) ? 1 : Library.RUIN.equals(f.kind()) ? 2 : 0);
            marks.add(new Mark(f.centre().getX(), f.centre().getZ(), kind, f.cleared()));
         }
      }

      return new Data(x0, z0, cells, cells, out, places, roads, marks, at.getX(), at.getZ());
   }

   /** What the land is, by its biome. */
   public static byte land(Holder<Biome> b) {
      if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_DEEP_OCEAN) || b.is(BiomeTags.IS_RIVER)) {
         return WATER;
      }

      if (b.is(BiomeTags.IS_MOUNTAIN) || b.is(Biomes.STONY_PEAKS) || b.is(Biomes.JAGGED_PEAKS) || b.is(Biomes.FROZEN_PEAKS)) {
         return MOUNTAIN;
      }

      if (b.is(Biomes.DESERT) || b.is(BiomeTags.IS_BADLANDS) || b.is(BiomeTags.IS_BEACH)) {
         return SAND;
      }

      if (b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.ICE_SPIKES) || b.is(Biomes.SNOWY_TAIGA) || b.is(Biomes.SNOWY_SLOPES) || b.is(Biomes.GROVE)) {
         return SNOW;
      }

      if (b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_JUNGLE) || b.is(Biomes.DARK_FOREST)) {
         return FOREST;
      }

      return PLAIN;
   }

   /** The kingdom whose kind of village the land grows (1-5, by the kingdoms' order), by its biome; 0 none. */
   public static int country(Holder<Biome> b) {
      if (b.is(BiomeTags.HAS_VILLAGE_DESERT)) {
         return Realm.Kingdom.SUNREACH.ordinal() + 1;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_SAVANNA)) {
         return Realm.Kingdom.AMBERVALE.ordinal() + 1;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_SNOWY)) {
         return Realm.Kingdom.WHITECREST.ordinal() + 1;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_TAIGA)) {
         return Realm.Kingdom.THORNWALD.ordinal() + 1;
      }

      if (b.is(BiomeTags.HAS_VILLAGE_PLAINS)) {
         return Realm.Kingdom.ALDERMERE.ordinal() + 1;
      }

      return 0;
   }
}
