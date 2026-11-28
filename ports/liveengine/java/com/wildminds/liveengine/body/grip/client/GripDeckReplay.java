package com.wildminds.liveengine.body.grip.client;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.GripComponent;

public final class GripDeckReplay {
   private GripDeckReplay() {
   }

   public static void apply(int bodyId, @Nullable AABB part) {
      if (Minecraft.getInstance().level != null) {
         if (Minecraft.getInstance().level.getEntity(bodyId) instanceof FaunaBase body) {
            GripComponent grip = body.grip();
            if (grip != null) {
               grip.acceptDeck(part);
            }
         }
      }
   }
}
