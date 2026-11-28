package com.wildminds.liveengine.render.gpu;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import com.wildminds.liveengine.chassis.Notices;

public final class DrawRefusals {
   private static final Set<String> TOLD = ConcurrentHashMap.newKeySet();

   private DrawRefusals() {
   }

   public static int told() {
      return TOLD.size();
   }

   public static void reset() {
      TOLD.clear();
      ModelSkin.forgetRefusals();
   }

   public static void say(String species, String why) {
      String key = species + ":" + why;
      if (TOLD.add(key)) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player == null) {
            TOLD.remove(key);
         } else {
            Notices.tell(player, Component.translatable("liberanimalium.not_drawn", new Object[]{species, why}));
         }
      }
   }
}
