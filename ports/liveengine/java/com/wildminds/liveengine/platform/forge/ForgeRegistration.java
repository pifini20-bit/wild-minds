package com.wildminds.liveengine.platform.forge;

import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import com.wildminds.port.forge.eventbus.api.IEventBus;
import com.wildminds.port.forge.fml.ModContainer;
import com.wildminds.port.forge.fml.ModList;
import com.wildminds.port.forge.fml.javafmlmod.FMLModContainer;
import com.wildminds.port.forge.registries.DeferredRegister;
import com.wildminds.port.forge.registries.RegistryObject;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import com.wildminds.liveengine.platform.registry.RegistryFactory;

final class ForgeRegistration implements RegistryFactory {
   @Override
   public <R> Registrar<R> create(ResourceKey<? extends Registry<R>> registry, String modId) {
      DeferredRegister<R> register = DeferredRegister.create(registry, modId);
      register.register(modBus(modId));
      return new ForgeRegistration.ForgeRegistrar<>(register);
   }

   private static IEventBus modBus(String modId) {
      ModList mods = ModList.get();
      if ((mods == null ? null : (ModContainer)mods.getModContainerById(modId).orElse(null)) instanceof FMLModContainer javaMod) {
         return javaMod.getEventBus();
      } else {
         throw new IllegalStateException("No loaded Java mod '" + modId + "' to bind its registers to");
      }
   }

   private record ForgeEntry<T>(RegistryObject<T> object) implements RegEntry<T> {
      @Override
      public T get() {
         return (T)this.object.get();
      }

      @Override
      public Identifier id() {
         return this.object.getId();
      }

      @Override
      public Holder<T> holder() {
         return (Holder<T>)this.object.getHolder().orElseThrow(() -> new IllegalStateException("Registry entry not present: " + this.object.getId()));
      }
   }

   private record ForgeRegistrar<R>(DeferredRegister<R> register) implements Registrar<R> {
      @Override
      public <T extends R> RegEntry<T> register(String name, Supplier<? extends T> factory) {
         return new ForgeRegistration.ForgeEntry<>(this.register.register(name, factory));
      }
   }
}
