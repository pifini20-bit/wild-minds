package com.wildminds.liveengine.network;

import net.minecraft.network.FriendlyByteBuf;
import com.wildminds.liveengine.body.data.CrippledFeature;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IncapacitationComponent;
import com.wildminds.liveengine.chassis.component.ranged.IPrimaryAttackHandler;
import com.wildminds.liveengine.chassis.component.ranged.OmniAttackHandler;
import com.wildminds.liveengine.platform.net.PacketContext;

public class ControlMessagePrimaryAttack {
   private final boolean pressed;

   public ControlMessagePrimaryAttack(boolean pressed) {
      this.pressed = pressed;
   }

   public static void encode(ControlMessagePrimaryAttack msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.pressed);
   }

   public static ControlMessagePrimaryAttack decode(FriendlyByteBuf buf) {
      return new ControlMessagePrimaryAttack(buf.readBoolean());
   }

   public static void handle(ControlMessagePrimaryAttack msg, PacketContext ctx) {
      ctx.enqueueWork(() -> {
         FaunaBase body = RiderPackets.driven(ctx.sender());
         if (body != null) {
            if (msg.pressed) {
               IncapacitationComponent.refuses(body, ctx.sender(), CrippledFeature.BREATH);
            }

            IPrimaryAttackHandler handler = body.componentRegistry.get(IPrimaryAttackHandler.class);
            if (handler instanceof OmniAttackHandler) {
               body.holdTrigger(msg.pressed);
            } else if (handler != null) {
               handler.handlePlayerAttack(msg.pressed);
            }
         }
      });
   }
}
