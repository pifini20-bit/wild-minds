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

/** Wild Minds on the client: the speech bubbles and status tags the server sends, drawn over the creatures. */
public final class WildMindsClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ClientConfig.load();
      ClientPlayNetworking.registerGlobalReceiver(Net.Say.TYPE, (payload, context) -> context.client().execute(() -> Bubbles.said(payload)));
      ClientPlayNetworking.registerGlobalReceiver(Net.Status.TYPE, (payload, context) -> context.client().execute(() -> Bubbles.status(payload)));
      LevelRenderEvents.END_MAIN.register(ctx -> Bubbles.camera(ctx.levelState().cameraRenderState));
      HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("wildminds", "bubbles"), Bubbles::draw);
      ClientTickEvents.END_CLIENT_TICK.register(mc -> Bubbles.tick());
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Bubbles.clear());
   }
}
