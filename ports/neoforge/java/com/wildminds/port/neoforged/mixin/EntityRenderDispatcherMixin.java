package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.fml.ModLoader;
import com.wildminds.port.neoforged.neoforge.client.event.EntityRenderersEvent;
import java.util.Map;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.PlayerModelType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge's EntityRenderDispatcher patch: {@code EntityRenderersEvent.AddLayers} once the renderers are made. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Shadow private Map<EntityType<?>, EntityRenderer<?, ?>> renderers;
    @Shadow private Map<PlayerModelType, AvatarRenderer<AbstractClientPlayer>> playerRenderers;
    @Shadow private Map<PlayerModelType, AvatarRenderer<ClientMannequin>> mannequinRenderers;

    private EntityRendererProvider.Context neoport$context;

    @ModifyArg(method = "onResourceManagerReload", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/EntityRenderers;createEntityRenderers(Lnet/minecraft/client/renderer/entity/EntityRendererProvider$Context;)Ljava/util/Map;"))
    private EntityRendererProvider.Context neoport$keepContext(EntityRendererProvider.Context context) {
        neoport$context = context;
        return context;
    }

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void neoport$addLayers(ResourceManager manager, CallbackInfo ci) {
        ModLoader.postModEvent(c -> new EntityRenderersEvent.AddLayers(renderers, playerRenderers, mannequinRenderers, neoport$context));
    }
}
