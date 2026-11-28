package com.wildminds.liveengine.platform.forge;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import com.wildminds.port.forge.api.distmarker.Dist;
import com.wildminds.port.forge.client.event.RegisterClientCommandsEvent;
import com.wildminds.port.forge.client.event.RenderHandEvent;
import com.wildminds.port.forge.client.event.RenderLevelStageEvent;
import com.wildminds.port.forge.client.event.InputEvent.InteractionKeyMappingTriggered;
import com.wildminds.port.forge.client.event.InputEvent.Key;
import com.wildminds.port.forge.client.event.RenderGuiOverlayEvent.Post;
import com.wildminds.port.forge.client.event.RenderGuiOverlayEvent.Pre;
import com.wildminds.port.forge.client.event.RenderLevelStageEvent.Stage;
import com.wildminds.port.forge.client.event.ScreenEvent.Opening;
import com.wildminds.port.forge.client.event.ViewportEvent.ComputeCameraAngles;
import com.wildminds.port.forge.client.event.ViewportEvent.ComputeFov;
import com.wildminds.port.forge.client.gui.overlay.VanillaGuiOverlay;
import com.wildminds.port.forge.event.TickEvent.ClientTickEvent;
import com.wildminds.port.forge.event.TickEvent.Phase;
import com.wildminds.port.forge.event.TickEvent.RenderTickEvent;
import com.wildminds.port.forge.eventbus.api.EventPriority;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.Event;
import com.wildminds.liveengine.platform.event.FieldOfView;
import com.wildminds.liveengine.platform.event.HandRender;
import com.wildminds.liveengine.platform.event.HudLayer;
import com.wildminds.liveengine.platform.event.RenderStage;
import com.wildminds.liveengine.platform.event.StageContext;
import com.wildminds.liveengine.qte.client.ClientQteState;

