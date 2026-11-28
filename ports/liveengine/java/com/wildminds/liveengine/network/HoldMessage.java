package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import com.wildminds.liveengine.body.touch.TouchState;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.PettingComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class HoldMessage {
   private final int bodyId;
   private final boolean on;

   public HoldMessage(int bodyId, boolean on) {
      this.bodyId = bodyId;
      this.on = on;
   }

   public static void encode(HoldMessage msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.bodyId);
      buf.writeBoolean(msg.on);
   }

   public static HoldMessage decode(FriendlyByteBuf buf) {
      return new HoldMessage(buf.readVarInt(), buf.readBoolean());
   }

   public static void handle(HoldMessage msg, PacketContext ctx) {
      ctx.enqueueWork(() -> {
         ServerPlayer player = ctx.sender();
         if (player != null) {
            PettingComponent hands = player.level().getEntity(msg.bodyId) instanceof FaunaBase body ? body.componentRegistry.get(PettingComponent.class) : null;
            if (hands != null) {
               hands.hold(player, msg.on);
            } else if (!msg.on && TouchState.of(player) != TouchState.Gesture.NONE) {
               TouchGestureMessage.show(player, TouchState.Gesture.NONE);
            }
         }
      });
   }
}
