package com.wildminds.folk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * Landmarks: places a player marks for the Wild Folk with a landmark stone ("Cafe Coco", "The Old Library"). Each has a
 * name (the stone's, if named at an anvil, else its kind's) and a kind, chosen by using the stone. The Wild Folk know the
 * landmarks about them: they spend idle hours there (Pastime), say what they think of them, and the language model is
 * told of them, so they can be asked the way.
 */
public final class Landmarks {
   /** The kinds of place, each with what is said of it there and what the Wild Folk do there. */
   public enum Kind implements StringRepresentable {
      HOME("home", "a home"),
      CAFE("cafe", "a cafe"),
      TAVERN("tavern", "a tavern"),
      BAKERY("bakery", "a bakery"),
      LIBRARY("library", "a library"),
      MARKET("market", "a market"),
      PARK("park", "a park"),
      GARDEN("garden", "a garden"),
      ARMORY("armory", "an armory"),
      HOSPITAL("hospital", "a hospital"),
      MONUMENT("monument", "a monument"),
      VIEWPOINT("viewpoint", "a viewpoint"),
      FARM("farm", "a farm"),
      BEACH("beach", "a beach"),
      WORKSHOP("workshop", "a workshop"),
      GALLERY("gallery", "an art gallery"),
      BARN("barn", "a barn"),
      BUTCHER("butcher", "a butcher's shop"),
      HOTEL("hotel", "a hotel"),
      JUNKYARD("junkyard", "a junkyard"),
      MOB_GRINDER("mob_grinder", "a mob grinder");

      public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
      final String id;
      public final String a;

      Kind(String id, String a) {
         this.id = id;
         this.a = a;
      }

      @Override
      public String getSerializedName() {
         return this.id;
      }

      public String label() {
         StringBuilder s = new StringBuilder();
         for (String w : this.id.split("_")) {
            s.append(s.isEmpty() ? "" : " ").append(w.substring(0, 1).toUpperCase(Locale.ROOT)).append(w.substring(1));
         }

         return s.toString();
      }

      Kind next() {
         return values()[(this.ordinal() + 1) % values().length];
      }
   }

   /**
    * A landmark. {@code music} is the tune a musician has taught it: "" for the one its kind gets, the name of one of the
    * tunes (Music), or "off" for none.
    */
   public record Landmark(BlockPos pos, String name, Kind kind, String music) {
      static final Codec<Landmark> CODEC = RecordCodecBuilder.create(i -> i.group(
         BlockPos.CODEC.fieldOf("pos").forGetter(Landmark::pos),
         Codec.STRING.fieldOf("name").forGetter(Landmark::name),
         Kind.CODEC.fieldOf("kind").forGetter(Landmark::kind),
         Codec.STRING.optionalFieldOf("music", "").forGetter(Landmark::music)
      ).apply(i, Landmark::new));

      public Landmark(BlockPos pos, String name, Kind kind) {
         this(pos, name, kind, "");
      }

      public Landmark withMusic(String music) {
         return new Landmark(this.pos, this.name, this.kind, music);
      }
   }

