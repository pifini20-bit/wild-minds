package com.wildminds.smithing;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Opens the forge planner and validates every client selection against a short-lived server session. */
public final class SmithingTableNet {
   private SmithingTableNet() {}
   private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();
   private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("wildminds", path); }

   public record Open(long token, BlockPos pos, int selected, List<String> forms, List<String> previews, String materialName) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("smithing_open"));
      static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((b, p) -> {
         b.writeLong(p.token); b.writeBlockPos(p.pos); b.writeVarInt(p.selected); b.writeVarInt(p.forms.size());
         p.forms.forEach(b::writeUtf); p.previews.forEach(b::writeUtf); b.writeUtf(p.materialName);
      }, b -> {
         long token = b.readLong(); BlockPos pos = b.readBlockPos(); int selected = b.readVarInt(); int n = b.readVarInt();
         if (n < 1 || n > 64) throw new IllegalArgumentException("Invalid forge form count " + n);
         var forms = new java.util.ArrayList<String>(n); for (int i=0;i<n;i++) forms.add(b.readUtf());
         var previews = new java.util.ArrayList<String>(n); for (int i=0;i<n;i++) previews.add(b.readUtf());
         return new Open(token, pos, selected, List.copyOf(forms), List.copyOf(previews), b.readUtf());
      });
      @Override public Type<Open> type() { return TYPE; }
   }
   public record Action(long token, int form, boolean forge) implements CustomPacketPayload {
      public static final Type<Action> TYPE = new Type<>(id("smithing_action"));
      static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.of((b,p) -> { b.writeLong(p.token); b.writeVarInt(p.form); b.writeBoolean(p.forge); }, b -> new Action(b.readLong(), b.readVarInt(), b.readBoolean()));
      @Override public Type<Action> type() { return TYPE; }
   }
   private record Session(long token, BlockPos pos) {}

   public static void init() {
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (packet, context) -> handle(context.player(), packet));
   }
   public static void open(ServerPlayer player, BlockPos pos) {
      if (!player.mayBuild() || player.isSpectator() || !player.level().mayInteract(player, pos)
         || !player.level().getBlockState(pos).is(Blocks.SMITHING_TABLE) || !ServerPlayNetworking.canSend(player, Open.TYPE)) return;
      long token = player.getRandom().nextLong();
      SESSIONS.put(player, new Session(token, pos.immutable()));
      ServerPlayNetworking.send(player, new Open(token, pos.immutable(), PlayerSmithing.selectedIndex(player), PlayerSmithing.formNames(), PlayerSmithing.previews(player), PlayerSmithing.heldMaterialName(player)));
   }
   private static void handle(ServerPlayer player, Action action) {
      Session session = SESSIONS.get(player);
      if (session == null || session.token != action.token()) return;
      SESSIONS.remove(player);
      if (!player.isAlive() || !player.mayBuild() || player.isSpectator() || !player.isWithinBlockInteractionRange(session.pos, 0)
         || !player.level().mayInteract(player, session.pos) || !player.level().getBlockState(session.pos).is(Blocks.SMITHING_TABLE)) return;
      if (action.form() < 0 || action.form() >= PlayerSmithing.formNames().size()) return;
      PlayerSmithing.select(player, action.form());
      if (action.forge()) PlayerSmithing.beginFromTable(player.level(), player, session.pos);
      else player.sendOverlayMessage(Component.literal("Pattern set to " + PlayerSmithing.formNames().get(action.form()) + "."));
   }
}
