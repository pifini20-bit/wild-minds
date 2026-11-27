package com.otectus.immersivesmithing.client;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.client.particle.SparkParticle;
import com.otectus.immersivesmithing.client.renderer.SmithsAnvilRenderer;
import com.otectus.immersivesmithing.client.renderer.SmithsForgeRenderer;
import com.otectus.immersivesmithing.client.renderer.SmithsGrindstoneRenderer;
import com.otectus.immersivesmithing.client.renderer.SmithsTroughRenderer;
import com.otectus.immersivesmithing.client.renderer.StationModels;
import com.otectus.immersivesmithing.client.work.WorkKeys;
import com.otectus.immersivesmithing.client.work.WorkpieceVisuals;
import com.otectus.immersivesmithing.config.ClientConfig;
import com.otectus.immersivesmithing.network.ModNetwork;
import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.port.SimpleChannel;
import com.otectus.immersivesmithing.registry.ModBlockEntities;
import com.otectus.immersivesmithing.registry.ModParticles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.server.packs.PackType;

/**
 * Immersive Smithing's client (1.20.1: ClientSetup and the Forge client events), registered with Fabric. The camera, the
 * hands and the attack and use keys are hooked by the mixins in mixin/client.
 */
public final class ImmersiveSmithingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientConfig.SPEC.load(FabricLoader.getInstance().getConfigDir().resolve(ImmersiveSmithing.MOD_ID + "-client.toml"));

        SimpleChannel.toServer = ClientPlayNetworking::send;
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.CHANNEL.type(), (payload, context) ->
                context.client().execute(() -> ModNetwork.CHANNEL.handle(payload.message(), null)));

        BlockEntityRenderers.register(ModBlockEntities.SMITHS_FORGE.get(), SmithsForgeRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.SMITHS_ANVIL.get(), SmithsAnvilRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.SMITHS_TROUGH.get(), SmithsTroughRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.SMITHS_GRINDSTONE.get(), SmithsGrindstoneRenderer::new);
        StationModels.register();
        ParticleProviderRegistry.getInstance().register(ModParticles.SPARK.get(), SparkParticle.Provider::new);
        WorkKeys.register();
        StationNotices.register();
        WorkClientEvents.register();
        TongsLoadedProperty.register();
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(ImmersiveSmithing.id("workpiece_profiles"), new WorkpieceVisuals());

        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ClientEvents.onTooltip(stack, lines));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.level != null) Port.clientFuel = client.level.fuelValues();
            if (!client.isLocalServer()) Port.registries = handler.registryAccess();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientConfigSync.onLoggingOut(handler.getConnection());
            WorkClientEvents.onLoggingOut();
            StationNotices.onLogout();
            GrindstonePreviews.onLogout();
            Port.clientFuel = null;
            if (!client.isLocalServer()) Port.registries = null;
        });
    }
}
