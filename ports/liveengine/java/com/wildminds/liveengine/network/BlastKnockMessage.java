package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.attack.client.BlastKnock;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.net.PacketContext;

public class BlastKnockMessage {
   private final float x;
   private final float y;
   private final float z;

   public BlastKnockMessage(Vec3 knock) {
      this((float)knock.x, (float)knock.y, (float)knock.z);
   }

   private BlastKnockMessage(float x, float y, float z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public static void encode(BlastKnockMessage msg, FriendlyByteBuf buf) {
      buf.writeFloat(msg.x);
      buf.writeFloat(msg.y);
      buf.writeFloat(msg.z);
   }

   public static BlastKnockMessage decode(FriendlyByteBuf buf) {
      return new BlastKnockMessage(buf.readFloat(), buf.readFloat(), buf.readFloat());
   }

   public static void handle(BlastKnockMessage msg, PacketContext ctx) {
      ctx.enqueueWork(() -> {
         if (Services.platform().isClient()) {
            BlastKnock.apply(msg.x, msg.y, msg.z);
         }
      });
   }
}
