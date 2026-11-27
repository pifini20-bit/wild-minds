package com.wildminds.client.smithing;

import com.wildminds.smithing.Material;
import com.wildminds.smithing.Part;
import com.wildminds.smithing.PartItem;
import com.wildminds.smithing.Smithing;
import com.wildminds.smithing.ToolStationMenu;
import com.wildminds.smithing.ToolType;
import com.wildminds.smithing.Tools;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The tool station's (and the tool forge's) screen, laid out as Tinkers' Construct's: a button for each tool on the left
 * (its parts shown faintly in the slots, where each goes), the slots in the middle, the tool made on the right, and a
 * panel beside it with the tool's stats, traits and modifiers, or what is wanting.
 */
public class ToolStationScreen extends AbstractContainerScreen<ToolStationMenu> {
   private final Map<ToolType, ItemStack> icons = new EnumMap<>(ToolType.class);

   public ToolStationScreen(ToolStationMenu menu, Inventory inv, Component title) {
      super(menu, inv, title, 176, 166);
   }

   private ItemStack icon(ToolType t) {
      return this.icons.computeIfAbsent(t, k -> {
         List<Material> mats = new ArrayList<>();
         for (Part p : k.parts) {
            mats.add(p.role == Part.Role.HANDLE ? Material.WOOD : p.role == Part.Role.EXTRA ? Material.FLINT : Material.IRON);
         }

         return Tools.make(k, mats, this.minecraft.level.registryAccess());
      });
   }

   private List<ToolType> types() {
      List<ToolType> out = new ArrayList<>();
      for (ToolType t : ToolType.values()) {
         if (t.broad() == this.menu.forge || this.menu.forge) {
            out.add(t);
         }
      }

      return out;
   }

   private int cols() {
      return this.menu.forge ? 3 : 2;
   }

   private int panelWidth() {
      return this.cols() * 20 + 4;
   }

   private int buttonX(int i) {
      return this.leftPos - this.panelWidth() - 2 + 3 + (i % this.cols()) * 20;
   }

   private int buttonY(int i) {
      return this.topPos + 4 + (i / this.cols()) * 20;
   }

   @Override
   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      int c = this.menu.forge ? 0xFFE8E8E8 : 0xFF3A2A16;
      g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, c, this.menu.forge);
      g.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, c, this.menu.forge);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      List<ToolType> types = this.types();
      int rows = (types.size() + this.cols() - 1) / this.cols();
      Panels.panel(g, this.menu.forge ? Panels.SEARED : Panels.PLANKS, x - this.panelWidth() - 2, y, this.panelWidth(), rows * 20 + 6,
         this.menu.forge ? 40 : 90);
      Panels.panel(g, this.menu.forge ? Panels.SEARED : Panels.PLANKS, x, y, this.imageWidth, this.imageHeight, this.menu.forge ? 30 : 70);
      ToolType shown = this.menu.shown();
      for (int i = 0; i < types.size(); i++) {
         ToolType t = types.get(i);
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         if (t == shown) {
            g.fill(bx - 1, by - 1, bx + 19, by + 19, 0xFFF0C040);
         }

         Panels.well(g, bx, by, 18, 18);
         if (mx >= bx && mx < bx + 18 && my >= by && my < by + 18) {
            g.fill(bx + 1, by + 1, bx + 17, by + 17, 0x60FFFFFF);
         }

         g.item(this.icon(t), bx + 1, by + 1);
      }

      for (int i = 0; i < ToolStationMenu.INPUTS; i++) {
         int[] at = ToolStationMenu.AT[i];
         boolean used = i < shown.parts.size();
         Panels.slot(g, x + at[0] - 1, y + at[1] - 1);
         if (!used) {
            g.fill(x + at[0], y + at[1], x + at[0] + 16, y + at[1] + 16, 0x50000000);
         } else if (this.menu.getSlot(i).getItem().isEmpty()) {
            // where this tool's part goes, shown faintly
            g.fakeItem(new ItemStack(Smithing.part(shown.parts.get(i))), x + at[0], y + at[1]);
            g.fill(x + at[0], y + at[1], x + at[0] + 16, y + at[1] + 16, 0xA88B8B8B);
         }
      }

      Panels.bigSlot(g, x + 124, y + 35);
      Panels.arrow(g, x + 92, y + 35, this.menu.forge ? 0xFFD0D4DA : 0xFFE8D7B0);
      Panels.inventory(g, x + 8, y + 84);
      this.info(g, x + this.imageWidth + 4, y);
   }

   /** The panel beside it: the tool made, with its stats; or the tool shown and what it takes; and what is wanting. */
   private void info(GuiGraphicsExtractor g, int x, int y) {
      int w = 128;
      int h = this.imageHeight;
      Panels.panel(g, this.menu.forge ? Panels.SEARED_STONE : Panels.SPRUCE, x, y, w, h, 120);
      List<Component> lines = new ArrayList<>();
      ToolStationMenu.Outcome o = this.menu.outcome();
      if (!o.made().isEmpty()) {
         List<Component> tip = Screen.getTooltipFromItem(this.minecraft, o.made());
         lines.addAll(tip);
      } else {
         ToolType t = this.menu.shown();
         lines.add(Component.translatable("item.wildminds." + t.id).withStyle(ChatFormatting.GOLD));
         for (Part p : t.parts) {
            lines.add(Component.literal("- ").append(Component.translatable("item.wildminds." + p.id)).withStyle(ChatFormatting.GRAY));
         }

         lines.add(Component.translatable("smithing.wildminds.gui.station.does." + t.id).withStyle(ChatFormatting.DARK_AQUA));
         if (t.broad() && !this.menu.forge) {
            lines.add(Component.translatable("smithing.wildminds.gui.station.needs_forge").withStyle(ChatFormatting.GOLD));
         }

         if (o.why() != null) {
            lines.add(Component.translatable(o.why()).withStyle(ChatFormatting.RED));
         }
      }

      Panels.lines(g, this.font, lines, x + 5, y + 5, w - 10, y + h - 4);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractRenderState(g, mx, my, partial);
      List<ToolType> types = this.types();
      for (int i = 0; i < types.size(); i++) {
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         if (mx >= bx && mx < bx + 18 && my >= by && my < by + 18) {
            g.setTooltipForNextFrame(this.font, Component.translatable("item.wildminds." + types.get(i).id), mx, my);
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
      List<ToolType> types = this.types();
      for (int i = 0; i < types.size(); i++) {
         int bx = this.buttonX(i);
         int by = this.buttonY(i);
         if (e.x() >= bx && e.x() < bx + 18 && e.y() >= by && e.y() < by + 18) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, types.get(i).ordinal());
            this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
               net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
         }
      }

      return super.mouseClicked(e, twice);
   }

   @SuppressWarnings("unused")
   private static ItemStack part(Part p, Material m) {
      return PartItem.of(p, m);
   }
}
