package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.body.data.CrippledFeature;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IncapacitationComponent;
import com.wildminds.liveengine.chassis.component.RiderInputComponent;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessageSprint {
   private final boolean isSprinting;

   public ControlMessageSprint(boolean isSprinting) {
      this.isSprinting = isSprinting;
   }

   public static void encode(ControlMessageSprint message, FriendlyByteBuf buffer) {
      buffer.writeBoolean(message.isSprinting);
   }

   public static ControlMessageSprint decode(FriendlyByteBuf buffer) {
      return new ControlMessageSprint(buffer.readBoolean());
   }

   public static void handle(ControlMessageSprint message, PacketContext context) {
      context.enqueueWork(
         () -> {
            FaunaBase body = RiderPackets.driven(context.sender());
            if (body != null) {
               RiderInputComponent riderInput = body.componentRegistry.get(RiderInputComponent.class);
               if (riderInput != null) {
                  riderInput.setSprinting(
                     message.isSprinting
                        && body.getNeedsSystem() != null
                        && body.getNeedsSystem().canSprint()
                        && !IncapacitationComponent.refuses(body, context.sender(), CrippledFeature.RUNNING)
                  );
               }
            }
         }
      );
   }
}
