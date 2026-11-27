package com.wildminds.client.smithing;

import com.wildminds.smithing.Molten;
import com.wildminds.smithing.SmelteryMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * The smeltery's screen, laid out as Tinkers' Construct's: what is melting on the left, each with a bar of its heat; the
 * molten metals in the middle, in layers as they pool (hover for how much; click one to have it pour first); and the
 * lava in its tanks on the right.
 */
public class SmelteryScreen extends AbstractContainerScreen<SmelteryMenu> {
   static final int TX = 80;
   static final int TY = 8;
   static final int TW = 78;
   static final int TH = 124;

   public SmelteryScreen(SmelteryMenu menu, Inventory inv, Component title) {
      super(menu, inv, title, 208, 230);
      this.titleLabelY = -10;
      this.inventoryLabelX = 23;
      this.inventoryLabelY = 137;
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFFE0E0E0, true);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      Panels.panel(g, Panels.SEARED, x, y, this.imageWidth, this.imageHeight, 30);
      int volume = this.menu.volume();
      for (int i = 0; i < SmelteryMenu.SLOTS; i++) {
         int sx = x + 9 + (i % 3) * 22;
         int sy = y + 9 + (i / 3) * 18;
         Panels.slot(g, sx, sy);
         if (i >= volume) {
            g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xC0202020);
            continue;
         }

         // its heat, up the side of its slot
         int heat = this.menu.heat(i);
         g.fill(sx + 18, sy, sx + 21, sy + 18, 0xFF1A1A1A);
         if (heat > 0) {
            int hh = Math.max(1, 16 * heat / 100);
            int colour = heat < 50 ? 0xFFC0401A : heat < 85 ? 0xFFF08020 : 0xFFFFD040;
            g.fill(sx + 19, sy + 17 - hh, sx + 20, sy + 17, colour);
         }
      }

      // the molten metals, the bottom first
      Panels.dark(g, x + TX, y + TY, TW, TH);
      int cap = Math.max(1, this.menu.capacity());
      int bottom = y + TY + TH - 1;
      List<Molten.Melt> pool = this.menu.pool();
      for (Molten.Melt m : pool) {
         int hh = Math.max(2, (int)Math.ceil((double)m.mb() * (TH - 2) / cap));
         int top = Math.max(y + TY + 1, bottom - hh);
         int c = 0xFF000000 | m.into().colour;
         g.fill(x + TX + 1, top, x + TX + TW - 1, bottom, c);
         g.fill(x + TX + 1, top, x + TX + TW - 1, top + 1, 0x60FFFFFF);
         // a few bubbles of shine
         g.fill(x + TX + 6, top + 2, x + TX + 8, Math.min(bottom, top + 4), 0x30FFFFFF);
         bottom = top;
      }

      // the gauge's marks
      for (int k = 1; k < 8; k++) {
         int my2 = y + TY + TH * k / 8;
         g.fill(x + TX + TW - 6, my2, x + TX + TW - 1, my2 + 1, 0x90FFFFFF);
      }

      // the lava in its tanks
      Panels.dark(g, x + 168, y + TY, 30, TH);
      int fuel = this.menu.fuel();
      int lavaH = Math.min(TH - 2, (int)((long)fuel * (TH - 2) / Math.max(4000, fuel)));
      if (lavaH > 0) {
         g.fill(x + 169, y + TY + TH - 1 - lavaH, x + 197, y + TY + TH - 1, 0xFFE8601A);
         g.fill(x + 169, y + TY + TH - 1 - lavaH, x + 197, y + TY + TH - lavaH, 0xFFFFC23A);
      }

      Panels.inventory(g, x + 23, y + 148);
      if (!this.menu.formed()) {
         g.fill(x + TX + 1, y + TY + 50, x + TX + TW - 1, y + TY + 74, 0xC0400000);
         g.centeredText(this.font, Component.translatable("smithing.wildminds.gui.smeltery.broken"), x + TX + TW / 2, y + TY + 58, 0xFFFFD0D0);
      }
   }

   /** Which of the pooled metals is at {@code my} (from the bottom), or -1. */
   private int layerAt(int mx, int my) {
      int x = this.leftPos;
      int y = this.topPos;
      if (mx < x + TX || mx >= x + TX + TW || my < y + TY || my >= y + TY + TH) {
         return -1;
      }

      int cap = Math.max(1, this.menu.capacity());
      int bottom = y + TY + TH - 1;
      List<Molten.Melt> pool = this.menu.pool();
      for (int i = 0; i < pool.size(); i++) {
         int hh = Math.max(2, (int)Math.ceil((double)pool.get(i).mb() * (TH - 2) / cap));
         int top = Math.max(y + TY + 1, bottom - hh);
         if (my >= top && my < bottom) {
            return i;
         }

         bottom = top;
      }

      return -1;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractRenderState(g, mx, my, partial);
      int i = this.layerAt(mx, my);
      if (i >= 0) {
         Molten.Melt m = this.menu.pool().get(i);
         g.setComponentTooltipForNextFrame(this.font, List.of(m.into().named().copy().withColor(m.into().colour),
            Component.translatable("smithing.wildminds.gui.smeltery.amount", m.mb(), m.mb() / Molten.INGOT, (m.mb() % Molten.INGOT) / Molten.NUGGET)
               .withStyle(ChatFormatting.GRAY),
            Component.translatable(i == 0 ? "smithing.wildminds.gui.smeltery.first" : "smithing.wildminds.gui.smeltery.click")
               .withStyle(ChatFormatting.DARK_GRAY)), mx, my);
      } else if (mx >= this.leftPos + TX && mx < this.leftPos + TX + TW && my >= this.topPos + TY && my < this.topPos + TY + TH) {
         g.setTooltipForNextFrame(this.font, Component.translatable("smithing.wildminds.gui.smeltery.capacity",
            this.menu.capacity()).withStyle(ChatFormatting.GRAY), mx, my);
      } else if (mx >= this.leftPos + 168 && mx < this.leftPos + 198 && my >= this.topPos + TY && my < this.topPos + TY + TH) {
         g.setTooltipForNextFrame(this.font, Component.translatable("smithing.wildminds.gui.smeltery.fuel", this.menu.fuel()), mx, my);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
      int i = this.layerAt((int)e.x(), (int)e.y());
      if (i > 0) {
         this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
         return true;
      }

      return super.mouseClicked(e, twice);
   }
}
