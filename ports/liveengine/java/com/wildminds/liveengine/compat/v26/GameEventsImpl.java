package com.wildminds.liveengine.compat.v26;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.GameEvent;
import com.wildminds.liveengine.platform.registry.RegEntry;

public final class GameEventsImpl {
   private GameEventsImpl() {
   }

   public static GameEvent create(String name, int radius) {
      return new GameEvent(radius);
   }

   public static void send(Entity entity, RegEntry<GameEvent> event) {
      entity.gameEvent(event.holder());
   }
}
