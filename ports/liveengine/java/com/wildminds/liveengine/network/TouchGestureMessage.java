package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import com.wildminds.liveengine.body.touch.TouchState;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;
import com.wildminds.liveengine.ride.touch.TouchGestures;

public class TouchGestureMessage {
   private final int playerId;
   private final TouchState.Gesture gesture;

   public TouchGestureMessage(int playerId, TouchState.Gesture gesture) {
      this.playerId = playerId;
      this.gesture = gesture;
   }

   public int playerId() {
      return this.playerId;
   }

   public TouchState.Gesture gesture() {
      return this.gesture;
   }

   public static void show(Player player, TouchState.Gesture gesture) {
      TouchState.set(player.getUUID(), false, gesture);
      FaunaNetwork.sendToClientsTrackingAndSelf(new TouchGestureMessage(player.getId(), gesture), player);
   }

   public static void encode(TouchGestureMessage msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.playerId);
      buf.writeEnum(msg.gesture);
   }

   public static TouchGestureMessage decode(FriendlyByteBuf buf) {
      return new TouchGestureMessage(buf.readVarInt(), (TouchState.Gesture)buf.readEnum(TouchState.Gesture.class));
   }

   public static void handle(TouchGestureMessage msg, PacketContext ctx) {
      ctx.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            TouchGestures.accept(msg);
         }
      });
   }
}
