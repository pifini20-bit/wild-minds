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

        ModLoader.load(NeoForgeMod.MOD_ID, "NeoForge (port)", "26.1.2", NeoForgeMod.class, "com/wildminds/port/neoforged/neoforge/");
        ModLoader.load("mantle", "Mantle", "1.12.3", slimeknights.mantle.Mantle.class, "slimeknights/mantle/");
        ModLoader.load("tconstruct", "Tinkers' Construct", "3.12.4", slimeknights.tconstruct.TConstruct.class, "slimeknights/tconstruct/");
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
        ModLoader.postModEvent(c -> new EntityAttributeCreationEvent(attributes));
        attributes.forEach((type, supplier) -> FabricDefaultAttributeRegistry.register(type, supplier));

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
        // NeoForge's game bus holds events until mod loading is done (FML starts it)
        NeoForge.EVENT_BUS.start();
        ModLoader.postModEvent(c -> new FMLLoadCompleteEvent(c, DeferredWorkQueue.INSTANCE));
        LOGGER.info("Loaded the ported NeoForge mods ({}) in {} ms", ModLoader.mods().size(), (System.nanoTime() - start) / 1_000_000);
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
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(player.level().getServer().getPlayerList(), joined ? player : null)));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(server.getPlayerList(), null));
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

    @Override
    public void onInitialize() {
        load();
    }
}
