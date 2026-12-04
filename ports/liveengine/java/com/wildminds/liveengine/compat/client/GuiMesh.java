package com.wildminds.liveengine.compat.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Quads drawn in the GUI as one element (1.20.1 drew them immediately with a BufferBuilder): positions in GUI units
 * under the GUI pose at submission, a colour each, and texture coordinates when textured. Overlapping elements draw in
 * the order they are added, as 1.20.1's immediate draws did.
 */
public final class GuiMesh implements GuiElementRenderState {
   private final RenderPipeline pipeline;
   private final TextureSetup textures;
   private final Matrix3x2f pose;
   private final float[] xy;
   @Nullable
   private final float[] uv;
   private final int[] colors;
   @Nullable
   private final ScreenRectangle scissor;
   private final ScreenRectangle bounds;

   private GuiMesh(RenderPipeline pipeline, TextureSetup textures, Matrix3x2f pose, float[] xy, @Nullable float[] uv, int[] colors,
      @Nullable ScreenRectangle scissor) {
      this.pipeline = pipeline;
      this.textures = textures;
      this.pose = pose;
      this.xy = xy;
      this.uv = uv;
      this.colors = colors;
      this.scissor = scissor;
      float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
      Vector2f p = new Vector2f();
      for (int i = 0; i < xy.length; i += 2) {
         pose.transformPosition(xy[i], xy[i + 1], p);
         minX = Math.min(minX, p.x);
         minY = Math.min(minY, p.y);
         maxX = Math.max(maxX, p.x);
         maxY = Math.max(maxY, p.y);
      }
      ScreenRectangle box = xy.length == 0 ? ScreenRectangle.empty()
         : new ScreenRectangle((int) Math.floor(minX), (int) Math.floor(minY), (int) Math.ceil(maxX - Math.floor(minX)), (int) Math.ceil(maxY - Math.floor(minY)));
      this.bounds = scissor == null ? box : scissor.intersection(box);
   }

   @Override
   public void buildVertices(VertexConsumer out) {
      for (int v = 0; v < this.colors.length; v++) {
         VertexConsumer c = out.addVertexWith2DPose(this.pose, this.xy[v * 2], this.xy[v * 2 + 1]);
         if (this.uv != null) {
            c.setUv(this.uv[v * 2], this.uv[v * 2 + 1]);
         }
         c.setColor(this.colors[v]);
      }
   }

   @Override
   public RenderPipeline pipeline() {
      return this.pipeline;
   }

   @Override
   public TextureSetup textureSetup() {
      return this.textures;
   }

   @Nullable
   @Override
   public ScreenRectangle scissorArea() {
      return this.scissor;
   }

   @Nullable
   @Override
   public ScreenRectangle bounds() {
      return this.bounds;
   }

   public static Builder textured(TextureSetup textures) {
      return new Builder(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, textures, true);
   }

   public static Builder colored() {
      return new Builder(net.minecraft.client.renderer.RenderPipelines.GUI, TextureSetup.noTexture(), false);
   }

   /** Vertices four to a quad, in order. */
   public static final class Builder {
      private final RenderPipeline pipeline;
      private final TextureSetup textures;
      private final boolean textured;
      private float[] xy = new float[64];
      private float[] uv = new float[64];
      private int[] colors = new int[32];
      private int count;

      private Builder(RenderPipeline pipeline, TextureSetup textures, boolean textured) {
         this.pipeline = pipeline;
         this.textures = textures;
         this.textured = textured;
      }

      public Builder vertex(float x, float y, float u, float v, int argb) {
         if (this.count == this.colors.length) {
            this.xy = java.util.Arrays.copyOf(this.xy, this.xy.length * 2);
            this.uv = java.util.Arrays.copyOf(this.uv, this.uv.length * 2);
            this.colors = java.util.Arrays.copyOf(this.colors, this.colors.length * 2);
         }
         this.xy[this.count * 2] = x;
         this.xy[this.count * 2 + 1] = y;
         this.uv[this.count * 2] = u;
         this.uv[this.count * 2 + 1] = v;
         this.colors[this.count] = argb;
         this.count++;
         return this;
      }

      public Builder vertex(float x, float y, int argb) {
         return this.vertex(x, y, 0.0F, 0.0F, argb);
      }

      /** Adds what was built to the GUI (under its pose and scissor now). */
      public void submit(GuiGraphicsExtractor graphics) {
         if (this.count == 0) {
            return;
         }
         graphics.guiRenderState.addGuiElement(new GuiMesh(this.pipeline, this.textures, new Matrix3x2f(graphics.pose()),
            java.util.Arrays.copyOf(this.xy, this.count * 2), this.textured ? java.util.Arrays.copyOf(this.uv, this.count * 2) : null,
            java.util.Arrays.copyOf(this.colors, this.count), graphics.scissorStack.peek()));
      }
   }
}
