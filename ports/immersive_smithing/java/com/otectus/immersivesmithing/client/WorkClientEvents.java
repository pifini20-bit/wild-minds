package com.otectus.immersivesmithing.client;

import com.otectus.immersivesmithing.ImmersiveSmithing;

import com.otectus.immersivesmithing.client.work.FocusController;
import com.otectus.immersivesmithing.client.work.WorkEffects;
import com.otectus.immersivesmithing.client.work.WorkHud;
import com.otectus.immersivesmithing.client.work.WorldViewInput;
import com.otectus.immersivesmithing.work.SmithingActionService;
import com.otectus.immersivesmithing.work.WorkLeases;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;

/**
 * Forge-bus client hooks of station work: World-view input, the focus lifecycle and effects each tick, the work view's
 * field of view (the saved option is never written), and hiding the first-person hands, crosshair and block outline while
 * a work view owns the camera. Registered from {@link ClientSetup}, so it only ever loads on a client.
 */
public final class WorkClientEvents {

    /** Fabric 26.2 port: the 1.20.1 Forge-bus hooks, on Fabric's client events and mixin/client (camera, hands, input). */
    public static void register() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            FocusController.tick();
            WorldViewInput.tick();
            WorkEffects.tick();
        });
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !FocusController.overridesView());
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.replaceElement(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR,
                original -> (g, delta) -> {
                    if (!FocusController.overridesView()) original.extractRenderState(g, delta);
                });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(
                net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CROSSHAIR, ImmersiveSmithing.id("work_status"),
                (g, delta) -> renderWorldStatus(g, g.guiWidth(), g.guiHeight()));
    }

    public static void onLoggingOut() {
        FocusController.reset();
        WorkEffects.stopAll();
    }

    /** The World-view status readout (the focused view draws its own, larger one). */
    static void renderWorldStatus(GuiGraphicsExtractor graphics, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gui.hud.isHidden() || mc.gui.screen() != null || FocusController.active()) return;
        BlockPos pos = WorldViewInput.lookedAtStation();
        if (pos == null) return;
        WorkLeases.Station kind = SmithingActionService.stationOf(mc.level.getBlockEntity(pos));
        if (kind == null) return;
        WorkHud.renderWorld(graphics, mc.font, mc.level, pos, kind, width, height);
    }

    private WorkClientEvents() {}
}
