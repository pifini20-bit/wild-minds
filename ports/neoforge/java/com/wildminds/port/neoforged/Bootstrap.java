package com.wildminds.port.neoforged;

import com.wildminds.port.neoforged.fml.DeferredWorkQueue;
import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.fml.config.ConfigTracker;
import com.wildminds.port.neoforged.fml.config.ModConfig;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.wildminds.port.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import com.wildminds.port.neoforged.fml.loading.FMLPaths;
import com.wildminds.port.neoforged.neoforge.capabilities.CapabilityHooks;
import com.wildminds.port.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.common.NeoForgeMod;
import com.wildminds.port.neoforged.neoforge.common.crafting.IngredientTypeSerializers;
import com.wildminds.port.neoforged.neoforge.event.OnDatapackSyncEvent;
import com.wildminds.port.neoforged.neoforge.event.RegisterCommandsEvent;
import com.wildminds.port.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerEvent;
import com.wildminds.port.neoforged.neoforge.event.server.ServerStartedEvent;
import com.wildminds.port.neoforged.neoforge.event.server.ServerStartingEvent;
import com.wildminds.port.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.wildminds.port.neoforged.neoforge.event.server.ServerStoppingEvent;
import com.wildminds.port.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.wildminds.port.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.wildminds.port.neoforged.neoforge.registries.DataPackRegistryEvent;
import com.wildminds.port.neoforged.neoforge.registries.NeoForgeRegistries;
import com.wildminds.port.neoforged.neoforge.registries.NewRegistryEvent;
import com.wildminds.port.neoforged.neoforge.registries.RegisterEvent;
import com.wildminds.port.neoforged.neoforge.server.ServerLifecycleHooks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads the ported NeoForge mods (Mantle, Tinkers' Construct) inside Wild Minds on Fabric, doing what NeoForge's mod
 * loading does: constructs each mod with its event bus, posts the registry events (new registries, datapack registries,
 * then one RegisterEvent per registry, in registry order, which fills every DeferredRegister), capabilities, payloads
 * and the lifecycle events; and forwards the Fabric events that have a NeoForge counterpart to NeoForge's game bus.
 */
public final class Bootstrap implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoForgePort");
    private static boolean loaded;

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        long start = System.nanoTime();
        ServerLifecycleHooks.init();
        // NeoForge's own registries exist before any mod registers into them
        NeoForgeRegistries.INGREDIENT_TYPES.key();
        IngredientTypeSerializers.init();
        com.wildminds.port.neoforged.neoforge.common.world.NoneModifiers.register();

        ModLoader.load(NeoForgeMod.MOD_ID, "NeoForge (port)", "26.1.2", NeoForgeMod.class, "com/wildminds/port/neoforged/neoforge/");
        ModLoader.load("mantle", "Mantle", "1.12.3", slimeknights.mantle.Mantle.class, "slimeknights/mantle/");
        ModLoader.load("tconstruct", "Tinkers' Construct", "3.12.4", slimeknights.tconstruct.TConstruct.class, "slimeknights/tconstruct/");
        // the Live Engine (Dragons Library) and Dragons, when built in (-Pdragons): ported Forge mods on their own platform layer
        loadIfPresent("liveengine", "Live Engine", "1.3", "com.wildminds.liveengine.platform.fabric.LiveEngineMod", "com/wildminds/liveengine/");
        loadIfPresent("dominanceambitionbookofdragons", "Dragons", "1.4.2", "pifini20bit.dominanceambitionbookofdragons.platform.fabric.BookOfDragonsMod",
                "pifini20bit/dominanceambitionbookofdragons/");
        ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.STARTUP, FMLPaths.CONFIGDIR.get());
        ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.COMMON, FMLPaths.CONFIGDIR.get());

        // registries
        NewRegistryEvent newRegistries = new NewRegistryEvent();
        ModLoader.postModEvent(c -> newRegistries);
        newRegistries.fill();
        DataPackRegistryEvent.NewRegistry datapackRegistries = new DataPackRegistryEvent.NewRegistry();
        ModLoader.postModEvent(c -> datapackRegistries);
        datapackRegistries.process();
        List<Registry<?>> registries = new ArrayList<>();
        BuiltInRegistries.REGISTRY.forEach(registries::add);
        for (Registry<?> registry : registries) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            ResourceKey<? extends Registry<?>> key = (ResourceKey) registry.key();
            RegisterEvent event = new RegisterEvent(key, registry);
            ModLoader.postModEvent(c -> event);
        }

        // entity attributes (NeoForge: EntityAttributeCreationEvent; Fabric keeps them in its default attribute registry)
        Map<EntityType<? extends LivingEntity>, AttributeSupplier> attributes = new HashMap<>();
        // NeoForge biome modifiers (ore, geodes, slime spawns) through Fabric's biome API, now that entity types exist
        com.wildminds.port.neoforged.neoforge.common.world.BiomeModifierLoader.load();
        ModLoader.postModEvent(c -> new EntityAttributeCreationEvent(attributes));
        attributes.forEach((type, supplier) -> FabricDefaultAttributeRegistry.register(type, supplier));
        // NeoForge: EntityAttributeModificationEvent adds attributes to existing types (Tinkers adds its own to every living entity)
        Map<EntityType<? extends LivingEntity>, net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder> additions = new HashMap<>();
        ModLoader.postModEvent(c -> new com.wildminds.port.neoforged.neoforge.event.entity.EntityAttributeModificationEvent(additions));
        additions.forEach((type, added) -> {
            Map<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, Double> values = new java.util.LinkedHashMap<>();
            if (net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type)) {
                net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier(type).instances.forEach((attribute, instance) -> values.put(attribute, instance.getBaseValue()));
            }
            added.build().instances.forEach((attribute, instance) -> values.put(attribute, instance.getBaseValue()));
            var merged = net.minecraft.world.entity.ai.attributes.AttributeSupplier.builder();
            values.forEach(merged::add);
            FabricDefaultAttributeRegistry.register(type, merged);
        });

        RegisterCapabilitiesEvent capabilities = new RegisterCapabilitiesEvent();
        ModLoader.postModEvent(c -> capabilities);
        CapabilityHooks.initFinished = true;
        ModLoader.postModEvent(c -> new RegisterPayloadHandlersEvent());
        ModLoader.postModEvent(c -> new FMLCommonSetupEvent(c, DeferredWorkQueue.INSTANCE));
        FabricPotionBrewingBuilder.BUILD.register(builder -> NeoForge.EVENT_BUS.post(new RegisterBrewingRecipesEvent((net.minecraft.world.item.alchemy.PotionBrewing.Builder) builder, net.minecraft.core.RegistryAccess.EMPTY)));
        // NeoForge's own command argument types (NeoForgeMod registers them on NeoForge)
        net.fabricmc.fabric.api.command.v2.ArgumentTypeRegistry.registerArgumentType(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(NeoForgeMod.MOD_ID, "modid"),
                com.wildminds.port.neoforged.neoforge.server.command.ModIdArgument.class,
                net.minecraft.commands.synchronization.SingletonArgumentInfo.contextFree(com.wildminds.port.neoforged.neoforge.server.command.ModIdArgument::modIdArgument));
        bridgeServerEvents();
        bridgeGameplayEvents();
        // NeoForge's game bus holds events until mod loading is done (FML starts it)
        NeoForge.EVENT_BUS.start();
        ModLoader.postModEvent(c -> new FMLLoadCompleteEvent(c, DeferredWorkQueue.INSTANCE));
        LOGGER.info("Loaded the ported NeoForge mods ({}) in {} ms", ModLoader.mods().size(), (System.nanoTime() - start) / 1_000_000);
    }

    private static void loadIfPresent(String modId, String name, String version, String modClass, String packagePrefix) {
        Class<?> c;
        try {
            c = Class.forName(modClass, false, Bootstrap.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return;
        }
        ModLoader.load(modId, name, version, c, packagePrefix);
    }

    /** {@code OnDatapackSyncEvent} for one player (joining) or all, then the recipe types it asked for to each of them. */
    private static void syncData(net.minecraft.server.players.PlayerList players, @org.jetbrains.annotations.Nullable ServerPlayer player) {
        OnDatapackSyncEvent event = NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(players, player));
        var recipes = players.getServer().getRecipeManager().recipeMap();
        event.getRelevantPlayers().forEach(target -> {
            if (net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(target, com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload.TYPE)) {
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(target,
                        com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload.create(event.getRecipeTypesToSend(), recipes));
            }
        });
    }

    /** Fabric events with a NeoForge counterpart, forwarded to NeoForge's game bus. */
    private static void bridgeServerEvents() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> NeoForge.EVENT_BUS.post(new RegisterCommandsEvent(dispatcher, selection, context)));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.SERVER, server.getWorldPath(LevelResource.ROOT).resolve("serverconfig"));
            NeoForge.EVENT_BUS.post(new ServerStartingEvent(server));
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> NeoForge.EVENT_BUS.post(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> NeoForge.EVENT_BUS.post(new ServerStoppingEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            NeoForge.EVENT_BUS.post(new ServerStoppedEvent(server));
            ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.SERVER);
        });
        // NeoForge's data sync: the event, then the recipes of the types mods asked for (RecipeContentPayload)
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(
                com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload.TYPE, com.wildminds.port.neoforged.neoforge.network.payload.RecipeContentPayload.STREAM_CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (joined) syncData(player.level().getServer().getPlayerList(), player);
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) syncData(server.getPlayerList(), null);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(handler.player)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(handler.player)));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> NeoForge.EVENT_BUS.post(new EntityJoinLevelEvent(entity, level)));
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) NeoForge.EVENT_BUS.post(new PlayerTickEvent.Pre(player));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        });
    }

    /** Fabric's interaction and player events, as NeoForge's game events (the rest are fired by the port's mixins). */
    private static void bridgeGameplayEvents() {
        var bus = NeoForge.EVENT_BUS;
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (hit != null) {
                var specific = bus.post(new com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific(player, hand, entity, hit.getLocation().subtract(entity.position())));
                return specific.isCanceled() ? specific.getCancellationResult() : net.minecraft.world.InteractionResult.PASS;
            }
            var event = bus.post(new com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract(player, hand, entity));
            return event.isCanceled() ? event.getCancellationResult() : net.minecraft.world.InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var event = bus.post(new com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, hand, hit.getBlockPos(), hit));
            return event.isCanceled() ? event.getCancellationResult() : net.minecraft.world.InteractionResult.PASS;
        });
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            var event = bus.post(new com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(player, pos, face,
                    com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START));
            return event.isCanceled() ? net.minecraft.world.InteractionResult.FAIL : net.minecraft.world.InteractionResult.PASS;
        });
        // AttackEntityEvent is posted from Player.attack by the port's mixin, like NeoForge does
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, from, to) ->
                bus.post(new com.wildminds.port.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent(entity, slot, from, to)));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) ->
                bus.post(new PlayerEvent.Clone(newPlayer, oldPlayer, !alive)));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                bus.post(new PlayerEvent.PlayerRespawnEvent(newPlayer, alive)));
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) ->
                bus.post(new PlayerEvent.PlayerChangedDimensionEvent(player, from.dimension(), to.dimension())));
        net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.START_TRACKING.register((entity, player) ->
                bus.post(new PlayerEvent.StartTracking(player, entity)));
        net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents.TAGS_LOADED.register((registries, client) ->
                bus.post(client ? new com.wildminds.port.neoforged.neoforge.event.TagsUpdatedEvent.ClientPacketReceived(registries, false)
                        : new com.wildminds.port.neoforged.neoforge.event.TagsUpdatedEvent.ServerDataLoad(null, registries)));
    }

    @Override
    public void onInitialize() {
        load();
    }
}
