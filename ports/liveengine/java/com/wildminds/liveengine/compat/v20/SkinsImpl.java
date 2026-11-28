package com.wildminds.liveengine.compat.v20;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

public final class SkinsImpl {
   private SkinsImpl() {
   }

   public static Identifier texture(AbstractClientPlayer player) {
      return player.getSkinTextureLocation();
   }
}
