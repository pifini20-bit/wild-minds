package com.wildminds.client.smithing;

import com.wildminds.smithing.Material;
import com.wildminds.smithing.Part;
import com.wildminds.smithing.PartBuilderMenu;
import com.wildminds.smithing.PartItem;
import com.wildminds.smithing.Smithing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The part builder's screen, laid out as Tinkers' Construct's: the pattern and material slots on the left, a button for
 * each part (drawn in the material laid in) in the middle, the part made on the right, and beside it a panel telling
 * what the material makes of each kind of part.
 */
public class PartBuilderScreen extends AbstractContainerScreen<PartBuilderMenu> {
   static final int COLS = 8;
   static final int BX = 13;
   static final int BY = 16;

   public PartBuilderScreen(PartBuilderMenu menu, Inventory inv, Component title) {
      super(menu, inv, title, 176, 196);
      this.inventoryLabelY = 103;
   }

   private int buttonX(int i) {
      return this.leftPos + BX + (i % COLS) * 19;
   }

   private int buttonY(int i) {
      return this.topPos + BY + (i / COLS) * 19;
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF3A2A16, false);
      g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF3A2A16, false);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      Panels.panel(g, Panels.PLANKS, x, y, this.imageWidth, this.imageHeight, 70);
      Panels.slot(g, x + 12, y + 83);
      Panels.slot(g, x + 34, y + 83);
      Panels.bigSlot(g, x + 149, y + 84);
      Panels.arrow(g, x + 100, y + 84, 0xFFE8D7B0);
      Panels.inventory(g, x + 8, y + 114);
      ItemStack pattern = this.menu.getSlot(PartBuilderMenu.PATTERN).getItem();
      ItemStack material = this.menu.getSlot(PartBuilderMenu.MATERIAL).getItem();
      if (pattern.isEmpty()) {
         ghost(g, new ItemStack(Smithing.BLANK_PATTERN), x + 13, y + 84);
      }

      Material m = Material.shaped(material);
      Part chosen = this.menu.chosen();
      for (int i = 0; i < Part.values().length; i++) {
         Part p = Part.values()[i];
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         boolean over = mx >= bx && mx < bx + 18 && my >= by && my < by + 18;
         if (p == chosen) {
            g.fill(bx - 1, by - 1, bx + 19, by + 19, 0xFFF0C040);
         }

         Panels.well(g, bx, by, 18, 18);
         if (over) {
            g.fill(bx + 1, by + 1, bx + 17, by + 17, 0x60FFFFFF);
         }

         g.item(m == null ? new ItemStack(Smithing.part(p)) : PartItem.of(p, m), bx + 1, by + 1);
         if (m != null && material.getCount() < p.cost) {
            g.fill(bx + 1, by + 1, bx + 17, by + 17, 0x90400000);
         }
      }

      this.info(g, x + this.imageWidth + 4, y, m, chosen, pattern, material);
   }

   private static void ghost(GuiGraphicsExtractor g, ItemStack s, int x, int y) {
      g.fakeItem(s, x, y);
      g.fill(x, y, x + 16, y + 16, 0xA08B8B8B);
   }

   /** The panel beside it: the chosen part and its cost, what the material makes of it, and what is wanting. */
   private void info(GuiGraphicsExtractor g, int x, int y, Material m, Part chosen, ItemStack pattern, ItemStack material) {
      int w = 118;
      int h = 172;
      Panels.panel(g, Panels.SPRUCE, x, y, w, h, 120);
      List<Component> lines = new ArrayList<>();
      if (chosen != null) {
         lines.add(Component.translatable("item.wildminds." + chosen.id).withStyle(ChatFormatting.GOLD));
         lines.add(Component.translatable("smithing.wildminds.gui.builder.cost", chosen.cost, material.isEmpty() ? 0 : material.getCount())
            .withStyle(ChatFormatting.GRAY));
      }

      if (m != null) {
         lines.add(m.named().copy().withColor(m.colour));
         lines.add(Component.translatable("smithing.wildminds.gui.head", m.durability, fmt(m.speed), fmt(m.attack),
            Material.tierName(m.tier)).withStyle(ChatFormatting.GRAY));
         lines.add(Component.translatable("smithing.wildminds.gui.handle", fmt(m.handleDurability), fmt(m.handleSpeed), fmt(m.handleAttack))
            .withStyle(ChatFormatting.GRAY));
         lines.add(Component.translatable("smithing.wildminds.gui.extra", m.durability / 4).withStyle(ChatFormatting.GRAY));
         lines.add(m.trait.named().copy().withStyle(ChatFormatting.AQUA).append(Component.literal(": " + m.trait.does).withStyle(ChatFormatting.GRAY)));
      }

      Object[] made = PartBuilderMenu.make(pattern, material, chosen, "");
      if (made[1] != null) {
         lines.add(Component.translatable((String)made[1]).withStyle(ChatFormatting.RED));
      }

      Panels.lines(g, this.font, lines, x + 5, y + 5, w - 10, y + h - 4);
   }

   static String fmt(float f) {
      return String.format(java.util.Locale.ROOT, f == Math.round(f) ? "%.0f" : "%.2f", f);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractRenderState(g, mx, my, partial);
      for (int i = 0; i < Part.values().length; i++) {
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         if (mx >= bx && mx < bx + 18 && my >= by && my < by + 18) {
            Part p = Part.values()[i];
            g.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable("item.wildminds." + p.id),
               Component.translatable("smithing.wildminds.gui.builder.cost_only", p.cost).withStyle(ChatFormatting.GRAY)), mx, my);
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
      for (int i = 0; i < Part.values().length; i++) {
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         if (e.x() >= bx && e.x() < bx + 18 && e.y() >= by && e.y() < by + 18) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
            this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
               net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
         }
      }

      return super.mouseClicked(e, twice);
   }
}
