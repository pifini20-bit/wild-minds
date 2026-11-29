package pifini20bit.dominanceambitionbookofdragons.client.gui.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nullable;
import com.wildminds.liveengine.platform.event.ClientEvents;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;

public final class BookStrip {
   private static final int HOLD_MS = 7000;
   private static final int SLIDE_MS = 350;
   private static final int PAD = 7;
   private static final int MAX_WIDTH = 236;
   private static final int MAX_LINES = 2;
   private static final int GAP = 3;
   private static final int SHADOW = 3;
   private static final float SHADOW_ALPHA = 0.35F;
   private static final int MARGIN = 4;
   private static final float MAX_HEIGHT_SHARE = 0.4F;
   private static final Deque<Component> LINES = new ArrayDeque<>();
   private static long shownAt = Long.MIN_VALUE;
   @Nullable
   private static Component reading;

   private BookStrip() {
   }

   public static void clientInit() {
      ClientEvents.HUD_AFTER_HOTBAR.register(BookStrip::draw);
   }

   public static void say(Component line) {
      show(line, false);
   }

   public static void sayReading(Component line) {
      show(line, true);
   }

   private static void show(Component line, boolean isReading) {
      long now = Util.getMillis();
      boolean showing = shownAt != Long.MIN_VALUE && now - shownAt < 7350L;
      if (!showing) {
         LINES.clear();
         reading = null;
         shownAt = now;
      } else if (now - shownAt > 350L) {
         shownAt = now - 350L;
      }

      if (isReading && reading != null) {
         LINES.remove(reading);
         reading = null;
      }

      if (LINES.isEmpty() || !LINES.peekLast().getString().equals(line.getString())) {
         if (LINES.size() >= 2 && LINES.removeFirst() == reading) {
            reading = null;
         }

         LINES.addLast(line);
         if (isReading) {
            reading = line;
         }
      }
   }

   private static void draw(GuiGraphicsExtractor graphics, float partialTick) {
      if (!LINES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         long age = Util.getMillis() - shownAt;
         if (age > 7700L) {
            LINES.clear();
            reading = null;
         } else if (!mc.gui.hud.isHidden() && !(mc.gui.screen() instanceof HudPlacesScreen)) {
            int screenW = mc.getWindow().getGuiScaledWidth();
            int screenH = mc.getWindow().getGuiScaledHeight();
            BookStrip.Strip strip = lay(mc.font, LINES, screenW, screenH);
            int[] at = place(strip, screenW, screenH);
            float shown = age < 350L ? (float)age / 350.0F : (age > 7350L ? 1.0F - (float)(age - 7000L - 350L) / 350.0F : 1.0F);
            shown = Mth.clamp(shown, 0.0F, 1.0F);
            float eased = 1.0F - (1.0F - shown) * (1.0F - shown);
            boolean fromTop = at[1] + strip.h / 2 <= screenH / 2;
            int travel = fromTop ? at[1] + strip.h + 3 + 2 : screenH - at[1] + 2;
            int y = Math.round(at[1] + (fromTop ? -1 : 1) * (1.0F - eased) * travel);
            paint(graphics, mc.font, strip, at[0], y);
         }
      }
   }

   public static int[] sampleBox(Font font, Component sample, int screenW, int screenH) {
      BookStrip.Strip strip = lay(font, List.of(sample), screenW, screenH);
      int[] at = place(strip, screenW, screenH);
      return new int[]{at[0], at[1], strip.w, strip.h};
   }

   public static void drawSample(GuiGraphicsExtractor graphics, Font font, Component sample, int x, int y, int screenW, int screenH) {
      paint(graphics, font, lay(font, List.of(sample), screenW, screenH), x, y);
   }

   private static BookStrip.Strip lay(Font font, Iterable<Component> lines, int screenW, int screenH) {
      int pitch = BookText.line(font);
      int wrapAt = Math.max(40, Math.min(236, screenW - 22 - 3));
      int maxTextH = Math.max(pitch, Math.round(screenH * 0.4F) - 14);
      List<List<FormattedCharSequence>> blocks = new ArrayList<>();

      for (Component line : lines) {
         blocks.add(font.split(BookText.of(line), wrapAt));
      }

      while (blocks.size() > 1 && height(blocks, pitch) > maxTextH) {
         blocks.remove(0);
      }

      List<FormattedCharSequence> newest = blocks.get(0);

      while (newest.size() > 1 && height(blocks, pitch) > maxTextH) {
         newest = newest.subList(0, newest.size() - 1);
      }

      blocks.set(0, newest);
      int textW = 0;

      for (List<FormattedCharSequence> block : blocks) {
         for (FormattedCharSequence row : block) {
            textW = Math.max(textW, font.width(row));
         }
      }

      return new BookStrip.Strip(blocks, textW + 14, height(blocks, pitch) + 14 - 2);
   }

   private static int[] place(BookStrip.Strip strip, int screenW, int screenH) {
      return ModClientConfig.INSTANCE.stripHud.place(screenW, screenH, strip.w, strip.h);
   }

   private static void paint(GuiGraphicsExtractor graphics, Font font, BookStrip.Strip strip, int x, int y) {
      int pitch = BookText.line(font);
      int w = strip.w;
      int h = strip.h;
      graphics.pose().pushMatrix();
      graphics.pose().translate((float) (0.0F), (float) (0.0F));
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.35F);
      BookRenderHelper.renderPanel(graphics, x + 3, y + 3, w, h);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      BookRenderHelper.renderPanel(graphics, x, y, w, h);
      RenderSystem.disableBlend();
      int ty = y + 7;

      for (int b = 0; b < strip.blocks.size(); b++) {
         if (b > 0) {
            ty += 3;
         }

         for (FormattedCharSequence row : strip.blocks.get(b)) {
            graphics.text(font, row, x + (w - font.width(row)) / 2, ty, 4144959, false);
            ty += pitch;
         }
      }

      graphics.pose().popMatrix();
   }

   private static int height(List<List<FormattedCharSequence>> blocks, int pitch) {
      int rows = 0;

      for (List<FormattedCharSequence> block : blocks) {
         rows += block.size();
      }

      return rows * pitch + Math.max(0, blocks.size() - 1) * 3;
   }

   private record Strip(List<List<FormattedCharSequence>> blocks, int w, int h) {
   }
}
