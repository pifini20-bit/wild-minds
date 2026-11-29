package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import com.wildminds.liveengine.compat.Meshes;
import com.wildminds.liveengine.compat.Verts;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.IBookSpread;

public final class PageTurn {
   public static final long SHEET_MS = 480L;
   public static final int MAX_SHEETS = 8;
   public static final double SPEED_UP = 1.5;
   public static final double MAX_SPEED = 3.0;
   public static final long MIN_GAP_MS = 60L;
   private static final long MAX_GAP_MS = 70L;
   private static final long FAN_MS = 300L;
   private static final double BEND = 1.2;
   private static final double LEAD = 0.6;
   private static final double BOW = 0.5;
   private static final double CORNER = 0.6;
   private static final double EYE = 800.0;
   private static final int COLUMNS = 20;
   private static final int ROWS = 8;
   private static final int PAGE_W = 192;
   private static final int BOOK_W = 384;
   private static final int BOOK_H = 256;
   private static final int PAPER_TOP = 3;
   private static final int PAPER_BOTTOM = 229;
   private static final float SHADOW = 0.3F;
   private static final float SHEET_Z = 300.0F;
   private static final int OFF_PAGE = -10000;
   private static final long REFRESH_MS = 150L;
   private final Map<Integer, TextureTarget> pictures = new HashMap<>();
   private final List<TextureTarget> spare = new ArrayList<>();
   private int turnFrom = -1;
   private long lastClock;
   private int destination = -1;
   private long destinationDrawn;

   public static int sheetsFor(int spreads) {
      return Math.max(1, Math.min(8, spreads));
   }

   public static long gap(int sheets) {
      return sheets <= 1 ? 0L : Math.min(70L, 300L / (sheets - 1));
   }

   private static double ease(double t) {
      if (t <= 0.0) {
         return 0.0;
      } else {
         return t >= 1.0 ? 1.0 : t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
      }
   }

