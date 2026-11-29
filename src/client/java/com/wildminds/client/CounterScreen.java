package com.wildminds.client;

import com.wildminds.job.Orders;
import com.wildminds.net.CounterNet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A villager's workshop counter. On the left, the kinds of thing it makes (a toolsmith's pickaxe, axe, shovel, hoe...);
 * above the middle, the materials each comes in (stone, copper, iron, gold, diamond, netherite; those beyond its skill
 * greyed, saying the level it takes); in the middle, the thing chosen: its price, how long it takes, what it is made of
 * and what you must bring, how many to order; on the right, how it is made, step by step (while it is being made, the
 * step it is at, lit, and how far along), and its orders, each with its progress and step. Collect what is done; call
 * off an order of yours; or trade the game's own way.
 */
public final class CounterScreen extends Screen {
   static final int W = 400;
   static final int H = 224;
   static final int ROW = 19;
   static final int ROWS = 9;
   static final int JOB_ROWS = 3;
   // a panel in the game's own grey
   static final int PANEL = 0xFFC6C6C6;
   static final int LIGHT = 0xFFFFFFFF;
   static final int DARK = 0xFF555555;
   static final int EDGE = 0xFF000000;
   static final int INSET = 0xFF8B8B8B;
   static final int INSET_DARK = 0xFF373737;
   static final int WELL = 0xFFA8A8A8;
   static final int LABEL = 0xFF404040;
   static final int SOFT = 0xFF6A6A6A;
   static final int GREEN = 0xFF1F7A1F;
   static final int RED = 0xFFA02828;
   static final int PURPLE = 0xFF6A2C8A;
   static final int LIT = 0xFFFFF0A8;
   static final String[] LEVELS = {"", "Novice", "Apprentice", "Journeyman", "Expert", "Master"};

   final int villager;
   CounterNet.Open open;
   CounterNet.@Nullable Live live;
   final Map<String, List<CounterNet.Offer>> kinds = new LinkedHashMap<>();
   String kind = "";
   String material = "";
   int times = 1;
   int kindScroll;
   int left;
   int top;
   Button minus;
   Button plus;
   Button order;
   Button collect;
   Button classic;
   // what else is asked for (Extras), on the Options side of the middle
   boolean options;
   boolean own;
   int care = 1;
   int enchantPick;
   int dye = -1;
   Button toggle;
   Button ownButton;
   Button careButton;
   Button enchantButton;
   Button dyeButton;
   net.minecraft.client.gui.components.EditBox engrave;

   CounterScreen(CounterNet.Open open) {
      super(open.title());
      this.villager = open.villager();
      this.open = open;
      this.sort();
   }

   // ---- from the server

