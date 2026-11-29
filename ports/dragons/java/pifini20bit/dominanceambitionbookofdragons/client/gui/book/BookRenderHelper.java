package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;

public class BookRenderHelper {
   public static final int COLOR_TEXT_DARK = 4144959;
   public static final int COLOR_TITLE = 2039583;
   private static final Identifier BOOK_BG_TEXTURE = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/book.png");
   private static final Identifier UNDERLINE_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline.png"
   );
   public static final int UNDERLINE_W = 159;
   public static final int UNDERLINE_H = 11;
   private static final Identifier INDEX_ARROW_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/indexarrow.png"
   );
   public static final int INDEX_ARROW_SIZE = 20;
   private static final Identifier PAGETURN_SMALL_LEFT = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnsmallleft.png"
   );
   private static final Identifier PAGETURN_SMALL_RIGHT = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnsmallright.png"
   );
   private static final Identifier PAGETURN_LARGE_LEFT = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnlargeleft.png"
   );
   private static final Identifier PAGETURN_LARGE_RIGHT = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnlargeright.png"
   );
   public static final int PAGETURN_LARGE_W = 29;
   public static final int PAGETURN_LARGE_H = 28;
   public static final Identifier PANEL_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/tooltipbacking.png"
   );
   public static final int PANEL_SIZE = 72;
   private static final int SHADOW = 3;
   private static final float SHADOW_ALPHA = 0.35F;
   public static final int PANEL_PAD = 6;
   private static final long EASE_IN_MS = 140L;
   private static final int EASE_SLIDE = 6;
   private static final int MIN_TEXT_ALPHA = 8;
   private static final long EASE_GONE_MS = 100L;
   private static final Map<String, long[]> SHOWN = new HashMap<>();
   private static final Map<Identifier, int[]> SIZES = new HashMap<>();
   private static final Identifier SCROLL_BAR = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/scroll_bar.png"
   );
   private static final Identifier SCROLL_NOTCH = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/scroll_bar_notch.png"
   );
   public static final int SCROLL_BAR_W = 3;
   private static final int SCROLL_BAR_H = 153;
   private static final int SCROLL_CAP = 5;
   private static final int SCROLL_NOTCH_W = 7;
   private static final int SCROLL_NOTCH_H = 6;

   public static void drawCenteredText(GuiGraphicsExtractor graphics, Font font, Component text, int centerX, int y, int color) {
      Component title = BookText.title(text);
      graphics.text(font, title, centerX - font.width(title) / 2, y, color, false);
   }

   public static boolean isMouseOver(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
   }

   public static void renderBookBackground(GuiGraphicsExtractor graphics, int leftX, int topY) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, BOOK_BG_TEXTURE, leftX, topY, (float) (0.0F), (float) (0.0F), 384, 256, 384, 256);
   }

   public static void renderOverlayTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x, y, (float) (0.0F), (float) (0.0F), w, h, w, h);
   }

   public static void renderUnderline(GuiGraphicsExtractor graphics, int x, int y) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, UNDERLINE_TEXTURE, x, y, (float) (0.0F), (float) (0.0F), 159, 11, 159, 11);
   }

   public static void renderPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
      renderPanel(graphics, PANEL_TEXTURE, 72, x, y, w, h);
   }

   public static int[] drawPanel(GuiGraphicsExtractor graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color) {
      return drawPanel(graphics, font, lines, x, y, maxWidth, color, true);
   }

   public static int[] drawHint(GuiGraphicsExtractor graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color) {
      return drawPanel(graphics, font, lines, x, y, maxWidth, color, false);
   }

   private static int[] drawPanel(GuiGraphicsExtractor graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color, boolean titled) {
      List<FormattedCharSequence> wrapped = new ArrayList<>();

      for (int i = 0; i < lines.size(); i++) {
         Component line = i == 0 && titled ? BookText.title(lines.get(i)) : BookText.of(lines.get(i));
         wrapped.addAll(font.split(line, maxWidth));
      }

      if (wrapped.isEmpty()) {
         return null;
      } else {
         int pitch = BookText.line(font);
         int textW = 0;

         for (FormattedCharSequence line : wrapped) {
            textW = Math.max(textW, font.width(line));
         }

         int w = textW + 12;
         int h = wrapped.size() * pitch + 12 - 2;
         int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
         int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
         int px = Math.max(2, Math.min(x + 10, screenW - w - 2));
         int py = Math.max(2, Math.min(y - 6, screenH - h - 2));
         StringBuilder key = new StringBuilder();

         for (Component line : lines) {
            key.append(line.getString()).append('\n');
         }

         float shown = easeIn(key.toString());
         int back = Math.round((1.0F - shown) * 6.0F);
         px -= (px >= x ? 1 : -1) * back;
         py -= (py + h / 2 >= y ? 1 : -1) * back / 2;
         int ink = Math.max(8, Math.round(shown * 255.0F)) << 24 | color & 16777215;
         graphics.pose().pushMatrix();
         graphics.pose().translate((float) (0.0F), (float) (0.0F));
         renderStrip(graphics, px, py, w, h, 3, shown);

         for (int i = 0; i < wrapped.size(); i++) {
            graphics.text(font, wrapped.get(i), px + 6, py + 6 + i * pitch, ink, false);
         }

         graphics.pose().popMatrix();
         return new int[]{px, py, w, h};
      }
   }

   private static float easeIn(String key) {
      long now = Util.getMillis();
      if (SHOWN.size() > 32) {
         SHOWN.values().removeIf(seenx -> now - seenx[1] > 100L);
      }

      long[] seen = SHOWN.get(key);
      if (seen == null || now - seen[1] > 100L) {
         seen = new long[]{now, now};
         SHOWN.put(key, seen);
      }

      seen[1] = now;
      float rest = 1.0F - Math.min(1.0F, (float)(now - seen[0]) / 140.0F);
      return 1.0F - rest * rest * rest;
   }

   public static void renderStrip(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int shadow) {
      renderStrip(graphics, x, y, w, h, shadow, 1.0F);
   }

   public static void renderStrip(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int shadow, float alpha) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      if (shadow > 0) {
         RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.35F * alpha);
         renderPanel(graphics, x + shadow, y + shadow, w, h);
      }

      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
      renderPanel(graphics, x, y, w, h);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
   }

   public static void renderPanel(GuiGraphicsExtractor graphics, Identifier texture, int size, int x, int y, int w, int h) {
      int third = size / 3;
      int left = Math.min(third, w / 2);
      int right = Math.min(third, w - left);
      int top = Math.min(third, h / 2);
      int bottom = Math.min(third, h - top);
      int innerW = w - left - right;
      int innerH = h - top - bottom;
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x, y, (float) (0.0F), (float) (0.0F), left, top, size, size);
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + w - right, y, (float) (size - right), (float) (0.0F), right, top, size, size);
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x, y + h - bottom, (float) (0.0F), (float) (size - bottom), left, bottom, size, size);
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + w - right, y + h - bottom, (float) (size - right), (float) (size - bottom), right, bottom, size, size);

      for (int dx = 0; dx < innerW; dx += third) {
         int span = Math.min(third, innerW - dx);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + left + dx, y, (float) (third), (float) (0.0F), span, top, size, size);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + left + dx, y + h - bottom, (float) (third), (float) (size - bottom), span, bottom, size, size);
      }

      for (int dy = 0; dy < innerH; dy += third) {
         int span = Math.min(third, innerH - dy);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x, y + top + dy, (float) (0.0F), (float) (third), left, span, size, size);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + w - right, y + top + dy, (float) (size - right), (float) (third), right, span, size, size);

         for (int dx = 0; dx < innerW; dx += third) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + left + dx, y + top + dy, (float) (third), (float) (third), Math.min(third, innerW - dx), span, size, size);
         }
      }
   }

   public static void renderUnderline(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
      renderNative(graphics, UNDERLINE_TEXTURE, x, y, w, h);
   }

   public static void forgetSizes() {
      SIZES.clear();
   }

   public static void renderNative(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h) {
      int[] size = SIZES.computeIfAbsent(texture, BookRenderHelper::measure);
      if (size[0] > 0 && size[1] > 0) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x + (w - size[0]) / 2, y + (h - size[1]) / 2, (float) (0.0F), (float) (0.0F), size[0], size[1], size[0], size[1]);
         RenderSystem.disableBlend();
      }
   }

   private static int[] measure(Identifier texture) {
      Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
      if (resource.isEmpty()) {
         return new int[]{0, 0};
      } else {
         try {
            int[] var4;
            try (InputStream in = resource.get().open()) {
               NativeImage image = NativeImage.read(in);

               try {
                  var4 = new int[]{image.getWidth(), image.getHeight()};
               } catch (Throwable var8) {
                  if (image != null) {
                     try {
                        image.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (image != null) {
                  image.close();
               }
            }

            return var4;
         } catch (IOException var10) {
            return new int[]{0, 0};
         }
      }
   }

   public static int crisp(int room) {
      int size = 64;

      while (size > 8 && size > room) {
         size /= 2;
      }

      return size;
   }

   public static void renderIndexArrow(GuiGraphicsExtractor graphics, int x, int y) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, INDEX_ARROW_TEXTURE, x, y, (float) (0.0F), (float) (0.0F), 20, 20, 20, 20);
   }

   public static void renderPageTurnLarge(GuiGraphicsExtractor graphics, int x, int y, boolean isLeft, boolean hovered) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pageTurn(isLeft, hovered), x, y, (float) (0.0F), (float) (0.0F), 29, 28, 29, 28);
   }

   public static Identifier pageTurn(boolean isLeft, boolean hovered) {
      return hovered ? (isLeft ? PAGETURN_LARGE_LEFT : PAGETURN_LARGE_RIGHT) : (isLeft ? PAGETURN_SMALL_LEFT : PAGETURN_SMALL_RIGHT);
   }

   public static void renderScrollBar(GuiGraphicsExtractor graphics, int x, int y, int h, float share) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      int cap = Math.min(5, h / 2);
      int run = 143;
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL_BAR, x, y, (float) (0.0F), (float) (0.0F), 3, cap, 3, 153);

      for (int dy = cap; dy < h - cap; dy += run) {
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL_BAR, x, y + dy, (float) (0.0F), (float) (5.0F), 3, Math.min(run, h - cap - dy), 3, 153);
      }

      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL_BAR, x, y + h - cap, (float) (0.0F), (float) (153 - cap), 3, cap, 3, 153);
      int notchY = y + Math.round((h - 6) * Math.max(0.0F, Math.min(1.0F, share)));
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL_NOTCH, x + -2, notchY, (float) (0.0F), (float) (0.0F), 7, 6, 7, 6);
      RenderSystem.disableBlend();
   }

   public static void renderScaledTexture(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int renderW, int renderH, int texW, int texH) {
      if (texW != 0 && texH != 0 && renderW != 0 && renderH != 0) {
         graphics.pose().pushMatrix();
         graphics.pose().translate((float) (x), (float) (y));
         graphics.pose().scale((float) ((float)renderW / texW), (float) ((float)renderH / texH));
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, 0, 0, (float) (0.0F), (float) (0.0F), texW, texH, texW, texH);
         graphics.pose().popMatrix();
      }
   }
}
