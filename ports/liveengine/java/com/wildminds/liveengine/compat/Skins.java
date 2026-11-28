package com.wildminds.liveengine.compat;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import com.wildminds.liveengine.compat.v26.SkinsImpl;

public final class Skins {
   private Skins() {
   }

   public static Identifier texture(AbstractClientPlayer player) {
      return SkinsImpl.texture(player);
   }
}