   public void render(
      GuiGraphicsExtractor graphics,
      Font font,
      IntFunction<IBookSpread> spreadAt,
      boolean forward,
      int fromIndex,
      int toIndex,
      long[] starts,
      int[] fronts,
      int[] backs,
      long clock,
      int leftX,
      int topY,
      float partialTick
   ) {
      int sheets = starts.length;
      if (fromIndex != this.turnFrom || clock < this.lastClock || this.sizeChanged()) {
         this.spare.addAll(this.pictures.values());
         this.pictures.clear();
         this.turnFrom = fromIndex;
         this.destination = -1;
      }

      this.lastClock = clock;
      long now = Util.getMillis();
      if (toIndex != this.destination || now - this.destinationDrawn >= 150L) {
         TextureTarget old = this.pictures.remove(toIndex);
         if (old != null) {
            this.spare.add(old);
         }

         this.destination = toIndex;
         this.destinationDrawn = now;
      }

      PageTurn.Pages pages = new PageTurn.Pages(graphics, font, spreadAt, leftX, topY, partialTick);
      double[] angles = new double[sheets];

      for (int i = 0; i < sheets; i++) {
         angles[i] = Math.PI * ease((clock - starts[i]) / 480.0);
      }

      int topWaiting = -1;
      int topLanded = -1;

      for (int i = 0; i < sheets; i++) {
         if (angles[i] <= 0.0 && topWaiting < 0) {
            topWaiting = i;
         }

         if (angles[i] >= Math.PI) {
            topLanded = i;
         }
      }

      PageTurn.Face stillLeft = pages.face(forward ? fromIndex : toIndex, false);
      PageTurn.Face stillRight = pages.face(forward ? toIndex : fromIndex, true);
      PageTurn.Face[] fronts2 = new PageTurn.Face[sheets];
      PageTurn.Face[] backs2 = new PageTurn.Face[sheets];

      for (int i = 0; i < sheets; i++) {
         boolean shown = angles[i] > 0.0 && angles[i] < Math.PI || i == topWaiting || i == topLanded;
         if (shown) {
            fronts2[i] = pages.face(fronts[i], forward);
            backs2[i] = pages.face(backs[i], !forward);
         }
      }

      graphics.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      Matrix4f flat = graphics.pose().last().pose();
      still(flat, stillLeft, leftX, topY);
      still(flat, stillRight, leftX, topY);
      graphics.pose().pushMatrix();
      graphics.pose().translate((float) (0.0F), (float) (0.0F));
      Matrix4f matrix = graphics.pose().last().pose();

      for (double angle : angles) {
         shadow(matrix, angle, forward, leftX, topY);
      }

      for (int ix = sheets - 1; ix >= 0; ix--) {
         if (fronts2[ix] != null && angles[ix] < Math.PI / 2) {
            sheet(matrix, fronts2[ix], backs2[ix], angles[ix], forward, leftX, topY);
         }
      }

      for (int ixx = 0; ixx < sheets; ixx++) {
         if (fronts2[ixx] != null && angles[ixx] >= Math.PI / 2) {
            sheet(matrix, fronts2[ixx], backs2[ixx], angles[ixx], forward, leftX, topY);
         }
      }

      graphics.pose().popMatrix();
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   public void close() {
      for (TextureTarget picture : this.pictures.values()) {
         picture.destroyBuffers();
      }

      for (TextureTarget picture : this.spare) {
         picture.destroyBuffers();
      }

      this.pictures.clear();
      this.spare.clear();
      this.turnFrom = -1;
      this.destination = -1;
   }

   private static int pictureWidth() {
      return (int)Math.ceil(384.0 * Minecraft.getInstance().getWindow().getGuiScale());
   }

   private static int pictureHeight() {
      return (int)Math.ceil(256.0 * Minecraft.getInstance().getWindow().getGuiScale());
   }

   private boolean sizeChanged() {
      Iterator var1 = this.pictures.values().iterator();
      if (!var1.hasNext()) {
         return false;
      } else {
         TextureTarget picture = (TextureTarget)var1.next();
         return picture.width != pictureWidth() || picture.height != pictureHeight();
      }
   }

   private static void still(Matrix4f matrix, PageTurn.Face face, int leftX, int topY) {
      if (face.texture() != 0) {
         int spine = leftX + 192;
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, face.texture());
         BufferBuilder buffer = Meshes.immediate(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         double outer = face.right() ? spine + 192 : spine - 192;
         double[][] corners = new double[][]{{spine, topY}, {spine, topY + 256}, {outer, topY + 256}, {outer, topY}};

         for (double[] c : corners) {
            Verts.posTexColor(buffer, matrix, (float)c[0], (float)c[1], 0.0F, u(c[0], leftX), v(c[1], topY), 1.0F, 1.0F, 1.0F, 1.0F);
         }

         Meshes.draw(buffer);
      }
   }

   private static float u(double pageX, int leftX) {
      return (float)((pageX - leftX) / 384.0);
   }

   private static float v(double pageY, int topY) {
      return (float)(1.0 - (pageY - topY) / 256.0);
   }

   private static void sheet(Matrix4f matrix, PageTurn.Face front, PageTurn.Face back, double angle, boolean forward, int leftX, int topY) {
      double[][] x = new double[9][21];
      double[][] z = new double[9][21];
      double[][] lean = new double[9][20];
      double seg = 9.6;
      double bend = 1.2 * (0.6 * Math.sin(2.0 * angle) - 0.5 * Math.sin(angle));

      for (int r = 0; r <= 8; r++) {
         double corner = 0.7 + 0.6 * r / 8.0;

         for (int c = 0; c < 20; c++) {
            double a = angle + bend * corner * Math.pow((c + 0.5) / 20.0, 1.6);
            lean[r][c] = a;
            x[r][c + 1] = x[r][c] + Math.cos(a) * seg;
            z[r][c + 1] = z[r][c] + Math.sin(a) * seg;
         }
      }

      grid(matrix, front, true, x, z, lean, seg, forward, leftX, topY);
      grid(matrix, back, false, x, z, lean, seg, forward, leftX, topY);
   }

   private static void grid(
      Matrix4f matrix, PageTurn.Face face, boolean frontSide, double[][] x, double[][] z, double[][] lean, double seg, boolean forward, int leftX, int topY
   ) {
      if (face.texture() != 0) {
         RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
         RenderSystem.setShaderTexture(0, face.texture());
         BufferBuilder buffer = Meshes.immediate(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

         for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 20; c++) {
               double a = (lean[r][c] + lean[r + 1][c]) / 2.0;
               if (Math.cos(a) >= 0.0 == frontSide) {
                  float light = (float)(0.6 + 0.4 * Math.abs(Math.cos(a)));
                  vertex(buffer, matrix, face, x, z, r, c, seg, forward, leftX, topY, light);
                  vertex(buffer, matrix, face, x, z, r + 1, c, seg, forward, leftX, topY, light);
                  vertex(buffer, matrix, face, x, z, r + 1, c + 1, seg, forward, leftX, topY, light);
                  vertex(buffer, matrix, face, x, z, r, c + 1, seg, forward, leftX, topY, light);
               }
            }
         }

         Meshes.draw(buffer);
      }
   }

