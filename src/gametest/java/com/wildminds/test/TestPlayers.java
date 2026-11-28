package com.wildminds.test;

import com.mojang.authlib.GameProfile;
import com.wildminds.test.mixin.MovePacketAccess;
import io.netty.channel.ChannelHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Test players. Vanilla's {@code GameTestHelper.makeMockServerPlayerInLevel()} always reports CREATIVE from
 * {@code gameMode()} (verified in the 26.2 bytecode), which silently exempts it from anything that spares creative
 * players. This builds the same in-level player the same way, but in a real game mode, with its client marked loaded and
 * its chunk view where it stands, so it tracks (and is sent) what a real player there would be.
 */
public final class TestPlayers {
   /** Each test player's connection channel: what the server sends it stays there to be read ({@link #payloads}). */
   private static final Map<UUID, EmbeddedChannel> CHANNELS = new ConcurrentHashMap<>();

   private TestPlayers() {
   }

   /**
    * The custom payloads (Sigmund's packets among them) sent to a test player since the last call, oldest first. The
    * test connection has no encoder, so the server's packets wait in its channel as they were sent.
    */
   public static List<net.minecraft.network.protocol.common.custom.CustomPacketPayload> payloads(ServerPlayer player) {
      List<net.minecraft.network.protocol.common.custom.CustomPacketPayload> out = new ArrayList<>();
      EmbeddedChannel channel = CHANNELS.get(player.getUUID());
      if (channel == null) {
         return out;
      }

      // the server holds back flushing during its tick: what was written is only readable once flushed
      channel.flushOutbound();
      Object message;
      while ((message = channel.readOutbound()) != null) {
         if (message instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket packet) {
            out.add(packet.payload());
         }
      }

      return out;
   }

   public static ServerPlayer inLevel(GameTestHelper helper, GameType mode, double x, double y, double z) {
      return inLevel(helper, mode, x, y, z, "test-player");
   }

   /** The same, with its own name (for a test that reads log lines about its player while other tests run). */
   public static ServerPlayer inLevel(GameTestHelper helper, GameType mode, double x, double y, double z, String name) {
      ServerLevel level = helper.getLevel();
      CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
      ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
      Connection connection = new Connection(PacketFlow.SERVERBOUND);
      CHANNELS.put(cookie.gameProfile().id(), new EmbeddedChannel(new ChannelHandler[]{connection}));
      level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
      player.setGameMode(mode);
      Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
      player.snapTo(pos.x, pos.y, pos.z);
      player.setYRot(0.0F);
      player.setXRot(0.0F);
      // a real player's connection moves its chunk view each tick; this one is never ticked, so place the view here, or
      // the player sees (tracks) nothing near the test and receives none of what is sent to those watching
      level.getChunkSource().move(player);
      MovePacketAccess access = (MovePacketAccess)player.connection;
      access.wildmindstest$markClientLoaded();
      access.wildmindstest$setAwaitingPositionFromClient(null);
      return player;
   }

   /** {@code p} uses the block at {@code pos} with {@code stack} in hand (crouching, or not), as a player would. */
   public static void use(ServerPlayer p, BlockPos pos, net.minecraft.world.item.ItemStack stack, boolean crouch) {
      p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
      p.setShiftKeyDown(crouch);
      p.gameMode.useItemOn(p, p.level(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
         new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
      p.setShiftKeyDown(false);
   }
}
