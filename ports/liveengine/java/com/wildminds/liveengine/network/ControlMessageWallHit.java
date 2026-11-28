package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import com.wildminds.liveengine.body.BodyPlans;
import com.wildminds.liveengine.body.locomotion.RideTuning;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageWallHit {
   private final float severity;

   public ControlMessageWallHit(float severity) {
      this.severity = severity;
   }

   public static void encode(ControlMessageWallHit message, FriendlyByteBuf buffer) {
      buffer.writeFloat(message.severity);
   }

   public static ControlMessageWallHit decode(FriendlyByteBuf buffer) {
      return new ControlMessageWallHit(buffer.readFloat());
   }

   public static void handle(ControlMessageWallHit message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            float severity = Mth.clamp(message.severity, 0.0F, 2.5F);
            if (!(severity <= 0.0F)) {
               int hold = BodyPlans.pushOffTicks(body.animSpeciesId());
               body.wallHitPoseFor(hold + RideTuning.pushOffTicks(body));
            }
         }
      });
   }
}
