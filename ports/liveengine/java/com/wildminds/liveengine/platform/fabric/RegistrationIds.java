package com.wildminds.liveengine.platform.fabric;

import javax.annotation.Nullable;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * The id of the object a Live Engine registrar is making right now: 26.2 wants an item's or block's id on its
 * {@code Properties} before it is constructed, which the engine's (1.20.1) factories never set; the properties mixins
 * fill it in from here when the game asks for it.
 */
public final class RegistrationIds {
   private static final ThreadLocal<ResourceKey<?>> CURRENT = new ThreadLocal<>();

   private RegistrationIds() {
   }

   static <T> T making(ResourceKey<?> key, java.util.function.Supplier<T> factory) {
      ResourceKey<?> previous = CURRENT.get();
      CURRENT.set(key);
      try {
         return factory.get();
      } finally {
         CURRENT.set(previous);
      }
   }

   /** The key being made, if it is of {@code registry}. */
   @Nullable
   @SuppressWarnings("unchecked")
   public static <T> ResourceKey<T> current(ResourceKey<? extends Registry<T>> registry) {
      ResourceKey<?> key = CURRENT.get();
      return key != null && key.isFor(registry) ? (ResourceKey<T>) key : null;
   }
}
