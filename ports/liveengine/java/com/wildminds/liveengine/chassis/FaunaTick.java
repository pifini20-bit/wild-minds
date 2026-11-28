package com.wildminds.liveengine.chassis;

import java.util.function.Consumer;
import com.wildminds.liveengine.platform.event.Event;

public final class FaunaTick {
   public static final Event<Consumer<FaunaBase>> LIVING = new Event<>(Consumer.class);

   private FaunaTick() {
   }

   static void fire(FaunaBase body) {
      for (Consumer<FaunaBase> listener : LIVING.all()) {
         listener.accept(body);
      }
   }
}
