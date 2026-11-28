package com.wildminds.liveengine.network;

import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.platform.net.PacketContext;

public class RidePlaceMessage {
   @Nullable
   private final Vec3 place;

   public RidePlaceMessage(@Nullable Vec3 place) {
      this.place = place;
   }

   public static void encode(RidePlaceMessage message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.place != null);
      if (message.place != null) {
         buffer.writeDouble(message.place.x);
         buffer.writeDouble(message.place.y);
         buffer.writeDouble(message.place.z);
      }
   }

   public static RidePlaceMessage decode(FriendlyByteBuf buffer) {
      return !buffer.readBoolean() ? new RidePlaceMessage(null) : new RidePlaceMessage(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()));
   }

   public static void handle(RidePlaceMessage message, PacketContext context) {
      context.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(context.sender());
         if (body != null) {
            body.acceptRidePlace(message.place);
         }
      });
   }
}
