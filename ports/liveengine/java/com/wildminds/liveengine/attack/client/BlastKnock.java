package com.wildminds.liveengine.attack.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class BlastKnock {
   private BlastKnock() {
   }

   public static void apply(float x, float y, float z) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         player.setDeltaMovement(player.getDeltaMovement().add(x, y, z));
      }
   }
}
