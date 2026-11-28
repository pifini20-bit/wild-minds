package com.wildminds.liveengine.compat;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import com.wildminds.liveengine.compat.v20.SkinsImpl;

public final class Skins {
   private Skins() {
   }

   public static ResourceLocation texture(AbstractClientPlayer player) {
      return SkinsImpl.texture(player);
   }
}
