package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.chassis.component.interaction.HoldMark;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;
import com.wildminds.liveengine.ride.touch.HandHold;

public class HoldMarkMessage {
   private final int bodyId;
   private final HoldMark mark;

   public HoldMarkMessage(int bodyId, HoldMark mark) {
      this.bodyId = bodyId;
      this.mark = mark;
   }

   public int bodyId() {
      return this.bodyId;
   }

   public HoldMark mark() {
      return this.mark;
   }

   public static void encode(HoldMarkMessage msg, FriendlyByteBuf buf) {
      buf.writeVarInt(msg.bodyId);
      buf.writeEnum(msg.mark);
   }

   public static HoldMarkMessage decode(FriendlyByteBuf buf) {
      return new HoldMarkMessage(buf.readVarInt(), (HoldMark)buf.readEnum(HoldMark.class));
   }

   public static void handle(HoldMarkMessage msg, PacketContext ctx) {
      ctx.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            HandHold.mark(msg.bodyId(), msg.mark());
         }
      });
   }
}