   private static void vertex(
      BufferBuilder buffer,
      Matrix4f matrix,
      PageTurn.Face face,
      double[][] x,
      double[][] z,
      int r,
      int c,
      double seg,
      boolean forward,
      int leftX,
      int topY,
      float light
   ) {
      int spine = leftX + 192;
      double middle = topY + 128.0;
      double pageY = topY + 256 * r / 8.0;
      double near = 800.0 / (800.0 - z[r][c]);
      double sx = spine + (forward ? x[r][c] : -x[r][c]) * near;
      double sy = middle + (pageY - middle) * near;
      double pageX = face.right() ? spine + c * seg : spine - c * seg;
      Verts.posTexColor(buffer, matrix, (float)sx, (float)sy, 0.0F, u(pageX, leftX), v(pageY, topY), light, light, light, 1.0F);
   }

   private static void shadow(Matrix4f matrix, double angle, boolean forward, int leftX, int topY) {
      double lift = Math.sin(angle);
      if (!(lift <= 0.01)) {
         int spine = leftX + 192;
         double reach = Math.abs(Math.cos(angle)) * 192.0;
         boolean onLiftingSide = Math.cos(angle) >= 0.0;
         double sign = forward == onLiftingSide ? 1.0 : -1.0;
         float far = (float)(spine + sign * reach);
         float alpha = (float)(0.3F * lift);
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         BufferBuilder buffer = Meshes.immediate(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
         float top = topY + 3;
         float bottom = topY + 229;
         Verts.posColor(buffer, matrix, spine, top, -1.0F, 0.0F, 0.0F, 0.0F, alpha);
         Verts.posColor(buffer, matrix, spine, bottom, -1.0F, 0.0F, 0.0F, 0.0F, alpha);
         Verts.posColor(buffer, matrix, far, bottom, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         Verts.posColor(buffer, matrix, far, top, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         Meshes.draw(buffer);
      }
   }

   private record Face(int texture, boolean right) {
   }

   private final class Pages {
      private final GuiGraphicsExtractor graphics;
      private final Font font;
      private final IntFunction<IBookSpread> spreadAt;
      private final int leftX;
      private final int topY;
      private final float partialTick;

      Pages(GuiGraphicsExtractor graphics, Font font, IntFunction<IBookSpread> spreadAt, int leftX, int topY, float partialTick) {
         this.graphics = graphics;
         this.font = font;
         this.spreadAt = spreadAt;
         this.leftX = leftX;
         this.topY = topY;
         this.partialTick = partialTick;
      }

      PageTurn.Face face(int index, boolean right) {
         TextureTarget picture = PageTurn.this.pictures.get(index);
         if (picture == null) {
            IBookSpread spread = this.spreadAt.apply(index);
            if (spread == null) {
               return new PageTurn.Face(0, right);
            }

            picture = PageTurn.this.spare.isEmpty() ? null : PageTurn.this.spare.remove(PageTurn.this.spare.size() - 1);
            int w = PageTurn.pictureWidth();
            int h = PageTurn.pictureHeight();
            if (picture == null) {
               picture = new TextureTarget(w, h, false, Minecraft.ON_OSX);
            } else if (picture.width != w || picture.height != h) {
               picture.resize(w, h, Minecraft.ON_OSX);
            }

            this.capture(picture, spread);
            PageTurn.this.pictures.put(index, picture);
         }

         return new PageTurn.Face(picture.getColorTextureId(), right);
      }

      private void capture(TextureTarget picture, IBookSpread spread) {
         this.graphics.flush();
         picture.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
         picture.clear(Minecraft.ON_OSX);
         picture.bindWrite(true);
         Matrix4f screen = new Matrix4f(RenderSystem.getProjectionMatrix());
         VertexSorting sorting = RenderSystem.getVertexSorting();
         Matrix4f book = new Matrix4f(screen)
            .m00(0.0052083335F)
            .m30(-(2.0F * this.leftX + 384.0F) / 384.0F)
            .m11(-0.0078125F)
            .m31((2.0F * this.topY + 256.0F) / 256.0F);
         RenderSystem.setProjectionMatrix(book, sorting);
         BookDepth.drawSheet(this.graphics, false, this.leftX, this.topY);
         BookDepth.drawSheet(this.graphics, true, this.leftX, this.topY);
         spread.render(this.graphics, this.font, this.leftX, this.topY, -10000, -10000, this.partialTick);
         this.graphics.flush();
         RenderSystem.setProjectionMatrix(screen, sorting);
         Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
      }
   }
}
