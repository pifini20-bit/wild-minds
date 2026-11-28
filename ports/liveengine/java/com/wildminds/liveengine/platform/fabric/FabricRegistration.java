package com.wildminds.liveengine.platform.fabric;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.fml.ModContainer;
import com.wildminds.port.neoforged.fml.ModList;
import com.wildminds.port.neoforged.neoforge.registries.DeferredHolder;
import com.wildminds.port.neoforged.neoforge.registries.DeferredRegister;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import com.wildminds.liveengine.platform.registry.RegistryFactory;

/** The engine's registrars on the NeoForge shim's deferred registers (filled by its RegisterEvent, in registry order). */
final class FabricRegistration implements RegistryFactory {
   @Override
   public <R> Registrar<R> create(ResourceKey<? extends Registry<R>> registry, String modId) {
      DeferredRegister<R> register = DeferredRegister.create(registry, modId);
      register.register(modBus(modId));
      return new Registrar<R>() {
         @Override
         public <T extends R> RegEntry<T> register(String name, Supplier<? extends T> factory) {
            ResourceKey<R> key = ResourceKey.create(registry, Identifier.fromNamespaceAndPath(modId, name));
            DeferredHolder<R, T> holder = register.register(name, () -> RegistrationIds.making(key, factory));
            return new Entry<>(holder);
         }
      };
   }

   private static IEventBus modBus(String modId) {
      ModContainer container = ModList.get().getModContainerById(modId).orElse(null);
      if (container == null) {
         throw new IllegalStateException("No loaded mod '" + modId + "' to bind its registers to");
      }
      return container.getEventBus();
   }

   private record Entry<R, T extends R>(DeferredHolder<R, T> holder0) implements RegEntry<T> {
      @Override
      public T get() {
         return this.holder0.get();
      }

      @Override
      public Identifier id() {
         return this.holder0.getId();
      }

      @Override
      @SuppressWarnings("unchecked")
      public Holder<T> holder() {
         return (Holder<T>) (Holder<?>) this.holder0;
      }
   }
}
