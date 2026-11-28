package com.wildminds.liveengine.compat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.GameEvent;
import com.wildminds.liveengine.compat.v26.GameEventsImpl;
import com.wildminds.liveengine.platform.registry.RegEntry;

public final class GameEvents {
   private GameEvents() {
   }

   public static GameEvent create(String name, int radius) {
      return GameEventsImpl.create(name, radius);
   }

   public static void send(Entity entity, RegEntry<GameEvent> event) {
      GameEventsImpl.send(entity, event);
   }
}
