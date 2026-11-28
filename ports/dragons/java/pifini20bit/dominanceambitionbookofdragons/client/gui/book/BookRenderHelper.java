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
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;

public class BookRenderHelper {
   public static final int COLOR_TEXT_DARK = 4144959;
   public static final int COLOR_TITLE = 2039583;
   private static final ResourceLocation BOOK_BG_TEXTURE = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/book.png");
   private static final ResourceLocation UNDERLINE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline.png"
   );
   public static final int UNDERLINE_W = 159;
   public static final int UNDERLINE_H = 11;
   private static final ResourceLocation INDEX_ARROW_TEXTURE = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/indexarrow.png"
   );
   public static final int INDEX_ARROW_SIZE = 20;
   private static final ResourceLocation PAGETURN_SMALL_LEFT = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnsmallleft.png"
   );
   private static final ResourceLocation PAGETURN_SMALL_RIGHT = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnsmallright.png"
   );
   private static final ResourceLocation PAGETURN_LARGE_LEFT = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnlargeleft.png"
   );
   private static final ResourceLocation PAGETURN_LARGE_RIGHT = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/pageturnlargeright.png"
   );
   public static final int PAGETURN_LARGE_W = 29;
   public static final int PAGETURN_LARGE_H = 28;
   public static final ResourceLocation PANEL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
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
   private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();
   private static final ResourceLocation SCROLL_BAR = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/scroll_bar.png"
   );
   private static final ResourceLocation SCROLL_NOTCH = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/scroll_bar_notch.png"
   );
   public static final int SCROLL_BAR_W = 3;
   private static final int SCROLL_BAR_H = 153;
   private static final int SCROLL_CAP = 5;
   private static final int SCROLL_NOTCH_W = 7;
   private static final int SCROLL_NOTCH_H = 6;

   public static void drawCenteredText(GuiGraphics graphics, Font font, Component text, int centerX, int y, int color) {
      Component title = BookText.title(text);
      graphics.drawString(font, title, centerX - font.width(title) / 2, y, color, false);
   }

   public static boolean isMouseOver(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
   }

   public static void renderBookBackground(GuiGraphics graphics, int leftX, int topY) {
      graphics.blit(BOOK_BG_TEXTURE, leftX, topY, 0.0F, 0.0F, 384, 256, 384, 256);
   }

   public static void renderOverlayTexture(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h) {
      graphics.blit(texture, x, y, 0.0F, 0.0F, w, h, w, h);
   }

   public static void renderUnderline(GuiGraphics graphics, int x, int y) {
      graphics.blit(UNDERLINE_TEXTURE, x, y, 0.0F, 0.0F, 159, 11, 159, 11);
   }

   public static void renderPanel(GuiGraphics graphics, int x, int y, int w, int h) {
      renderPanel(graphics, PANEL_TEXTURE, 72, x, y, w, h);
   }

   public static int[] drawPanel(GuiGraphics graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color) {
      return drawPanel(graphics, font, lines, x, y, maxWidth, color, true);
   }

   public static int[] drawHint(GuiGraphics graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color) {
      return drawPanel(graphics, font, lines, x, y, maxWidth, color, false);
   }

   private static int[] drawPanel(GuiGraphics graphics, Font font, List<Component> lines, int x, int y, int maxWidth, int color, boolean titled) {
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
         graphics.pose().pushPose();
         graphics.pose().translate(0.0F, 0.0F, 400.0F);
         renderStrip(graphics, px, py, w, h, 3, shown);

         for (int i = 0; i < wrapped.size(); i++) {
            graphics.drawString(font, wrapped.get(i), px + 6, py + 6 + i * pitch, ink, false);
         }

         graphics.pose().popPose();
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

   public static void renderStrip(GuiGraphics graphics, int x, int y, int w, int h, int shadow) {
      renderStrip(graphics, x, y, w, h, shadow, 1.0F);
   }

   public static void renderStrip(GuiGraphics graphics, int x, int y, int w, int h, int shadow, float alpha) {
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

   public static void renderPanel(GuiGraphics graphics, ResourceLocation texture, int size, int x, int y, int w, int h) {
      int third = size / 3;
      int left = Math.min(third, w / 2);
      int right = Math.min(third, w - left);
      int top = Math.min(third, h / 2);
      int bottom = Math.min(third, h - top);
      int innerW = w - left - right;
      int innerH = h - top - bottom;
      graphics.blit(texture, x, y, 0.0F, 0.0F, left, top, size, size);
      graphics.blit(texture, x + w - right, y, size - right, 0.0F, right, top, size, size);
      graphics.blit(texture, x, y + h - bottom, 0.0F, size - bottom, left, bottom, size, size);
      graphics.blit(texture, x + w - right, y + h - bottom, size - right, size - bottom, right, bottom, size, size);

      for (int dx = 0; dx < innerW; dx += third) {
         int span = Math.min(third, innerW - dx);
         graphics.blit(texture, x + left + dx, y, third, 0.0F, span, top, size, size);
         graphics.blit(texture, x + left + dx, y + h - bottom, third, size - bottom, span, bottom, size, size);
      }

      for (int dy = 0; dy < innerH; dy += third) {
         int span = Math.min(third, innerH - dy);
         graphics.blit(texture, x, y + top + dy, 0.0F, third, left, span, size, size);
         graphics.blit(texture, x + w - right, y + top + dy, size - right, third, right, span, size, size);

         for (int dx = 0; dx < innerW; dx += third) {
            graphics.blit(texture, x + left + dx, y + top + dy, third, third, Math.min(third, innerW - dx), span, size, size);
         }
      }
   }

   public static void renderUnderline(GuiGraphics graphics, int x, int y, int w, int h) {
      renderNative(graphics, UNDERLINE_TEXTURE, x, y, w, h);
   }

   public static void forgetSizes() {
      SIZES.clear();
   }

   public static void renderNative(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h) {
      int[] size = SIZES.computeIfAbsent(texture, BookRenderHelper::measure);
      if (size[0] > 0 && size[1] > 0) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         graphics.blit(texture, x + (w - size[0]) / 2, y + (h - size[1]) / 2, 0.0F, 0.0F, size[0], size[1], size[0], size[1]);
         RenderSystem.disableBlend();
      }
   }

   private static int[] measure(ResourceLocation texture) {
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

   public static void renderIndexArrow(GuiGraphics graphics, int x, int y) {
      graphics.blit(INDEX_ARROW_TEXTURE, x, y, 0.0F, 0.0F, 20, 20, 20, 20);
   }

   public static void renderPageTurnLarge(GuiGraphics graphics, int x, int y, boolean isLeft, boolean hovered) {
      graphics.blit(pageTurn(isLeft, hovered), x, y, 0.0F, 0.0F, 29, 28, 29, 28);
   }

   public static ResourceLocation pageTurn(boolean isLeft, boolean hovered) {
      return hovered ? (isLeft ? PAGETURN_LARGE_LEFT : PAGETURN_LARGE_RIGHT) : (isLeft ? PAGETURN_SMALL_LEFT : PAGETURN_SMALL_RIGHT);
   }

   public static void renderScrollBar(GuiGraphics graphics, int x, int y, int h, float share) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      int cap = Math.min(5, h / 2);
      int run = 143;
      graphics.blit(SCROLL_BAR, x, y, 0.0F, 0.0F, 3, cap, 3, 153);

      for (int dy = cap; dy < h - cap; dy += run) {
         graphics.blit(SCROLL_BAR, x, y + dy, 0.0F, 5.0F, 3, Math.min(run, h - cap - dy), 3, 153);
      }

      graphics.blit(SCROLL_BAR, x, y + h - cap, 0.0F, 153 - cap, 3, cap, 3, 153);
      int notchY = y + Math.round((h - 6) * Math.max(0.0F, Math.min(1.0F, share)));
      graphics.blit(SCROLL_NOTCH, x + -2, notchY, 0.0F, 0.0F, 7, 6, 7, 6);
      RenderSystem.disableBlend();
   }

   public static void renderScaledTexture(GuiGraphics graphics, ResourceLocation texture, int x, int y, int renderW, int renderH, int texW, int texH) {
      if (texW != 0 && texH != 0 && renderW != 0 && renderH != 0) {
         graphics.pose().pushPose();
         graphics.pose().translate(x, y, 0.0F);
         graphics.pose().scale((float)renderW / texW, (float)renderH / texH, 1.0F);
         graphics.blit(texture, 0, 0, 0.0F, 0.0F, texW, texH, texW, texH);
         graphics.pose().popPose();
      }
   }
}
