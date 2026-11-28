package com.wildminds.port.neoforged;

import com.wildminds.port.neoforged.fml.DeferredWorkQueue;
import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import com.wildminds.port.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import com.wildminds.port.neoforged.neoforge.client.event.ClientTickEvent;
import com.wildminds.port.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import com.wildminds.port.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;
import com.wildminds.port.neoforged.neoforge.client.extensions.common.ClientExtensionsManager;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.wildminds.port.neoforged.neoforge.network.handling.IPayloadContext;
import com.wildminds.port.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The client half of the NeoForge shim: posts NeoForge's client mod bus events with vanilla's registries behind them
 * (item model types, properties, tints, sprite sources, renderers, screens), registers the client bound payload
 * handlers with Fabric, and forwards Fabric's client events to NeoForge's game bus. Block tints and particle providers
 * are posted by mixins, once vanilla has made their registries.
 */
public final class ClientBootstrap implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoForgePort");

    @Override
    public void onInitializeClient() {
        long start = System.nanoTime();
        // client configs before the first resource reload (Tinkers' texture loaders read them)
        com.wildminds.port.neoforged.fml.config.ConfigTracker.INSTANCE.loadConfigs(com.wildminds.port.neoforged.fml.config.ModConfig.Type.CLIENT,
                com.wildminds.port.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
        ClientExtensionsManager.init();
        ModLoader.postModEvent(c -> new RegisterItemModelsEvent(ItemModels.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterSelectItemModelPropertyEvent(SelectItemModelProperties.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterConditionalItemModelPropertyEvent(ConditionalItemModelProperties.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterRangeSelectItemModelPropertyEvent(RangeSelectItemModelProperties.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterSpecialModelRendererEvent(SpecialModelRenderers.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterSpriteSourcesEvent(SpriteSources.ID_MAPPER));
        ModLoader.postModEvent(c -> new RegisterColorHandlersEvent.ItemTintSources(ItemTintSources.ID_MAPPER));
        // block/item model loaders (NeoForge's "loader" key, renamed to Fabric's "fabric:type" when resources are processed)
        java.util.Map<net.minecraft.resources.Identifier, com.wildminds.port.neoforged.neoforge.client.model.UnbakedModelLoader<?>> loaders = new java.util.LinkedHashMap<>();
        ModLoader.postModEvent(c -> new com.wildminds.port.neoforged.neoforge.client.event.ModelEvent.RegisterLoaders(loaders));
        loaders.forEach((id, loader) -> net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer.register(id, loader::read));
        // custom block state models (blockstate "type" key, renamed to Fabric's "fabric:type" when resources are processed)
        ModLoader.postModEvent(c -> new com.wildminds.port.neoforged.neoforge.client.event.RegisterBlockStateModels(
                new net.minecraft.util.ExtraCodecs.LateBoundIdMapper<>(), new net.minecraft.util.ExtraCodecs.LateBoundIdMapper<>()) {
            @Override
            public void registerModel(net.minecraft.resources.Identifier location,
                    com.mojang.serialization.MapCodec<? extends com.wildminds.port.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel> codec) {
                net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel.register(location, codec);
            }

            @Override
            public void registerDefinition(net.minecraft.resources.Identifier location, com.mojang.serialization.MapCodec<? extends com.wildminds.port.neoforged.neoforge.client.model.block.CustomBlockModelDefinition> codec) {
                LOGGER.warn("Custom block model definition {} is not supported on Fabric", location);
            }
        });
        ModLoader.postModEvent(c -> new EntityRenderersEvent.RegisterLayerDefinitions());
        ModLoader.postModEvent(c -> new EntityRenderersEvent.CreateSkullModels(com.wildminds.port.neoforged.compat.client.SkullModels.MODELS,
                net.minecraft.client.renderer.blockentity.SkullBlockRenderer.SKIN_BY_TYPE));
        ModLoader.postModEvent(c -> new EntityRenderersEvent.RegisterRenderers());
        ModLoader.postModEvent(c -> new RegisterMenuScreensEvent(MenuScreens.SCREENS));
        ModLoader.postModEvent(c -> new RegisterKeyMappingsEvent(null) {
            @Override
            public void register(KeyMapping key) {
                KeyMappingHelper.registerKeyMapping(key);
            }
        });
        // reload listeners: Fabric's client resource loader (NeoForge's ordering between them is not kept)
        AddClientReloadListenersEvent reload = new AddClientReloadListenersEvent();
        ModLoader.postModEvent(c -> reload);
        ResourceLoader resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        reload.getRegistry().forEach(resources::registerReloadListener);
        var keys = reload.getNameLookup();
        for (var edge : reload.getGraph().edges()) resources.addListenerOrdering(keys.apply(edge.source()), keys.apply(edge.target()));
        for (var dependency : reload.getExternalDependencies()) {
            resources.addListenerOrdering(fabricListenerKey(dependency.getKey()), fabricListenerKey(dependency.getValue()));
        }

        // client bound payloads: those registered so far, then any later ones at once
        PayloadRegistrar.CLIENT_HANDLERS.forEach(ClientBootstrap::registerHandler);
        PayloadRegistrar.CLIENT_HANDLERS.clear();
        PayloadRegistrar.clientRegistration = ClientBootstrap::registerHandler;
        // NeoForge's recipe sync: the synced recipes, as RecipesReceivedEvent
        ClientPlayNetworking.registerGlobalReceiver(com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload.TYPE, (payload, context) ->
                context.client().execute(() -> NeoForge.EVENT_BUS.post(new com.wildminds.port.neoforged.neoforge.client.event.RecipesReceivedEvent(
                        payload.recipeTypes(), net.minecraft.world.item.crafting.RecipeMap.create(payload.recipes())))));

        bridgeClientEvents();
        // NeoForge runs client setup once Minecraft is constructed (fonts, game renderer and so on exist)
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                ModLoader.postModEvent(c -> new FMLClientSetupEvent(c, DeferredWorkQueue.INSTANCE)));
        LOGGER.info("Set up the ported NeoForge mods' client side ({} reload listeners) in {} ms", reload.getRegistry().size(), (System.nanoTime() - start) / 1_000_000);
    }

    /** NeoForge's key for a vanilla client listener (VanillaClientListeners) as Fabric's (ResourceReloaderKeys.Client, same field name). */
    private static net.minecraft.resources.Identifier fabricListenerKey(net.minecraft.resources.Identifier key) {
        try {
            for (var field : com.wildminds.port.neoforged.neoforge.client.resources.VanillaClientListeners.class.getFields()) {
                if (key.equals(field.get(null))) {
                    return (net.minecraft.resources.Identifier) net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys.Client.class.getField(field.getName()).get(null);
                }
            }
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("No Fabric reload listener key for {}", key);
        }
        return key;
    }

    /** NeoForge's vanilla GUI layer names and Fabric's names for the same HUD elements. */
    private static final String[][] HUD_LAYERS = {
            {"CAMERA_OVERLAYS", "MISC_OVERLAYS"}, {"CROSSHAIR", "CROSSHAIR"}, {"HOTBAR", "HOTBAR"}, {"PLAYER_HEALTH", "HEALTH_BAR"},
            {"ARMOR_LEVEL", "ARMOR_BAR"}, {"FOOD_LEVEL", "FOOD_BAR"}, {"VEHICLE_HEALTH", "MOUNT_HEALTH"}, {"AIR_LEVEL", "AIR_BAR"},
            {"CONTEXTUAL_INFO_BAR", "INFO_BAR"}, {"EXPERIENCE_LEVEL", "EXPERIENCE_LEVEL"}, {"SELECTED_ITEM_NAME", "HELD_ITEM_TOOLTIP"},
            {"SPECTATOR_TOOLTIP", "SPECTATOR_TOOLTIP"}, {"EFFECTS", "MOB_EFFECTS"}, {"BOSS_OVERLAY", "BOSS_BAR"}, {"SLEEP_OVERLAY", "SLEEP"},
            {"DEMO_OVERLAY", "DEMO_TIMER"}, {"SCOREBOARD_SIDEBAR", "SCOREBOARD"}, {"OVERLAY_MESSAGE", "OVERLAY_MESSAGE"},
            {"TITLE", "TITLE_AND_SUBTITLE"}, {"CHAT", "CHAT"}, {"TAB_LIST", "PLAYER_LIST"}, {"SUBTITLE_OVERLAY", "SUBTITLES"}};

    /** Each vanilla HUD element posts NeoForge's {@code RenderGuiLayerEvent.Pre} (cancelling skips it) and {@code Post}. */
    private static void bridgeHudLayers() {
        for (String[] names : HUD_LAYERS) {
            try {
                var neoName = (net.minecraft.resources.Identifier) com.wildminds.port.neoforged.neoforge.client.gui.VanillaGuiLayers.class.getField(names[0]).get(null);
                var fabricName = (net.minecraft.resources.Identifier) net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.class.getField(names[1]).get(null);
                net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(fabricName, element -> (graphics, delta) -> {
                    com.wildminds.port.neoforged.neoforge.client.gui.GuiLayer layer = element::extractRenderState;
                    var bus = NeoForge.EVENT_BUS;
                    if (bus.post(new com.wildminds.port.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre(graphics, delta, neoName, layer)).isCanceled()) return;
                    element.extractRenderState(graphics, delta);
                    bus.post(new com.wildminds.port.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post(graphics, delta, neoName, layer));
                });
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("No HUD element for NeoForge's GUI layer {}", names[0]);
            }
        }
    }

    /**
     * NeoForge's client commands (built on CommandSourceStack) under Fabric's client commands: each root command the
     * mods register runs in their own dispatcher, its arguments passed on as typed (Mantle's /mantle book commands).
     */
    private static void bridgeClientCommands() {
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((fabric, context) -> {
            var neo = new com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>();
            NeoForge.EVENT_BUS.post(new com.wildminds.port.neoforged.neoforge.client.event.RegisterClientCommandsEvent(neo, context));
            for (var root : neo.getRoot().getChildren()) {
                String name = root.getName();
                com.mojang.brigadier.Command<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> run = ctx -> {
                    String input = ctx.getInput();
                    return neo.execute(input.startsWith("/") ? input.substring(1) : input, clientSource(ctx.getSource()));
                };
                fabric.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal(name).executes(run)
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument("arguments",
                                com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(run)));
            }
        });
    }

    /** A command source for client commands: messages go to the player's chat. */
    private static net.minecraft.commands.CommandSourceStack clientSource(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource source) {
        var player = source.getPlayer();
        net.minecraft.commands.CommandSource chat = new net.minecraft.commands.CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                source.sendFeedback(message);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        return new net.minecraft.commands.CommandSourceStack(chat, player.position(), player.getRotationVector(), null,
                net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS, player.getName().getString(), player.getDisplayName(), null, player);
    }

    private static void bridgeClientEvents() {
        bridgeHudLayers();
        bridgeClientCommands();
        var bus = NeoForge.EVENT_BUS;
        ClientTickEvents.START_CLIENT_TICK.register(client -> bus.post(new ClientTickEvent.Pre()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> bus.post(new ClientTickEvent.Post()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                bus.post(new ClientPlayerNetworkEvent.LoggingOut(client.gameMode, client.player, handler.getConnection())));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) ->
                bus.post(new ItemTooltipEvent(stack, Minecraft.getInstance().player, lines, flag, context)));
    }

    private static <T extends CustomPacketPayload> void registerHandler(PayloadRegistrar.ClientHandler<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(handler.type(), (payload, context) -> handler.handler().handle(payload, new ClientContext(context.player())));
    }

    private record ClientContext(Player player) implements IPayloadContext {
        @Override
        public void reply(CustomPacketPayload payload) {
            ClientPlayNetworking.send(payload);
        }

        @Override
        public void disconnect(Component reason) {
            var connection = Minecraft.getInstance().getConnection();
            if (connection != null) connection.getConnection().disconnect(reason);
        }

        @Override
        public CompletableFuture<Void> enqueueWork(Runnable task) {
            return Minecraft.getInstance().submit(task);
        }

        @Override
        public <T> CompletableFuture<T> enqueueWork(Supplier<T> task) {
            return Minecraft.getInstance().submit(task);
        }

        @Override
        public PacketFlow flow() {
            return PacketFlow.CLIENTBOUND;
        }
    }
}