   /** Its counter opened (or its offers changed, as it went up a level). */
   static void opened(CounterNet.Open o) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.screen() instanceof CounterScreen s && s.villager == o.villager()) {
         s.open = o;
         s.sort();
         s.refresh();
      } else {
         mc.gui.setScreen(new CounterScreen(o));
      }
   }

   /** How its work is coming along. */
   static void updated(CounterNet.Live l) {
      if (Minecraft.getInstance().gui.screen() instanceof CounterScreen s && s.villager == l.villager()) {
         s.live = l;
         s.refresh();
      }
   }

   /** Its offers, by kind (as it lists them); the kind and material chosen kept where they still are. */
   void sort() {
      this.kinds.clear();
      for (CounterNet.Offer o : this.open.offers()) {
         this.kinds.computeIfAbsent(o.kind(), k -> new ArrayList<>()).add(o);
      }

      if (!this.kinds.containsKey(this.kind)) {
         this.kind = this.kinds.isEmpty() ? "" : this.kinds.keySet().iterator().next();
         this.material = "";
      }

      this.pickMaterial();
   }

   /** The material chosen, if the kind comes in it; else the best it can make (iron, if it can). */
   void pickMaterial() {
      List<CounterNet.Offer> offers = this.kinds.getOrDefault(this.kind, List.of());
      for (CounterNet.Offer o : offers) {
         if (o.material().equals(this.material)) {
            return;
         }
      }

      CounterNet.Offer best = null;
      for (CounterNet.Offer o : offers) {
         if (best == null || (!this.locked(o) && (this.locked(best) || o.material().equals("iron")))) {
            best = o;
         }
      }

      this.material = best == null ? "" : best.material();
   }

   int level() {
      return this.live != null ? this.live.level() : this.open.level();
   }

   boolean locked(CounterNet.Offer o) {
      return o.level() > this.level();
   }

   /** The thing chosen. */
   CounterNet.@Nullable Offer chosen() {
      List<CounterNet.Offer> offers = this.kinds.get(this.kind);
      if (offers == null || offers.isEmpty()) {
         return null;
      }

      for (CounterNet.Offer o : offers) {
         if (o.material().equals(this.material)) {
            return o;
         }
      }

      return offers.getFirst();
   }

   // ---- the screen

   @Override
   protected void init() {
      this.left = (this.width - W) / 2;
      this.top = (this.height - H) / 2;
      int mid = this.left + 116;
      this.minus = this.addRenderableWidget(Button.builder(Component.literal("-"), b -> this.count(-1)).bounds(mid, this.top + 148, 16, 18).build());
      this.plus = this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.count(1)).bounds(mid + 40, this.top + 148, 16, 18).build());
      this.toggle = this.addRenderableWidget(Button.builder(Component.literal("⚙"), b -> {
         this.options = !this.options;
         this.refresh();
      }).bounds(mid + 60, this.top + 148, 20, 18).build());
      this.order = this.addRenderableWidget(Button.builder(Component.literal("Order"), b -> this.order()).bounds(mid + 82, this.top + 148, 66, 18).build());
      int ox = mid + 4;
      int oy = this.top + 48;
      this.ownButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
         this.own = !this.own;
         this.refresh();
      }).bounds(ox, oy, 140, 16).build());
      this.careButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
         this.care = (this.care + 1) % 3;
         this.refresh();
      }).bounds(ox, oy + 18, 140, 16).build());
      this.enchantButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
         int n = this.enchantOptions().size() + 1;
         this.enchantPick = (this.enchantPick + 1) % n;
         this.refresh();
      }).bounds(ox, oy + 36, 140, 16).build());
      this.dyeButton = this.addRenderableWidget(Button.builder(Component.literal(""), b -> {
         this.dye = this.dye >= 15 ? -1 : this.dye + 1;
         this.refresh();
      }).bounds(ox, oy + 54, 140, 16).build());
      this.engrave = this.addRenderableWidget(new net.minecraft.client.gui.components.EditBox(this.font, ox, oy + 72, 140, 16, Component.literal("Engraving")));
      this.engrave.setMaxLength(com.wildminds.job.Extras.ENGRAVE);
      this.engrave.setHint(Component.literal("Engrave a name...").withStyle(ChatFormatting.DARK_GRAY));
      this.engrave.setResponder(text -> this.refresh());
      this.collect = this.addRenderableWidget(Button.builder(Component.literal("Collect"), b -> this.send(new CounterNet.Collect(this.villager)))
         .bounds(this.left + 268, this.top + 198, 126, 20).build());
      this.classic = this.addRenderableWidget(Button.builder(Component.literal("Classic trades"), b -> this.send(new CounterNet.Classic(this.villager)))
         .bounds(this.left + 6, this.top + 198, 106, 20).tooltip(Tooltip.create(Component.literal("The game's own trades window (or sneak and right-click)."))).build());
      this.refresh();
   }

   void count(int by) {
      this.times = Math.max(1, Math.min(Orders.MAX_TIMES, this.times + by));
      this.refresh();
   }

   void order() {
      CounterNet.Offer o = this.chosen();
      if (o != null) {
         this.send(new CounterNet.Commission(this.villager, o.key(), this.times, this.extras()));
      }
   }

   /** The enchantments the thing chosen can have from it: id, name and level, each level its own choice. */
   record Enchant(String id, String name, int level) {
   }

   List<Enchant> enchantOptions() {
      List<Enchant> out = new ArrayList<>();
      CounterNet.Offer o = this.chosen();
      if (o != null) {
         for (String e : o.enchants()) {
            String[] parts = e.split("\\|");
            if (parts.length == 3) {
               for (int l = 1; l <= Integer.parseInt(parts[2]); l++) {
                  out.add(new Enchant(parts[0], parts[1], l));
               }
            }
         }
      }

      return out;
   }

   /** What else is asked for, as chosen (only what the thing chosen can have). */
   com.wildminds.job.Extras extras() {
      CounterNet.Offer o = this.chosen();
      List<Enchant> enchants = this.enchantOptions();
      Enchant e = this.enchantPick > 0 && this.enchantPick <= enchants.size() ? enchants.get(this.enchantPick - 1) : null;
      return new com.wildminds.job.Extras(this.own, this.care, e == null ? "" : e.id(), e == null ? 0 : e.level(), o != null && o.dyeable() ? this.dye : -1,
         this.engrave == null ? "" : this.engrave.getValue()).clean();
   }

   /** What you are short of to make {@code times} of {@code o} from your own materials ("2 iron ingot"); null if nothing. */
   @Nullable String lacking(CounterNet.Offer o) {
      List<String> out = new ArrayList<>();
      for (String need : o.needItems()) {
         String[] parts = need.split(":");
         if (parts.length != 4) {
            continue;
         }

         var id = net.minecraft.resources.Identifier.fromNamespaceAndPath(parts[1], parts[2]);
         int want = Integer.parseInt(parts[3]) * this.times;
         int have;
         String what;
         if (parts[0].equals("tag")) {
            var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id);
            have = this.count(st -> st.is(tag));
            what = parts[2].replace('_', ' ');
         } else {
            Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
            have = this.count(st -> st.is(item));
            what = new ItemStack(item).getHoverName().getString().toLowerCase(java.util.Locale.ROOT);
         }

         if (have < want) {
            out.add((want - have) + " " + what);
         }
      }

      return out.isEmpty() ? null : String.join(", ", out);
   }

   void send(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
      if (ClientPlayNetworking.canSend(payload.type())) {
         ClientPlayNetworking.send(payload);
      }
   }

   /** The buttons, as things are: what an order would cost, and whether it can be placed (and why not). */
   void refresh() {
      if (this.order == null) {
         return;
      }

      CounterNet.Offer o = this.chosen();
      this.minus.active = this.times > 1;
      this.plus.active = this.times < Orders.MAX_TIMES;
      String why = null;
      int price = 0;
      if (o == null) {
         why = "It makes nothing you can order.";
      } else {
         com.wildminds.job.Extras x = this.extras();
         price = com.wildminds.job.Extras.cost(o.price(), x, this.times);
         String short_ = x.own() ? this.lacking(o) : null;
         int shelf = this.live == null ? 0 : this.live.stock().getOrDefault(o.key(), 0);
         int jobs = this.live == null ? 0 : this.live.jobs().size();
         if (this.locked(o)) {
            why = "Needs " + article(LEVELS[Math.min(5, o.level())]) + " (level " + o.level() + ").";
         } else if (count(Items.EMERALD) < price) {
            why = "You have " + count(Items.EMERALD) + " of the " + price + " emeralds.";
         } else if (short_ != null) {
            why = "For your own materials you are short of " + short_ + ".";
         } else if (!o.brought().isEmpty() && count(o.brought().getItem()) < this.times) {
            why = "Bring " + this.times + " " + o.brought().getHoverName().getString() + (this.times == 1 ? "" : "s") + " for it.";
         } else if (shelf < this.times && jobs >= Orders.MAX_ORDERS) {
            why = "Its hands are full: " + Orders.MAX_ORDERS + " orders already.";
         }
      }

      this.order.active = why == null;
      this.order.setMessage(Component.literal("Order " + price + " ").append(Component.literal("◆").withStyle(ChatFormatting.GREEN)));
      this.order.setTooltip(Tooltip.create(Component.literal(why != null ? why : "Pay " + price + " emerald" + (price == 1 ? "" : "s") + " now; collect it when it is made.")));
      int ready = 0;
      if (this.live != null) {
         for (CounterNet.Job j : this.live.jobs()) {
            if (j.mine() && j.ready()) {
               ready++;
            }
         }
      }

      // the options side
      List<Enchant> enchants = this.enchantOptions();
      if (this.enchantPick > enchants.size()) {
         this.enchantPick = 0;
      }

      boolean dyeable = o != null && o.dyeable();
      this.toggle.setMessage(Component.literal(this.options ? "<" : "⚙"));
      this.toggle.setTooltip(Tooltip.create(Component.literal(this.options ? "Back to the details"
         : "Options: your own materials, care, an enchantment, a colour, an engraving")));
      for (var w : List.of(this.ownButton, this.careButton, this.enchantButton, this.dyeButton)) {
         w.visible = this.options;
      }

      this.engrave.visible = this.options;
      this.ownButton.setMessage(Component.literal("Materials: " + (this.own ? "yours (work only)" : "theirs")));
      this.ownButton.setTooltip(Tooltip.create(Component.literal(this.own ? "You hand over the materials now and pay only for the work."
         : "It uses its own materials (or waits for the miner's). Click to bring your own: cheaper.")));
      this.careButton.setMessage(Component.literal("Care: " + com.wildminds.job.Extras.CARE[this.care]));
      this.careButton.setTooltip(Tooltip.create(Component.literal(switch (this.care) {
         case 0 -> "A quick job: cheaper and faster, but rougher work.";
         case 2 -> "A master's care: dearer and slower. Improves the chance of Legendary, Mythic or Existence-class work.";
         default -> "Its usual care.";
      })));
      Enchant e = this.enchantPick > 0 ? enchants.get(this.enchantPick - 1) : null;
      this.enchantButton.active = !enchants.isEmpty();
      this.enchantButton.setMessage(Component.literal("Enchant: " + (e == null ? "none" : e.name() + " " + com.wildminds.job.Extras.roman(e.level()))));
      this.enchantButton.setTooltip(Tooltip.create(Component.literal(enchants.isEmpty()
         ? (this.level() < 2 ? "A novice can't enchant yet." : "This takes no enchantment.") : "Worked into it as it is made (dearer, and longer).")));
      this.dyeButton.active = dyeable;
      this.dyeButton.setMessage(Component.literal("Colour: " + (!dyeable ? "-" : this.dye < 0 ? "as it comes" : com.wildminds.job.Extras.colour(this.dye))));
      this.collect.active = ready > 0;
      this.collect.setMessage(Component.literal(ready > 0 ? "Collect (" + ready + " ready)" : "Collect"));
   }

   @Override
   public void tick() {
      Minecraft mc = this.minecraft;
      Entity e = mc.level == null ? null : mc.level.getEntity(this.villager);
      if (mc.player == null || e == null || !e.isAlive() || e.distanceTo(mc.player) > 32.0F) {
         this.onClose();
         return;
      }

      this.refresh();
   }

   @Override
   public void removed() {
      this.send(new CounterNet.Close());
      super.removed();
   }

   @Override
   public boolean isPauseScreen() {
      // (the world goes on: the work goes on while you watch)
      return false;
   }

   // ---- drawing

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(g, mouseX, mouseY, partialTick);
      int l = this.left;
      int t = this.top;
      g.fill(l - 1, t - 1, l + W + 1, t + H + 1, EDGE);
      g.fill(l, t, l + W, t + H, PANEL);
      g.fill(l, t, l + W - 1, t + 1, LIGHT);
      g.fill(l, t, l + 1, t + H - 1, LIGHT);
      g.fill(l + 1, t + H - 1, l + W, t + H, DARK);
      g.fill(l + W - 1, t + 1, l + W, t + H, DARK);
      inset(g, l + 6, t + 18, 106, ROWS * ROW + 4);
      inset(g, l + 116, t + 44, 148, 100);
      inset(g, l + 268, t + 28, 126, 86);
      inset(g, l + 268, t + 128, 126, JOB_ROWS * 21 + 4);
   }

   /** A sunken box, as the game's slots are. */
   static void inset(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, WELL);
      g.fill(x, y, x + w - 1, y + 1, INSET_DARK);
      g.fill(x, y, x + 1, y + h - 1, INSET_DARK);
      g.fill(x + 1, y + h - 1, x + w, y + h, LIGHT);
      g.fill(x + w - 1, y + 1, x + w, y + h, LIGHT);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(g, mouseX, mouseY, partialTick);
      int l = this.left;
      int t = this.top;
      // the title: who, their trade and level; and the emeralds you have
      g.text(this.font, this.title, l + 7, t + 6, LABEL, false);
      int titleW = this.font.width(this.title);
      g.text(this.font, " · " + LEVELS[Math.max(1, Math.min(5, this.level()))], l + 7 + titleW, t + 6, SOFT, false);
      String emeralds = Integer.toString(count(Items.EMERALD));
      g.item(new ItemStack(Items.EMERALD), l + W - 22, t + 1);
      g.text(this.font, emeralds, l + W - 24 - this.font.width(emeralds), t + 6, GREEN, false);
      this.drawKinds(g, mouseX, mouseY);
      this.drawChosen(g, mouseX, mouseY);
      this.drawSteps(g, mouseX, mouseY);
      this.drawJobs(g, mouseX, mouseY);
   }

   void drawKinds(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.left + 8;
      int y = this.top + 20;
      List<String> keys = new ArrayList<>(this.kinds.keySet());
      this.kindScroll = Math.max(0, Math.min(this.kindScroll, keys.size() - ROWS));
      for (int i = 0; i < ROWS && i + this.kindScroll < keys.size(); i++) {
         String k = keys.get(i + this.kindScroll);
         List<CounterNet.Offer> offers = this.kinds.get(k);
         CounterNet.Offer first = offers.getFirst();
         int ry = y + i * ROW;
         boolean over = mouseX >= x && mouseX < x + 102 && mouseY >= ry && mouseY < ry + ROW;
         if (k.equals(this.kind)) {
            g.fill(x, ry, x + 102, ry + ROW, 0xFFDADADA);
            g.outline(x, ry, 102, ROW, LIGHT);
         } else if (over) {
            g.fill(x, ry, x + 102, ry + ROW, 0x50FFFFFF);
         }

         // (shown in the material chosen, if it comes in it)
         CounterNet.Offer shown = first;
         boolean any = false;
         for (CounterNet.Offer o : offers) {
            if (o.material().equals(this.material)) {
               shown = o;
            }

            any |= !this.locked(o);
         }

         g.item(shown.icon(), x + 2, ry + 1);
         String name = first.material().isEmpty() ? shown.icon().getHoverName().getString() : first.kindName();
         g.text(this.font, this.trim(name, 78), x + 21, ry + 6, any ? LABEL : SOFT, false);
      }

      if (keys.size() > ROWS) {
         int track = ROWS * ROW;
         int bar = Math.max(12, track * ROWS / keys.size());
         int at = (track - bar) * this.kindScroll / Math.max(1, keys.size() - ROWS);
         g.fill(this.left + 109, this.top + 20 + at, this.left + 111, this.top + 20 + at + bar, DARK);
      }
   }

   void drawChosen(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.left + 116;
      int t = this.top;
      CounterNet.Offer o = this.chosen();
      if (o == null) {
         return;
      }

      // the materials it comes in
      List<CounterNet.Offer> offers = this.kinds.get(this.kind);
      if (offers.size() > 1 || !o.material().isEmpty()) {
         for (int i = 0; i < offers.size(); i++) {
            CounterNet.Offer m = offers.get(i);
            int bx = x + i * 25;
            int by = t + 18;
            boolean picked = m.material().equals(this.material);
            boolean locked = this.locked(m);
            g.fill(bx, by, bx + 22, by + 22, picked ? LIGHT : DARK);
            g.fill(bx + 1, by + 1, bx + 21, by + 21, locked ? 0xFF7A6A6A : picked ? 0xFFE8E8C8 : INSET);
            g.item(m.materialIcon(), bx + 3, by + 3);
            if (locked) {
               g.text(this.font, Integer.toString(m.level()), bx + 15, by + 13, 0xFFFF7070, true);
            }

            if (mouseX >= bx && mouseX < bx + 22 && mouseY >= by && mouseY < by + 22) {
               List<Component> tip = new ArrayList<>();
               tip.add(Component.literal(com.wildminds.job.Products.materialName(m.material())).withStyle(ChatFormatting.WHITE));
               tip.add(Component.literal(m.price() + " emeralds, " + time(m.seconds())).withStyle(ChatFormatting.GRAY));
               if (locked) {
                  tip.add(Component.literal("Needs " + article(LEVELS[Math.min(5, m.level())]) + " (level " + m.level() + ")").withStyle(ChatFormatting.RED));
               }

               g.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
            }
         }
      } else {
         g.text(this.font, "Made one way", x + 2, t + 26, SOFT, false);
      }

      com.wildminds.job.Extras extras = this.extras();
      if (this.options) {
         if (this.dye >= 0 && o.dyeable()) {
            int c = 0xFF000000 | net.minecraft.world.item.DyeColor.byId(this.dye).getTextureDiffuseColor();
            g.fill(x + 132, t + 106, x + 142, t + 116, EDGE);
            g.fill(x + 133, t + 107, x + 141, t + 115, c);
         }
      } else {
         this.drawDetails(g, o, extras, x, t);
      }

      this.drawFoot(g, o, x, t);
   }

   void drawDetails(GuiGraphicsExtractor g, CounterNet.Offer o, com.wildminds.job.Extras extras, int x, int t) {
      // the thing itself
      int px = x + 5;
      int py = t + 49;
      g.pose().pushMatrix();
      g.pose().translate(px, py);
      g.pose().scale(2.0F, 2.0F);
      g.item(o.icon(), 0, 0);
      g.pose().popMatrix();
      int tx = x + 42;
      int ty = t + 49;
      for (FormattedCharSequence line : this.font.split(o.icon().getHoverName(), 102)) {
         g.text(this.font, line, tx, ty, LABEL, false);
         ty += 10;
      }

      ty = Math.max(ty + 2, t + 71);
      int price = com.wildminds.job.Extras.cost(o.price(), extras, this.times);
      g.text(this.font, price + " emerald" + (price == 1 ? "" : "s"), tx, ty, GREEN, false);
      ty += 11;
      g.text(this.font, time((int)Math.round(o.seconds() * this.times * extras.time())), tx, ty, LABEL, false);
      int ly = t + 92;
      List<FormattedCharSequence> needs = this.font.split(FormattedText.of((extras.own() ? "From yours: " : "From: ") + o.needs()
         + (this.times > 1 ? " (each)" : "")), 140);
      for (int i = 0; i < Math.min(2, needs.size()); i++) {
         g.text(this.font, needs.get(i), x + 4, ly, SOFT, false);
         ly += 10;
      }

      if (!o.brought().isEmpty()) {
         g.text(this.font, this.trim("You bring: " + this.times + " " + o.brought().getHoverName().getString(), 140), x + 4, ly, PURPLE, false);
         ly += 10;
      }

      String with = extras.said(this.enchantPick > 0 && this.enchantPick <= this.enchantOptions().size()
         ? this.enchantOptions().get(this.enchantPick - 1).name() : "").replace("your materials", "yours");
      if (!with.isEmpty()) {
         g.text(this.font, this.trim("With " + with, 140), x + 4, ly, PURPLE, false);
         ly += 10;
      }

      int shelf = this.live == null || extras.own() ? 0 : this.live.stock().getOrDefault(o.key(), 0);
      if (shelf > 0) {
         g.text(this.font, "Ready on the shelf: " + shelf, x + 4, ly, GREEN, false);
      } else if (this.locked(o)) {
         g.text(this.font, "Needs " + article(LEVELS[Math.min(5, o.level())]) + " (level " + o.level() + ")", x + 4, ly, RED, false);
      }

   }

   void drawFoot(GuiGraphicsExtractor g, CounterNet.Offer o, int x, int t) {
      // how many
      int n = this.times * o.each();
      String many = "×" + this.times + (o.each() > 1 ? " (" + n + ")" : "");
      g.text(this.font, many, x + 28 - this.font.width(many) / 2, t + 153, LABEL, false);
      // its last word to you, and what it is about
      if (this.live != null) {
         int sy = t + 171;
         if (!this.live.said().isEmpty()) {
            List<FormattedCharSequence> said = this.font.split(Component.literal("“" + this.live.said() + "”").withStyle(ChatFormatting.ITALIC), 148);
            for (int i = 0; i < Math.min(2, said.size()); i++) {
               g.text(this.font, said.get(i), x, sy, LABEL, false);
               sy += 10;
            }
         }

         String doing = !this.live.waiting().isEmpty() ? this.live.waiting() : this.live.doing();
         if (!doing.isEmpty()) {
            g.text(this.font, this.trim(doing, 148), x, t + 204, SOFT, false);
         }
      }
   }

   void drawSteps(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.left + 268;
      int t = this.top;
      g.text(this.font, "How it's made", x + 1, t + 18, LABEL, false);
      CounterNet.Offer o = this.chosen();
      if (o == null) {
         return;
      }

      // (while this is being made: the step it is at, and how far through it)
      boolean making = this.live != null && this.live.making().equals(o.key()) && this.live.stage() >= 0;
      int at = making ? this.live.stage() : -1;
      List<String> steps = o.stages();
      boolean lacks = false;
      int y = t + 31;
      for (int i = 0; i < steps.size() && i < 7; i++) {
         String station = i < o.stations().size() ? o.stations().get(i) : "";
         boolean lacking = station.startsWith("!");
         lacks |= lacking;
         String name = (i + 1) + ". " + steps.get(i) + (lacking ? " *" : "");
         if (i == at) {
            g.fill(x + 2, y - 1, x + 124, y + 10, LIT);
            g.fill(x + 2, y + 9, x + 2 + 122 * Math.max(0, Math.min(100, this.live.within())) / 100, y + 10, GREEN);
            g.text(this.font, this.trim(name, 120), x + 4, y, LABEL, false);
         } else {
            g.text(this.font, this.trim(name, 120), x + 4, y, i < at ? GREEN : lacking ? 0xFF8A4A2A : making ? SOFT : LABEL, false);
         }

         if (mouseX >= x && mouseX < x + 126 && mouseY >= y - 1 && mouseY < y + 11) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(steps.get(i)).withStyle(ChatFormatting.WHITE));
            String where = lacking ? station.substring(1) : station;
            tip.add(Component.literal(where.isEmpty() ? "At its workstation" : "At " + where).withStyle(ChatFormatting.GRAY));
            if (lacking) {
               tip.add(Component.literal("Its workshop has none: it makes do at its workstation (slower, rougher work).").withStyle(ChatFormatting.GOLD));
            }

            g.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
         }

         y += 12;
      }

      if (!making) {
         g.text(this.font, this.trim(lacks ? "* its workshop lacks this" : "about " + time(o.seconds()) + " each", 120), x + 4, t + 102, SOFT, false);
      }
   }

   void drawJobs(GuiGraphicsExtractor g, int mouseX, int mouseY) {
      int x = this.left + 268;
      int t = this.top;
      int jobs = this.live == null ? 0 : this.live.jobs().size();
      g.text(this.font, "Orders " + jobs + "/" + Orders.MAX_ORDERS, x + 1, t + 118, LABEL, false);
      if (this.live == null) {
         return;
      }

      int y = t + 130;
      int shown = 0;
      for (CounterNet.Job j : this.live.jobs()) {
         if (shown >= JOB_ROWS) {
            g.text(this.font, "+" + (jobs - JOB_ROWS) + " more", x + 80, t + 118, SOFT, false);
            break;
         }

         int ry = y + shown * 21;
         if (j.mine()) {
            g.fill(x + 2, ry, x + 124, ry + 20, 0x30FFFFFF);
         }

         g.item(j.icon(), x + 3, ry + 2);
         String label = (j.times() > 1 ? j.done() + "/" + j.times() + " " : "") + j.name();
         g.text(this.font, this.trim(label, j.mine() && !j.ready() ? 90 : 100), x + 21, ry + 2, LABEL, false);
         if (j.ready()) {
            g.text(this.font, j.mine() ? "Ready!" : "Ready for " + j.who(), x + 21, ry + 11, GREEN, false);
         } else if (j.stage() >= 0) {
            g.fill(x + 21, ry + 12, x + 121, ry + 16, INSET_DARK);
            g.fill(x + 21, ry + 12, x + 21 + j.percent(), ry + 16, GREEN);
            CounterNet.Offer o = this.offer(j.key());
            if (o != null && j.stage() < o.stages().size() && mouseX >= x && mouseX < x + 112 && mouseY >= ry && mouseY < ry + 20) {
               List<Component> tip = new ArrayList<>();
               tip.add(Component.literal(o.stages().get(j.stage()) + " (" + j.percent() + "%)"));
               if (!j.extras().isEmpty()) {
                  tip.add(Component.literal("With " + j.extras()).withStyle(ChatFormatting.LIGHT_PURPLE));
               }

               g.setComponentTooltipForNextFrame(this.font, tip, mouseX, mouseY);
            }
         } else {
            g.text(this.font, this.trim(j.mine() ? "Waiting its turn" : "For " + j.who(), 100), x + 21, ry + 11, SOFT, false);
         }

         if (j.mine() && !j.ready()) {
            int cx = x + 114;
            boolean over = mouseX >= cx && mouseX < cx + 9 && mouseY >= ry + 1 && mouseY < ry + 10;
            g.fill(cx, ry + 1, cx + 9, ry + 10, over ? RED : DARK);
            g.text(this.font, "x", cx + 2, ry + 1, LIGHT, false);
            if (over) {
               g.setTooltipForNextFrame(this.font, Component.literal("Call it off (your emeralds back)"), mouseX, mouseY);
            }
         }

         shown++;
      }

      if (jobs == 0) {
         g.text(this.font, "None yet", x + 4, y + 4, SOFT, false);
      }
   }

   // ---- clicks

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
      if (super.mouseClicked(event, doubled)) {
         return true;
      }

      double mx = event.x();
      double my = event.y();
      // a kind
      int x = this.left + 8;
      int y = this.top + 20;
      if (mx >= x && mx < x + 102 && my >= y && my < y + ROWS * ROW) {
         int i = (int)((my - y) / ROW) + this.kindScroll;
         List<String> keys = new ArrayList<>(this.kinds.keySet());
         if (i >= 0 && i < keys.size()) {
            this.kind = keys.get(i);
            this.pickMaterial();
            this.click();
            this.refresh();
            return true;
         }
      }

      // a material
      List<CounterNet.Offer> offers = this.kinds.getOrDefault(this.kind, List.of());
      int bx = this.left + 116;
      int by = this.top + 18;
      if (my >= by && my < by + 22 && mx >= bx && mx < bx + offers.size() * 25) {
         int i = (int)((mx - bx) / 25);
         if (i >= 0 && i < offers.size() && (mx - bx) - i * 25 < 22) {
            this.material = offers.get(i).material();
            this.click();
            this.refresh();
            return true;
         }
      }

      // calling off an order
      if (this.live != null) {
         int cx = this.left + 268 + 114;
         int shown = 0;
         for (CounterNet.Job j : this.live.jobs()) {
            if (shown >= JOB_ROWS) {
               break;
            }

            int ry = this.top + 130 + shown * 21;
            if (j.mine() && !j.ready() && mx >= cx && mx < cx + 9 && my >= ry + 1 && my < ry + 10) {
               this.send(new CounterNet.Cancel(this.villager, j.index()));
               this.click();
               return true;
            }

            shown++;
         }
      }

      return false;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (mouseX >= this.left + 6 && mouseX < this.left + 112 && mouseY >= this.top + 18 && mouseY < this.top + 18 + ROWS * ROW + 4) {
         this.kindScroll = Math.max(0, Math.min(this.kinds.size() - ROWS, this.kindScroll - (int)Math.signum(scrollY)));
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
   }

   void click() {
      this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   // ---- helpers

   CounterNet.@Nullable Offer offer(String key) {
      for (CounterNet.Offer o : this.open.offers()) {
         if (o.key().equals(key)) {
            return o;
         }
      }

      return null;
   }

   int count(java.util.function.Predicate<ItemStack> which) {
      if (this.minecraft == null || this.minecraft.player == null) {
         return 0;
      }

      Inventory inv = this.minecraft.player.getInventory();
      int n = 0;
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack st = inv.getItem(i);
         if (which.test(st)) {
            n += st.getCount();
         }
      }

      return n;
   }

   /** How many of {@code item} you have. */
   int count(Item item) {
      if (this.minecraft == null || this.minecraft.player == null) {
         return 0;
      }

      Inventory inv = this.minecraft.player.getInventory();
      int n = 0;
      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (s.is(item)) {
            n += s.getCount();
         }
      }

      return n;
   }

   String trim(String s, int width) {
      if (this.font.width(s) <= width) {
         return s;
      }

      return this.font.plainSubstrByWidth(s, width - this.font.width("…")) + "…";
   }

   static String time(int seconds) {
      if (seconds < 60) {
         return seconds + " s";
      }

      int m = seconds / 60;
      int s = seconds % 60;
      return m + " min" + (s >= 5 ? " " + s + " s" : "");
   }

   static String article(String word) {
      return (word.isEmpty() || "AEIOUaeiou".indexOf(word.charAt(0)) < 0 ? "a " : "an ") + word;
   }

   /** Tests: the kind and material chosen, and how many. */
   public void choose(String kind, String material, int times) {
      if (this.kinds.containsKey(kind)) {
         this.kind = kind;
         this.material = material;
         this.pickMaterial();
      }

      this.times = Math.max(1, Math.min(Orders.MAX_TIMES, times));
      this.refresh();
   }

   /** Tests: what else to ask for (your own materials, care, the enchantment at {@code enchantPick}, colour, engraving). */
   public void chooseExtras(boolean own, int care, int enchantPick, int dye, String engrave) {
      this.options = true;
      this.own = own;
      this.care = care;
      this.enchantPick = enchantPick;
      this.dye = dye;
      this.engrave.setValue(engrave);
      this.refresh();
   }

   /** Tests: back to the details side. */
   public void showDetails() {
      this.options = false;
      this.refresh();
   }

   /** Tests: places the order chosen, as its button would. */
   public void placeOrder() {
      this.order();
   }

   /** Tests: collects what is ready, as its button would. */
   public void collectOrders() {
      this.send(new CounterNet.Collect(this.villager));
   }

   /** Tests: the order button's state. */
   public boolean canOrder() {
      return this.order != null && this.order.active;
   }

   public CounterNet.@Nullable Live liveState() {
      return this.live;
   }

   public int villagerId() {
      return this.villager;
   }
}
