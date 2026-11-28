package com.wildminds.liveengine.body.nav.noise;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.gameevent.GameEvent;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.compat.GameEvents;
import com.wildminds.liveengine.fauna.sense.SenseTuning;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;

public final class FaunaGameEvents {
   public static final Registrar<GameEvent> GAME_EVENTS = Services.registries().create(Registries.GAME_EVENT, "liveengine");
   public static final RegEntry<GameEvent> CALL = GAME_EVENTS.register("call", () -> GameEvents.create("call", SenseTuning.callRadius()));
   public static final TagKey<GameEvent> FAUNA_CAN_LISTEN = TagKey.create(
      Registries.GAME_EVENT, ResourceLocation.fromNamespaceAndPath("liveengine", "fauna_can_listen")
   );

   public static void call(FaunaBase body) {
      if (!body.level().isClientSide) {
         GameEvents.send(body, CALL);
      }
   }

   public static void register() {
   }

   private FaunaGameEvents() {
   }
}
