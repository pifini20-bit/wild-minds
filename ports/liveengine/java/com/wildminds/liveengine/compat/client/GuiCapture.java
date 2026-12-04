package com.wildminds.liveengine.compat.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Vector4f;

/**
 * GUI drawn into a texture (1.20.1: bind a render target, set a projection, draw with GuiGraphics, flush). 26.2's GUI
 * is extracted, then rendered by a GuiRenderer into the main target with the window's projection; here the drawing is
 * extracted into a GUI state of its own and rendered by a renderer of its own into {@code into}, with a projection
 * {@code guiWidth} x {@code guiHeight} GUI units across the whole target ({@code mixin/client/GuiRendererCaptureMixin}).
 */
public final class GuiCapture {
   private static final Vector4f CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
   @Nullable
   private static GuiRenderer renderer;
   @Nullable
   private static GuiRenderState state;
   @Nullable
   private static RenderTarget target;
   private static float width;
   private static float height;

   private GuiCapture() {
   }

   /** Clears {@code into} to transparent, then draws {@code draw}'s GUI into it (GUI units 0..guiWidth x 0..guiHeight). */
   public static void render(RenderTarget into, float guiWidth, float guiHeight, Consumer<GuiGraphicsExtractor> draw) {
      Minecraft mc = Minecraft.getInstance();
      if (renderer == null) {
         state = new GuiRenderState();
         renderer = new GuiRenderer(state, mc.gameRenderer.featureRenderDispatcher(), List.of());
      }
      RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(into.getColorTexture(), CLEAR, into.getDepthTexture(), 1.0);
      state.reset();
      GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(mc, state, -10000, -10000);
      draw.accept(graphics);
      target = into;
      width = guiWidth;
      height = guiHeight;
      RenderSystem.backupProjectionMatrix();
      try {
         renderer.render();
      } finally {
         target = null;
         RenderSystem.restoreProjectionMatrix();
      }
   }

   /** Whether {@code guiRenderer} is drawing a capture now. */
   public static boolean capturing(Object guiRenderer) {
      return target != null && guiRenderer == renderer;
   }

   public static RenderTarget target() {
      return target;
   }

   public static float width() {
      return width;
   }

   public static float height() {
      return height;
   }
}
