package com.wildminds.client;

import com.wildminds.net.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.resources.Identifier;
import com.wildminds.job.Workstations;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSources;

/**
 * Wild Minds on the client: the speech bubbles and status tags the server sends, drawn over the creatures; a villager's
 * workshop counter; the realm's map; and the water in an ore sluice tinted as water is.
 */
public final class WildMindsClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ClientConfig.load();
      AnvilSword.init();
      RuneInlay.init();
      EngravingProjection.init();
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.smithing.RuneEngraving.Open.TYPE, (p, ctx) -> ctx.client().execute(() -> {
         if (ctx.client().player != null) ctx.client().gui.setScreen(new EngravingScreen(ctx.client().player.getMainHandItem(), p.token(), p.pos()));
      }));
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.smithing.SmithingTableNet.Open.TYPE, (p, ctx) -> ctx.client().execute(() ->
         ctx.client().gui.setScreen(new SmithingTableScreen(p))));
      ClientPlayNetworking.registerGlobalReceiver(Net.Say.TYPE, (payload, context) -> context.client().execute(() -> {
         Bubbles.said(payload);
         com.wildminds.client.folk.Dialogue.said(payload);
      }));
      ClientPlayNetworking.registerGlobalReceiver(Net.Status.TYPE, (payload, context) -> context.client().execute(() -> Bubbles.status(payload)));
      // a villager's workshop counter
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.net.CounterNet.Open.TYPE, (payload, context) -> context.client().execute(() -> CounterScreen.opened(payload)));
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.net.CounterNet.Live.TYPE, (payload, context) -> context.client().execute(() -> CounterScreen.updated(payload)));
      // the realm's map
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.village.RealmMap.Data.TYPE, (payload, context) -> context.client().execute(() -> RealmMapScreen.opened(payload)));
      // the ruin guardian
      net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(com.wildminds.client.guardian.RuinGuardianModel.LAYER,
         com.wildminds.client.guardian.RuinGuardianModel::createBodyLayer);
      net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.wildminds.guardian.Guardians.RUIN_GUARDIAN,
         com.wildminds.client.guardian.RuinGuardianRenderer::new);
      // the Wild Folk: drawn as players are, in skins of their own
      net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(com.wildminds.client.folk.WildFolkRenderer.BABY,
         com.wildminds.client.folk.WildFolkRenderer::babyLayer);
      net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(com.wildminds.client.folk.WildFolkRenderer.BABY_WIDE,
         com.wildminds.client.folk.WildFolkRenderer::babyWideLayer);
      net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.wildminds.folk.Folk.WILD_FOLK,
         com.wildminds.client.folk.WildFolkRenderers::new);
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.folk.Landmarks.Open.TYPE, (p, ctx) -> ctx.client().execute(() -> com.wildminds.client.folk.LandmarkScreen.opened(p)));
      ClientPlayNetworking.registerGlobalReceiver(com.wildminds.folk.FolkMenu.Open.TYPE, (p, ctx) -> ctx.client().execute(() -> com.wildminds.client.folk.FolkScreen.opened(p)));
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("wildminds", "dialogue"), com.wildminds.client.folk.Dialogue::draw);
      LevelRenderEvents.END_MAIN.register(ctx -> Bubbles.camera(ctx.levelState().cameraRenderState));
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("wildminds", "bubbles"), Bubbles::draw);
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         Bubbles.tick();
         com.wildminds.client.folk.Dialogue.tick();
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         Bubbles.clear();
         com.wildminds.client.folk.Dialogue.clear();
      });
      // the water running through an ore sluice: the colour of the water about it
      BlockColorRegistry.register(List.of(BlockTintSources.water()), Workstations.ORE_SLUICE);
   }
}
