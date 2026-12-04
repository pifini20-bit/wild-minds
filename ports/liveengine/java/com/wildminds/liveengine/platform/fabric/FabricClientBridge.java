package com.wildminds.liveengine.platform.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.resources.Identifier;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import com.wildminds.port.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.InputEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RenderHandEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import com.wildminds.liveengine.compat.client.RecordedBuffers;
import com.wildminds.liveengine.platform.client.ArmPoses;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.client.KeyContext;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.FieldOfView;
import com.wildminds.liveengine.platform.event.HandRender;
import com.wildminds.liveengine.platform.event.HudLayer;
import com.wildminds.liveengine.platform.event.RenderStage;
import com.wildminds.liveengine.platform.event.StageContext;

/**
 * The engine's client events (ClientEvents), from Fabric's events and the NeoForge shim's (Forge's ForgeClientBridge
 * and ForgeClientModBridge did this from Forge's buses). Loaded only on the client.
 */
public final class FabricClientBridge {
   private static final RenderStage[] STAGES = RenderStage.values();

   private FabricClientBridge() {
   }

   static KeyMapping key(String name, KeyContext context, InputConstants.Type type, int code, String category) {
      // 26.2 key categories are ids; the engine's ("key.categories.liveengine") become liveengine:<last part>
      String path = category.substring(category.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
      KeyMapping.Category cat = CATEGORIES.computeIfAbsent(path, p -> KeyMapping.Category.register(Identifier.fromNamespaceAndPath("liveengine", p)));
      return new KeyMapping(name, type, code, cat);
   }

   private static final java.util.Map<String, KeyMapping.Category> CATEGORIES = new java.util.concurrent.ConcurrentHashMap<>();

   /** 26.2's arm poses are a fixed set: an engine pose holds the item as vanilla's item pose does. */
   static ArmPose armPose(String name, boolean twoHanded, ArmPoses.Transform transform) {
      return twoHanded ? ArmPose.CROSSBOW_HOLD : ArmPose.ITEM;
   }

   /** Called with the engine's mod bus, on the client. */
   public static void init(IEventBus modBus) {
      // the common events Forge also posted on the client (LevelTickEvent, EntityJoin/LeaveLevelEvent, ChunkEvent);
      // the client level's LevelEvent.Unload comes from MinecraftLevelUnloadMixin
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_LEVEL_TICK.register(level -> {
         for (Consumer<net.minecraft.world.level.Level> l : com.wildminds.liveengine.platform.event.CommonEvents.LEVEL_TICK_END.all()) l.accept(level);
      });
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
         if (entity instanceof com.wildminds.liveengine.chassis.FaunaBase body) body.onAddedToWorld();
         for (com.wildminds.liveengine.platform.event.CommonEvents.EntityJoin l : com.wildminds.liveengine.platform.event.CommonEvents.ENTITY_JOIN.all()) {
            l.onJoin(entity, level, false);
         }
      });
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
         for (com.wildminds.liveengine.platform.event.CommonEvents.EntityLeave l : com.wildminds.liveengine.platform.event.CommonEvents.ENTITY_LEAVE.all()) {
            l.onLeave(entity, level);
         }
      });
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
         for (com.wildminds.liveengine.platform.event.CommonEvents.ChunkChange l : com.wildminds.liveengine.platform.event.CommonEvents.CHUNK_LOAD.all()) {
            l.onChunk(level, chunk);
         }
      });
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
         for (com.wildminds.liveengine.platform.event.CommonEvents.ChunkChange l : com.wildminds.liveengine.platform.event.CommonEvents.CHUNK_UNLOAD.all()) {
            l.onChunk(level, chunk);
         }
      });
      // registration (the shim posts these to every ported mod's bus)
      modBus.addListener(AddClientReloadListenersEvent.class, event -> {
         int[] n = {0};
         ClientServices.ReloadListenerSink sink = listener -> event.addListener(Identifier.fromNamespaceAndPath("liveengine", "client_" + n[0]++), listener);
         for (Consumer<ClientServices.ReloadListenerSink> l : ClientEvents.CLIENT_RELOAD_LISTENERS.all()) l.accept(sink);
      });
      modBus.addListener(RegisterParticleProvidersEvent.class, event -> {
         ClientServices.ParticleSink sink = event::registerSpriteSet;
         for (Consumer<ClientServices.ParticleSink> l : ClientEvents.PARTICLE_PROVIDERS.all()) l.accept(sink);
      });
      modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
         ClientServices.RendererSink sink = event::registerEntityRenderer;
         for (Consumer<ClientServices.RendererSink> l : ClientEvents.ENTITY_RENDERERS.all()) l.accept(sink);
      });
      modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
         ClientServices.KeySink sink = event::register;
         for (Consumer<ClientServices.KeySink> l : ClientEvents.KEY_MAPPINGS.all()) l.accept(sink);
      });
      modBus.addListener(RegisterMenuScreensEvent.class, event -> {
         ClientServices.MenuScreenSink sink = event::register;
         for (Consumer<ClientServices.MenuScreenSink> l : ClientEvents.MENU_SCREENS.all()) l.accept(sink);
      });
      // item colours and properties: 26.2's item models read them from data (see ItemModelBridge)
      ItemModelBridge.registerTypes();
      modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> {
         ItemModelBridge.collect();
         for (Runnable l : ClientEvents.CLIENT_SETUP.all()) l.run();
      }));

      // game events
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         for (Runnable l : ClientEvents.CLIENT_TICK_END.all()) l.run();
      });
      LevelRenderEvents.START_MAIN.register(context -> {
         for (Runnable l : ClientEvents.FRAME_START.all()) l.run();
      });
      LevelRenderEvents.END_MAIN.register(context -> {
         for (Runnable l : ClientEvents.FRAME_END.all()) l.run();
      });
      // the engine's level stages all draw where 26.2 collects the level's geometry, in stage order
      LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
         if (ClientEvents.RENDER_STAGE.all().length == 0) {
            return;
         }
         Minecraft mc = Minecraft.getInstance();
         net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
         float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         RecordedBuffers buffers = new RecordedBuffers();
         for (RenderStage stage : STAGES) {
            StageContext stageContext = new StageContext(stage, context.poseStack(), new org.joml.Matrix4f(), partialTick, camera, null).withBuffers(buffers);
            for (Consumer<StageContext> l : ClientEvents.RENDER_STAGE.all()) {
               try {
                  l.accept(stageContext);
               } catch (Throwable t) {
                  com.wildminds.liveengine.platform.Logs.get().error("[Render] stage {} failed", stage, t);
               }
            }
         }
         buffers.submit(context.submitNodeCollector(), null);
      });
      // Forge's RenderGuiLayerEvent.Pre (the engine's HUD_LAYER_PRE): 26.2's HUD elements, wrapped to be left out
      hideable(VanillaHudElements.HOTBAR, HudLayer.HOTBAR);
      hideable(VanillaHudElements.HEALTH_BAR, HudLayer.PLAYER_HEALTH);
      hideable(VanillaHudElements.ARMOR_BAR, HudLayer.ARMOR_LEVEL);
      hideable(VanillaHudElements.FOOD_BAR, HudLayer.FOOD_LEVEL);
      hideable(VanillaHudElements.MOUNT_HEALTH, HudLayer.MOUNT_HEALTH);
      hideable(VanillaHudElements.EXPERIENCE_LEVEL, HudLayer.EXPERIENCE_LEVEL);
      // 1.20.1 drew a jump meter or, without a jumping mount, the experience bar; 26.2's info bar shows one of the two
      // (or the locator bar, in the experience bar's place) and goes when the one it shows is left out
      HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, element -> (g, delta) -> {
         if (!hidden(jumpMeterShown() ? HudLayer.JUMP_METER : HudLayer.EXPERIENCE_BAR)) {
            element.extractRenderState(g, delta);
         }
      });
      HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath("liveengine", "after_hotbar"), (g, delta) -> {
         float partialTick = delta.getGameTimeDeltaPartialTick(false);
         for (ClientEvents.HudDraw l : ClientEvents.HUD_AFTER_HOTBAR.all()) l.draw(g, partialTick);
      });
      NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, event -> {
         ClientEvents.RenderHand[] listeners = ClientEvents.RENDER_HAND.all();
         if (listeners.length == 0) {
            return;
         }
         RecordedBuffers buffers = new RecordedBuffers();
         HandRender hand = new HandRender(event.getHand(), event.getPoseStack(), buffers, event.getPackedLight(), event.getPartialTick());
         boolean cancel = false;
         for (ClientEvents.RenderHand l : listeners) {
            cancel |= l.render(hand);
         }
         buffers.submit(event.getSubmitNodeCollector(), null);
         if (cancel) {
            event.setCanceled(true);
         }
      });
      NeoForge.EVENT_BUS.addListener(ComputeFovModifierEvent.class, event -> {
         Consumer<FieldOfView>[] listeners = ClientEvents.FOV.all();
         if (listeners.length == 0) {
            return;
         }
         Minecraft mc = Minecraft.getInstance();
         double base = mc.options.fov().get();
         FieldOfView fov = new FieldOfView(mc.gameRenderer.mainCamera(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), base * event.getNewFovModifier());
         for (Consumer<FieldOfView> l : listeners) l.accept(fov);
         event.setNewFovModifier((float) (fov.getFOV() / base));
      });
      NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, event -> {
         if (event.isUseItem()) {
            for (ClientEvents.UseKey l : ClientEvents.USE_KEY.all()) {
               ClientEvents.UseKeyResult result = l.onUseKey(event.getHand());
               if (result != ClientEvents.UseKeyResult.PASS) {
                  event.setSwingHand(result == ClientEvents.UseKeyResult.CANCEL);
                  event.setCanceled(true);
                  return;
               }
            }
         }
      });
      NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event -> {
         for (CommonEvents.CommandRegistration l : ClientEvents.CLIENT_COMMANDS.all()) l.register(event.getDispatcher(), event.getBuildContext());
      });
   }

   private static void hideable(Identifier element, HudLayer layer) {
      HudElementRegistry.replaceElement(element, original -> (g, delta) -> {
         if (!hidden(layer)) {
            original.extractRenderState(g, delta);
         }
      });
   }

   private static boolean hidden(HudLayer layer) {
      for (ClientEvents.HudLayerPre l : ClientEvents.HUD_LAYER_PRE.all()) {
         if (l.cancel(layer)) {
            return true;
         }
      }
      return false;
   }

   /** Whether 26.2's info bar shows the jump meter (Hud.nextContextualInfoState). */
   private static boolean jumpMeterShown() {
      net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
      if (player == null || player.jumpableVehicle() == null) {
         return false;
      }
      return !player.connection.getWaypointManager().hasWaypoints()
         || player.getJumpRidingScale() > 0.0F
         || player.jumpableVehicle().getJumpCooldown() > 0;
   }

   /** Called from the engine's client mixins (Fabric has no raw key or mouse button events). */
   public static void key(int key, int scancode, int action, int modifiers) {
      for (ClientEvents.KeyInput l : ClientEvents.KEY.all()) l.onKey(key, scancode, action, modifiers);
   }

   public static void mouseButton(int button, int action, int modifiers) {
      for (ClientEvents.MouseButton l : ClientEvents.MOUSE_BUTTON.all()) l.onButton(button, action, modifiers);
   }

   public static void screenOpening(net.minecraft.client.gui.screens.Screen screen) {
      for (Consumer<net.minecraft.client.gui.screens.Screen> l : ClientEvents.SCREEN_OPENING.all()) l.accept(screen);
   }
}
