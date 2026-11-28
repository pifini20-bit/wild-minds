package pifini20bit.dominanceambitionbookofdragons.client.event;

import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.network.CycleStanceMessage;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.platform.event.ClientEvents.UseKeyResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;

public final class CommandWheelInputHandler {
   private static boolean latched = false;

   private CommandWheelInputHandler() {
   }

   public static void clientInit() {
      com.wildminds.liveengine.platform.event.ClientEvents.USE_KEY.register(CommandWheelInputHandler::onUseInteraction);
      com.wildminds.liveengine.platform.event.ClientEvents.CLIENT_TICK_END.register(CommandWheelInputHandler::onClientTick);
   }

   public static UseKeyResult onUseInteraction(InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return UseKeyResult.PASS;
      } else {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player == null || mc.level == null) {
            return UseKeyResult.PASS;
         } else if (!player.isShiftKeyDown()) {
            return UseKeyResult.PASS;
         } else if (player.isPassenger()) {
            return UseKeyResult.PASS;
         } else {
            FaunaBase dragon = pickedOwnedDragon(mc, player);
            if (dragon == null) {
               return UseKeyResult.PASS;
            } else if (dragon.claimsHeld(player)) {
               return UseKeyResult.PASS;
            } else {
               if (!latched) {
                  latched = true;
                  FaunaNetwork.sendToServer(new CycleStanceMessage(dragon.getUUID()));
               }

               return UseKeyResult.CANCEL_WITHOUT_SWING;
            }
         }
      }
   }

   public static void onClientTick() {
      if (latched) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null || mc.player == null || !mc.options.keyUse.isDown()) {
            latched = false;
         }
      }
   }

   private static FaunaBase pickedOwnedDragon(Minecraft mc, LocalPlayer player) {
      if (mc.hitResult instanceof EntityHitResult ehr) {
         Entity e = ehr.getEntity();
         if (e instanceof FaunaPartEntity part) {
            e = part.getParent();
         }

         if (e instanceof FaunaBase dragon) {
            if (!dragon.isTame()) {
               return null;
            } else {
               return !dragon.isOwnedBy(player) ? null : dragon;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }
}
