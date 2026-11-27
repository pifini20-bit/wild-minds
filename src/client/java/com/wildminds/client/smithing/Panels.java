package com.wildminds.client.smithing;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * How the smithing screens are drawn, in the manner of Tinkers' Construct's: panels of planks (the part builder, the
 * tool station) or seared bricks (the tool forge, the smeltery), bevelled, with sunken slots, and side panels of text.
 */
final class Panels {
   static final Identifier PLANKS = Identifier.withDefaultNamespace("textures/block/oak_planks.png");
   static final Identifier SPRUCE = Identifier.withDefaultNamespace("textures/block/spruce_planks.png");
   static final Identifier SEARED = Identifier.fromNamespaceAndPath("wildminds", "textures/block/seared_bricks.png");
   static final Identifier SEARED_STONE = Identifier.fromNamespaceAndPath("wildminds", "textures/block/seared_stone.png");

   private Panels() {
   }

   /** A panel of {@code tile}, bevelled, darkened by {@code shade} (alpha 0 to 255). */
   static void panel(GuiGraphicsExtractor g, Identifier tile, int x, int y, int w, int h, int shade) {
      for (int ty = 0; ty < h; ty += 16) {
         for (int tx = 0; tx < w; tx += 16) {
            int bw = Math.min(16, w - tx);
            int bh = Math.min(16, h - ty);
            g.blit(RenderPipelines.GUI_TEXTURED, tile, x + tx, y + ty, 0.0F, 0.0F, bw, bh, 16, 16);
         }
      }

      if (shade > 0) {
         g.fill(x, y, x + w, y + h, shade << 24);
      }

      g.fill(x, y, x + w, y + 1, 0x60FFFFFF);
      g.fill(x, y, x + 1, y + h, 0x60FFFFFF);
      g.fill(x, y + h - 1, x + w, y + h, 0x90000000);
      g.fill(x + w - 1, y, x + w, y + h, 0x90000000);
      g.outline(x - 1, y - 1, w + 2, h + 2, 0xFF141414);
   }

   /** A sunken slot (18 square) with its top left at {@code x}, {@code y}. */
   static void slot(GuiGraphicsExtractor g, int x, int y) {
      well(g, x, y, 18, 18);
   }

   /** A big sunken slot (26 square) round an item at {@code x}, {@code y}. */
   static void bigSlot(GuiGraphicsExtractor g, int x, int y) {
      well(g, x - 5, y - 5, 26, 26);
   }

   static void well(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, 0xFF8B8B8B);
      g.fill(x, y, x + w - 1, y + 1, 0xFF373737);
      g.fill(x, y, x + 1, y + h - 1, 0xFF373737);
      g.fill(x + 1, y + h - 1, x + w, y + h, 0xFFFFFFFF);
      g.fill(x + w - 1, y + 1, x + w, y + h, 0xFFFFFFFF);
   }

   /** A dark sunken well (for tanks and text). */
   static void dark(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, 0xFF1E1E22);
      g.fill(x, y, x + w, y + 1, 0xFF0A0A0C);
      g.fill(x, y, x + 1, y + h, 0xFF0A0A0C);
      g.fill(x, y + h - 1, x + w, y + h, 0xFF5A5A60);
      g.fill(x + w - 1, y, x + w, y + h, 0xFF5A5A60);
   }

   /** The player's inventory slots (three rows and the hotbar) from {@code x}, {@code y}. */
   static void inventory(GuiGraphicsExtractor g, int x, int y) {
      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            slot(g, x - 1 + c * 18, y - 1 + r * 18);
         }
      }

      for (int c = 0; c < 9; c++) {
         slot(g, x - 1 + c * 18, y + 57);
      }
   }

   /** An arrow pointing right (to the output). */
   static void arrow(GuiGraphicsExtractor g, int x, int y, int colour) {
      g.fill(x, y + 3, x + 14, y + 7, colour);
      for (int i = 0; i < 5; i++) {
         g.fill(x + 14 + i, y + i, x + 15 + i, y + 10 - i, colour);
      }
   }

   /** Lines of text, wrapped to {@code w}, from {@code y}; how far down they went. */
   static int lines(GuiGraphicsExtractor g, Font font, List<Component> lines, int x, int y, int w, int maxY) {
      for (Component line : lines) {
         for (FormattedCharSequence part : font.split(line, w)) {
            if (y + 9 > maxY) {
               return y;
            }

            g.text(font, part, x, y, 0xFFFFFFFF, true);
            y += 10;
         }
      }

      return y;
   }

   static Font font() {
      return Minecraft.getInstance().font;
   }
}