   public static final AttachmentType<List<Landmark>> SAVED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath("wildminds", "landmarks"),
      b -> b.persistent(Landmark.CODEC.listOf()));
   /** How far about them the Wild Folk know a landmark. */
   public static final double KNOWN = 96.0;

   public static final Identifier ID = Identifier.fromNamespaceAndPath("wildminds", "landmark");
   public static final Block LANDMARK = Registry.register(BuiltInRegistries.BLOCK, ID, new LandmarkBlock(BlockBehaviour.Properties.of()
      .mapColor(MapColor.COLOR_GRAY).strength(1.5F, 6.0F).sound(SoundType.METAL).lightLevel(s -> 10).noOcclusion().setId(ResourceKey.create(Registries.BLOCK, ID))));
   public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(LANDMARK,
      new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix()));

   private Landmarks() {
   }

   public static void init() {
      java.util.Objects.requireNonNull(SAVED);
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Open.TYPE, Open.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(Open.TYPE, (o, ctx) -> named(ctx.player(), o));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.insertAfter(Items.LECTERN, ITEM));
   }

   /** A landmark's naming screen: sent to the player who used the stone, and back with the name and kind they chose. */
   public record Open(BlockPos pos, String name, Kind kind) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(Identifier.fromNamespaceAndPath("wildminds", "landmark"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Open::pos,
         ByteBufCodecs.stringUtf8(NAME_LENGTH), Open::name, ByteBufCodecs.VAR_INT.map(i -> Kind.values()[Math.floorMod(i, Kind.values().length)], Kind::ordinal),
         Open::kind, Open::new);

      @Override
      public Type<Open> type() {
         return TYPE;
      }
   }

   public static final int NAME_LENGTH = 32;

   static void open(ServerPlayer p, BlockPos pos, Kind kind) {
      Landmark mark = at(p.level(), pos);
      ServerPlayNetworking.send(p, new Open(pos, mark != null ? mark.name() : "", mark != null ? mark.kind() : kind));
   }

   /** What a player chose on the naming screen, if they are still by the stone. */
   static void named(ServerPlayer p, Open o) {
      ServerLevel level = p.level();
      BlockState state = level.getBlockState(o.pos());
      if (!state.is(LANDMARK) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(o.pos())) > 64.0 || !p.mayBuild()) {
         return;
      }

      String name = o.name().strip();
      if (name.length() > NAME_LENGTH) {
         name = name.substring(0, NAME_LENGTH);
      }
      if (name.isEmpty()) {
         name = "the " + o.kind().label();
      }

      level.setBlock(o.pos(), state.setValue(LandmarkBlock.KIND, o.kind()), Block.UPDATE_ALL);
      Landmark was = at(level, o.pos());
      put(level, new Landmark(o.pos(), name, o.kind(), was != null ? was.music() : ""));
      level.playSound(null, o.pos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.3F);
      p.sendOverlayMessage(Component.translatable("block.wildminds.landmark.is", name, o.kind().label()));
   }

   public static List<Landmark> all(ServerLevel level) {
      return level.getAttachedOrElse(SAVED, List.of());
   }

   public static @Nullable Landmark at(ServerLevel level, BlockPos pos) {
      return all(level).stream().filter(l -> l.pos().equals(pos)).findFirst().orElse(null);
   }

   public static void put(ServerLevel level, Landmark mark) {
      List<Landmark> all = new ArrayList<>(all(level));
      all.removeIf(l -> l.pos().equals(mark.pos()));
      all.add(mark);
      level.setAttached(SAVED, List.copyOf(all));
   }

   static void remove(ServerLevel level, BlockPos pos) {
      List<Landmark> all = new ArrayList<>(all(level));
      if (all.removeIf(l -> l.pos().equals(pos))) {
         level.setAttached(SAVED, List.copyOf(all));
      }
   }

   /** The landmarks known about {@code pos}, nearest first. */
   public static List<Landmark> near(ServerLevel level, BlockPos pos, double reach) {
      return all(level).stream().filter(l -> l.pos().distSqr(pos) <= reach * reach)
         .sorted(Comparator.comparingDouble(l -> l.pos().distSqr(pos))).toList();
   }

   /** Which way {@code to} lies from {@code from}, as a person says it ("just here", "north", "east"...). */
   public static String way(BlockPos from, BlockPos to) {
      int dx = to.getX() - from.getX();
      int dz = to.getZ() - from.getZ();
      if (dx * dx + dz * dz < 64) {
         return "right here";
      }

      String ns = dz < -Math.abs(dx) / 2 ? "north" : dz > Math.abs(dx) / 2 ? "south" : "";
      String ew = dx > Math.abs(dz) / 2 ? "east" : dx < -Math.abs(dz) / 2 ? "west" : "";
      return (int)Math.sqrt(dx * dx + dz * dz) + " blocks " + ns + ew;
   }

   /** What the language model is told: the places about it, and which way. */
   public static String persona(ServerLevel level, Villager v) {
      if (!(v instanceof WildFolk)) {
         return "";
      }

      List<Landmark> near = near(level, v.blockPosition(), KNOWN);
      if (near.isEmpty()) {
         return "";
      }

      StringBuilder s = new StringBuilder("Places you know nearby (players named them; you like visiting them):");
      for (Landmark l : near.subList(0, Math.min(6, near.size()))) {
         s.append(" ").append(l.name()).append(" (").append(l.kind().a).append(", ").append(way(v.blockPosition(), l.pos())).append(");");
      }

      return s.append("\n").toString();
   }
}