@EventBusSubscriber(
   modid = "liveengine",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class ForgeClientBridge {
   private ForgeClientBridge() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         for (Runnable listener : ClientEvents.CLIENT_TICK_END.all()) {
            listener.run();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onFrameHighest(RenderTickEvent event) {
      frame(event.phase, Event.Priority.HIGHEST);
   }

   @SubscribeEvent
   public static void onFrame(RenderTickEvent event) {
      frame(event.phase, Event.Priority.NORMAL);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onFrameLowest(RenderTickEvent event) {
      frame(event.phase, Event.Priority.LOWEST);
   }

   private static void frame(Phase phase, Event.Priority band) {
      Event<Runnable> hub = phase == Phase.START ? ClientEvents.FRAME_START : ClientEvents.FRAME_END;

      for (Runnable listener : hub.listeners(band)) {
         listener.run();
      }
   }

   @SubscribeEvent
   public static void onStage(RenderLevelStageEvent event) {
      stage(event, Event.Priority.HIGHEST);
      stage(event, Event.Priority.NORMAL);
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onStageLowest(RenderLevelStageEvent event) {
      stage(event, Event.Priority.LOWEST);
   }

   private static void stage(RenderLevelStageEvent event, Event.Priority band) {
      Consumer<StageContext>[] listeners = ClientEvents.RENDER_STAGE.listeners(band);
      if (listeners.length != 0) {
         RenderStage stage = stageOf(event.getStage());
         if (stage != null) {
            StageContext context = new StageContext(
               stage, event.getPoseStack(), event.getProjectionMatrix(), event.getPartialTick(), event.getCamera(), event.getFrustum()
            );

            for (Consumer<StageContext> listener : listeners) {
               listener.accept(context);
            }
         }
      }
   }

   private static RenderStage stageOf(Stage stage) {
      if (stage == Stage.AFTER_SKY) {
         return RenderStage.AFTER_SKY;
      } else if (stage == Stage.AFTER_SOLID_BLOCKS) {
         return RenderStage.AFTER_SOLID_BLOCKS;
      } else if (stage == Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS) {
         return RenderStage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS;
      } else if (stage == Stage.AFTER_CUTOUT_BLOCKS) {
         return RenderStage.AFTER_CUTOUT_BLOCKS;
      } else if (stage == Stage.AFTER_ENTITIES) {
         return RenderStage.AFTER_ENTITIES;
      } else if (stage == Stage.AFTER_BLOCK_ENTITIES) {
         return RenderStage.AFTER_BLOCK_ENTITIES;
      } else if (stage == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         return RenderStage.AFTER_TRANSLUCENT_BLOCKS;
      } else if (stage == Stage.AFTER_TRIPWIRE_BLOCKS) {
         return RenderStage.AFTER_TRIPWIRE_BLOCKS;
      } else if (stage == Stage.AFTER_PARTICLES) {
         return RenderStage.AFTER_PARTICLES;
      } else if (stage == Stage.AFTER_WEATHER) {
         return RenderStage.AFTER_WEATHER;
      } else {
         return stage == Stage.AFTER_LEVEL ? RenderStage.AFTER_LEVEL : null;
      }
   }

   @SubscribeEvent
   public static void onHudLayerPre(Pre event) {
      HudLayer layer = layerOf(event.getOverlay().id());
      if (layer != null) {
         for (ClientEvents.HudLayerPre listener : ClientEvents.HUD_LAYER_PRE.all()) {
            if (listener.cancel(layer)) {
               event.setCanceled(true);
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onHudLayerPost(Post event) {
      if (event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
         GuiGraphicsExtractor guiGraphics = event.getGuiGraphics();
         float partialTick = event.getPartialTick();

         for (ClientEvents.HudDraw listener : ClientEvents.HUD_AFTER_HOTBAR.all()) {
            listener.draw(guiGraphics, partialTick);
         }
      }
   }

   private static HudLayer layerOf(Identifier id) {
      if (id.equals(VanillaGuiOverlay.HOTBAR.id())) {
         return HudLayer.HOTBAR;
      } else if (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) {
         return HudLayer.PLAYER_HEALTH;
      } else if (id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())) {
         return HudLayer.ARMOR_LEVEL;
      } else if (id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())) {
         return HudLayer.FOOD_LEVEL;
      } else if (id.equals(VanillaGuiOverlay.MOUNT_HEALTH.id())) {
         return HudLayer.MOUNT_HEALTH;
      } else if (id.equals(VanillaGuiOverlay.JUMP_BAR.id())) {
         return HudLayer.JUMP_METER;
      } else {
         return id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id()) ? HudLayer.EXPERIENCE_BAR : null;
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      ClientEvents.RenderHand[] listeners = ClientEvents.RENDER_HAND.all();
      if (listeners.length != 0) {
         HandRender hand = new HandRender(event.getHand(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getPartialTick());

         for (ClientEvents.RenderHand listener : listeners) {
            if (listener.render(hand)) {
               event.setCanceled(true);
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onCameraAngles(ComputeCameraAngles event) {
      event.setRoll(event.getRoll() + ((ForgeCameraRoll)event.getCamera()).liberanimalium$roll());
   }

   @SubscribeEvent
   public static void onFov(ComputeFov event) {
      Consumer<FieldOfView>[] listeners = ClientEvents.FOV.all();
      if (listeners.length != 0) {
         FieldOfView fov = new FieldOfView(event.getCamera(), (float)event.getPartialTick(), event.getFOV());

         for (Consumer<FieldOfView> listener : listeners) {
            listener.accept(fov);
         }

         event.setFOV(fov.getFOV());
      }
   }

   @SubscribeEvent
   public static void onKey(Key event) {
      for (ClientEvents.KeyInput listener : ClientEvents.KEY.all()) {
         listener.onKey(event.getKey(), event.getScanCode(), event.getAction(), event.getModifiers());
      }
   }

   @SubscribeEvent
   public static void onMouseButton(com.wildminds.port.forge.client.event.InputEvent.MouseButton.Pre event) {
      for (ClientEvents.MouseButton listener : ClientEvents.MOUSE_BUTTON.all()) {
         listener.onButton(event.getButton(), event.getAction(), event.getModifiers());
      }
   }

   @SubscribeEvent
   public static void onInteractionKey(InteractionKeyMappingTriggered event) {
      if (event.isUseItem()) {
         for (ClientEvents.UseKey listener : ClientEvents.USE_KEY.all()) {
            ClientEvents.UseKeyResult result = listener.onUseKey(event.getHand());
            if (result != ClientEvents.UseKeyResult.PASS) {
               event.setSwingHand(result == ClientEvents.UseKeyResult.CANCEL);
               event.setCanceled(true);
               return;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onScreenOpening(Opening event) {
      LocalPlayer me = Minecraft.getInstance().player;
      if (me != null && me.getVehicle() != null && ClientQteState.tameCircleActiveFor(me.getVehicle().getId()) && !(event.getNewScreen() instanceof PauseScreen)
         )
       {
         event.setCanceled(true);
      } else {
         for (Consumer<Screen> listener : ClientEvents.SCREEN_OPENING.all()) {
            listener.accept(event.getNewScreen());
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
      for (CommonEvents.CommandRegistration listener : ClientEvents.CLIENT_COMMANDS.all()) {
         listener.register(event.getDispatcher(), event.getBuildContext());
      }
   }
}
