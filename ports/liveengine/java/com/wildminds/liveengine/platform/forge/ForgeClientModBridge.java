package com.wildminds.liveengine.platform.forge;

import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceProvider;
import com.wildminds.port.forge.api.distmarker.Dist;
import com.wildminds.port.forge.client.event.RegisterClientReloadListenersEvent;
import com.wildminds.port.forge.client.event.RegisterKeyMappingsEvent;
import com.wildminds.port.forge.client.event.RegisterParticleProvidersEvent;
import com.wildminds.port.forge.client.event.RegisterShadersEvent;
import com.wildminds.port.forge.client.event.EntityRenderersEvent.RegisterRenderers;
import com.wildminds.port.forge.client.event.RegisterColorHandlersEvent.Item;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;
import com.wildminds.port.forge.fml.event.lifecycle.FMLClientSetupEvent;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.event.ClientEvents;

@EventBusSubscriber(
   modid = "liveengine",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ForgeClientModBridge {
   private ForgeClientModBridge() {
   }

   @SubscribeEvent
   public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
      ClientServices.ReloadListenerSink sink = event::registerReloadListener;

      for (Consumer<ClientServices.ReloadListenerSink> listener : ClientEvents.CLIENT_RELOAD_LISTENERS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
      ClientServices.ParticleSink sink = event::registerSpriteSet;

      for (Consumer<ClientServices.ParticleSink> listener : ClientEvents.PARTICLE_PROVIDERS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onRegisterRenderers(RegisterRenderers event) {
      ClientServices.RendererSink sink = event::registerEntityRenderer;

      for (Consumer<ClientServices.RendererSink> listener : ClientEvents.ENTITY_RENDERERS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
      ClientServices.KeySink sink = event::register;

      for (Consumer<ClientServices.KeySink> listener : ClientEvents.KEY_MAPPINGS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onRegisterShaders(final RegisterShadersEvent event) {
      ClientServices.ShaderSink sink = new ClientServices.ShaderSink() {
         @Override
         public ResourceProvider getResourceProvider() {
            return event.getResourceProvider();
         }

         @Override
         public void registerShader(Identifier id, VertexFormat format, Consumer<ShaderInstance> onLoaded) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), id, format), onLoaded);
         }
      };

      for (Consumer<ClientServices.ShaderSink> listener : ClientEvents.SHADERS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onRegisterItemColors(Item event) {
      ClientServices.ItemColorSink sink = event::register;

      for (Consumer<ClientServices.ItemColorSink> listener : ClientEvents.ITEM_COLORS.all()) {
         listener.accept(sink);
      }
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         ClientServices.MenuScreenSink screens = MenuScreens::register;

         for (Consumer<ClientServices.MenuScreenSink> listener : ClientEvents.MENU_SCREENS.all()) {
            listener.accept(screens);
         }

         ClientServices.ItemPropertySink properties = (item, id, function) -> ItemProperties.register(item, id, function);

         for (Consumer<ClientServices.ItemPropertySink> listener : ClientEvents.ITEM_PROPERTIES.all()) {
            listener.accept(properties);
         }

         ClientServices.ItemHandSink hands = ForgeClientServices::itemHand;

         for (Consumer<ClientServices.ItemHandSink> listener : ClientEvents.ITEM_HANDS.all()) {
            listener.accept(hands);
         }

         for (Runnable listener : ClientEvents.CLIENT_SETUP.all()) {
            listener.run();
         }
      });
   }
}
