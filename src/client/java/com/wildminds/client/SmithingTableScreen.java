package com.wildminds.client;

import com.wildminds.smithing.PlayerSmithing;
import com.wildminds.smithing.SmithingTableNet;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Wild Forge: every form it can make, shown as the item it comes out as in the metal held (the tools and armour above,
 * the forge's own mythic forms in a row of their own below); the chosen one large, with its metal and what it awakens;
 * the cost as items in slots, needed against had; the steps as pictures in slots (cut, heat, strike, quench, the result).
 * The server checks every choice again.
 */
public final class SmithingTableScreen extends Screen {
   static final int W = 320;
   static final int H = 206;
   /** The first of the forge's own (mythic) forms: they sit in a row of their own. */
   static final int MYTHIC = 9;
   static final int CELL = 22;
   // (vanilla's container look: a light grey panel with a lit and a shaded bevel, sunken slots, dark grey labels)
   static final int BODY = 0xffc6c6c6;
   static final int LIGHT = 0xffffffff;
   static final int SHADE = 0xff555555;
   static final int OUTLINE = 0xff000000;
   static final int SLOT_IN = 0xff8b8b8b;
   static final int SLOT_DARK = 0xff373737;
   /** The forge's own forms sit below a line, in slots whose shadowed edge is a deep violet. */
   static final int MYTHIC_EDGE = 0xff4b2a6e;
   static final int GOLD = 0xffe09a00;
   static final int LABEL = 0xff404040;
   static final int TEXT = 0xff404040;
   static final int GOOD = 0xff1d7a1d;
   static final int SHORT = 0xffb3261e;
   static final int STAT = 0xff2b3f9e;
   private final long token;
   private final List<PlayerSmithing.Form> forms = PlayerSmithing.forms();
   private int selected;
   private Button forge;

   public SmithingTableScreen(SmithingTableNet.Open packet) {
      super(Component.literal("The Wild Forge"));
      this.token = packet.token();
      this.selected = Math.max(0, Math.min(packet.selected(), this.forms.size() - 1));
   }

   int left() {
      return this.width / 2 - W / 2;
   }

   int top() {
      return this.height / 2 - H / 2;
   }

   /** The metal or gem in hand (main hand first), or nothing usable. */
   Item held() {
      for (ItemStack s : List.of(this.minecraft.player.getMainHandItem(), this.minecraft.player.getOffhandItem())) {
         if (PlayerSmithing.isMaterial(s.getItem())) {
            return s.getItem();
         }
      }

      return null;
   }

   int count(Item item) {
      int n = 0;
      var inventory = this.minecraft.player.getInventory();
      for (int i = 0; i < inventory.getContainerSize(); i++) {
         if (inventory.getItem(i).is(item)) {
            n += inventory.getItem(i).getCount();
         }
      }

      return n;
   }

   @Override
   protected void init() {
      int x = this.left();
      int y = this.top();
      this.forge = this.addRenderableWidget(Button.builder(Component.literal("Forge this billet"), b -> {
         ClientPlayNetworking.send(new SmithingTableNet.Action(this.token, this.selected, true));
         this.onClose();
      }).bounds(x + 8, y + H - 26, 160, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose()).bounds(x + 176, y + H - 26, W - 184, 20).build());
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
      int x = this.left();
      int y = this.top();
      Item held = this.held();
      Item metal = held == null ? Items.IRON_INGOT : held;
      String[] info = PlayerSmithing.material(metal);
      PlayerSmithing.Form form = this.forms.get(this.selected);
      this.panel(g, x, y, W, H);
      g.text(this.font, this.title, x + 8, y + 7, LABEL, false);
      // every form, as the item it makes
      g.text(this.font, "Forms", x + 8, y + 26, LABEL, false);
      int line = y + this.slotY(MYTHIC) - 6;
      g.fill(x + 8, line, x + 6 + 5 * CELL, line + 1, SHADE);
      g.fill(x + 8, line + 1, x + 6 + 5 * CELL, line + 2, LIGHT);
      int hover = -1;
      for (int i = 0; i < this.forms.size(); i++) {
         int sx = x + this.slotX(i);
         int sy = y + this.slotY(i);
         boolean over = mx >= sx && mx < sx + 20 && my >= sy && my < sy + 20;
         this.slot(g, sx, sy, 20, SLOT_IN, i == this.selected ? GOLD : 0);
         if (i >= MYTHIC) {
            g.fill(sx, sy, sx + 19, sy + 1, MYTHIC_EDGE);
            g.fill(sx, sy, sx + 1, sy + 19, MYTHIC_EDGE);
         }

         g.item(PlayerSmithing.preview(i, metal), sx + 2, sy + 2);
         if (over) {
            g.fill(sx + 1, sy + 1, sx + 19, sy + 19, 0x80ffffff);
         }

         if (over) {
            hover = i;
         }
      }

      // the chosen one, large
      int px = x + 128;
      int py = y + 26;
      this.slot(g, px, py, 58, SLOT_IN, GOLD);
      g.pose().pushMatrix();
      g.pose().translate(px + 5, py + 5);
      g.pose().scale(3.0F, 3.0F);
      g.item(PlayerSmithing.preview(this.selected, metal), 0, 0);
      g.pose().popMatrix();
      int tx = px + 66;
      g.text(this.font, form.name(), tx, py + 2, 0xff202020, false);
      if (held != null) {
         g.item(new ItemStack(held), tx - 1, py + 11);
         g.text(this.font, info[0], tx + 17, py + 15, TEXT, false);
      } else {
         g.text(this.font, "Hold a metal ingot", tx, py + 13, SHORT, false);
         g.text(this.font, "or a diamond", tx, py + 23, SHORT, false);
      }

      g.text(this.font, info[1], tx, py + 33, STAT, false);
      if (!form.gift().isEmpty()) {
         g.text(this.font, form.gift(), tx, py + 45, STAT, false);
      }

      // the cost, under the chosen form: each item in a slot with how many it takes, and how many you have beside it
      int cy = y + 92;
      g.text(this.font, "Cost", px, cy + 5, LABEL, false);
      int cx = px + 30;
      cx = this.cost(g, new ItemStack(metal), held == null ? 0 : this.count(metal), form.units(), cx, cy);
      if (form.sticks() > 0) {
         this.cost(g, new ItemStack(Items.STICK), this.count(Items.STICK), form.sticks(), cx, cy);
      }

      // the steps, as pictures in slots across the panel: cut, heat, hammer (so many blows), quench, and what comes out
      int sy = y + 128;
      g.text(this.font, "Steps", x + 8, sy + 5, LABEL, false);
      String m = info[3];
      ItemStack[] icons = {PlayerSmithing.billetIcon(m, "cold"), PlayerSmithing.billetIcon(m, "hot"), new ItemStack(PlayerSmithing.HAMMER),
         new ItemStack(Items.WATER_BUCKET), PlayerSmithing.preview(this.selected, metal)};
      String[] says = {"cut", "heat", "hammer", "quench", form.name()};
      for (int i = 0; i < icons.length; i++) {
         int ix = x + 50 + i * 58;
         this.slot(g, ix - 1, sy - 1, 18, SLOT_IN, 0);
         g.item(icons[i], ix, sy);
         if (i == 2) {
            g.itemDecorations(this.font, icons[i], ix, sy, String.valueOf(form.blows()));
         }

         g.text(this.font, says[i], ix + 8 - this.font.width(says[i]) / 2, sy + 21, TEXT, false);
         if (i < icons.length - 1) {
            this.arrow(g, ix + 31, sy + 5);
         }
      }

      this.forge.active = held != null;
      super.extractRenderState(g, mx, my, tick);
      if (hover >= 0) {
         PlayerSmithing.Form f = this.forms.get(hover);
         g.setTooltipForNextFrame(this.font, Component.literal(f.name() + ": " + f.units() + " " + info[2] + (f.sticks() > 0 ? ", " + f.sticks() + " sticks" : "")),
            mx, my);
      }
   }

   /** One cost: the item in a slot with how many it takes as its count, as vanilla shows a stack, and "have M" beside it
    * (green when there is enough, red when not). Returns where the next one goes. */
   int cost(GuiGraphicsExtractor g, ItemStack icon, int have, int need, int cx, int cy) {
      this.slot(g, cx - 1, cy - 1, 18, SLOT_IN, 0);
      g.item(icon, cx, cy);
      g.itemDecorations(this.font, icon, cx, cy, String.valueOf(need));
      String b = "have " + have;
      g.text(this.font, b, cx + 21, cy + 5, have >= need ? GOOD : SHORT, false);
      return cx + 21 + this.font.width(b) + 10;
   }

   /** The panel, as a vanilla container's: a black outline with clipped corners, a lit top and left, a shaded bottom and
    * right. */
   void panel(GuiGraphicsExtractor g, int px, int py, int w, int h) {
      g.fill(px + 1, py, px + w - 1, py + h, OUTLINE);
      g.fill(px, py + 1, px + w, py + h - 1, OUTLINE);
      g.fill(px + 1, py + 1, px + w - 1, py + h - 1, SHADE);
      g.fill(px + 1, py + 1, px + w - 3, py + h - 3, LIGHT);
      g.fill(px + 3, py + 3, px + w - 3, py + h - 3, BODY);
   }

   /** A sunken slot {@code size} across, as vanilla's: shadowed at its top and left, lit at its bottom and right; with a
    * coloured rim round it when {@code rim} is not 0. */
   void slot(GuiGraphicsExtractor g, int sx, int sy, int size, int inside, int rim) {
      if (rim != 0) {
         g.outline(sx - 1, sy - 1, size + 2, size + 2, rim);
      }

      g.fill(sx, sy, sx + size, sy + size, inside);
      g.fill(sx, sy, sx + size - 1, sy + 1, SLOT_DARK);
      g.fill(sx, sy, sx + 1, sy + size - 1, SLOT_DARK);
      g.fill(sx + 1, sy + size - 1, sx + size, sy + size, LIGHT);
      g.fill(sx + size - 1, sy + 1, sx + size, sy + size, LIGHT);
   }

   /** An arrow pointing right, in the light grey of a furnace's empty progress arrow. */
   void arrow(GuiGraphicsExtractor g, int ax, int ay) {
      g.fill(ax, ay + 2, ax + 9, ay + 5, SLOT_IN);
      for (int k = 0; k < 4; k++) {
         g.fill(ax + 9 + k, ay + k, ax + 10 + k, ay + 7 - k, SLOT_IN);
      }
   }

   /** Where form {@code i}'s slot sits: the tools (first row) and armour (second), then after a gap the forge's own forms. */
   int slotX(int i) {
      return 8 + (i < 5 ? i : i < MYTHIC ? i - 5 : i - MYTHIC) * CELL;
   }

   int slotY(int i) {
      return 38 + (i < 5 ? 0 : i < MYTHIC ? CELL : 2 * CELL + 8);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (super.mouseClicked(event, doubled)) {
         return true;
      }

      int x = this.left();
      int y = this.top();
      for (int i = 0; i < this.forms.size(); i++) {
         int sx = x + this.slotX(i);
         int sy = y + this.slotY(i);
         if (event.x() >= sx && event.x() < sx + 20 && event.y() >= sy && event.y() < sy + 20) {
            this.selected = i;
            return true;
         }
      }

      return false;
   }

   /** Chooses form {@code index} (as a click on its slot does). */
   public void select(int index) {
      this.selected = Math.floorMod(index, this.forms.size());
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
