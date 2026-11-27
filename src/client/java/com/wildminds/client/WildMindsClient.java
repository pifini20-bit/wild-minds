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
 * Wild Minds on the client: the speech bubbles and status tags the server sends, drawn over the creatures; and the
 * water in an ore sluice tinted as water is.
 */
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
      // the water running through an ore sluice: the colour of the water about it
      BlockColorRegistry.register(List.of(BlockTintSources.water()), Workstations.ORE_SLUICE);
      // the molten metals, flowing as fluids do
      for (com.wildminds.smithing.Molten m : com.wildminds.smithing.Molten.values()) {
         net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry.register(com.wildminds.smithing.Smithing.still(m),
            com.wildminds.smithing.Smithing.flowing(m), new net.minecraft.client.renderer.block.FluidModel.Unbaked(
               new net.minecraft.client.resources.model.sprite.Material(Identifier.fromNamespaceAndPath("wildminds", "block/molten_" + m.id + "_still")),
               new net.minecraft.client.resources.model.sprite.Material(Identifier.fromNamespaceAndPath("wildminds", "block/molten_" + m.id + "_flow")),
               null, null));
      }

      // the smithing screens
      net.minecraft.client.gui.screens.MenuScreens.register(com.wildminds.smithing.Smithing.PART_BUILDER_MENU,
         com.wildminds.client.smithing.PartBuilderScreen::new);
      net.minecraft.client.gui.screens.MenuScreens.register(com.wildminds.smithing.Smithing.TOOL_STATION_MENU,
         com.wildminds.client.smithing.ToolStationScreen::new);
      net.minecraft.client.gui.screens.MenuScreens.register(com.wildminds.smithing.Smithing.TOOL_FORGE_MENU,
         com.wildminds.client.smithing.ToolStationScreen::new);
      net.minecraft.client.gui.screens.MenuScreens.register(com.wildminds.smithing.Smithing.SMELTERY_MENU,
         com.wildminds.client.smithing.SmelteryScreen::new);
   }
}
