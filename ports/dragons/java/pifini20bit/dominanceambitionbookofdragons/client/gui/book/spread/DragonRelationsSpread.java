package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonPages;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.CreatureIcon;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.network.message.DragonPageMessage;

public class DragonRelationsSpread extends EditableBookSpread {
   private static final int INK = 4144959;
   private static final int FADED = 9075298;
   private static final int HOSTILE = 10035230;
   private static final int WARY = 10511914;
   private static final int FRIENDLY = 3045946;
   private static final int HOVER = 553648127;
   private static final int WELL = 9086577;
   private static final int ILL = 12548451;
   private static final Identifier UNDERLINE = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/underline.png");
   private static final Identifier UNDERLINE_2 = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline2.png"
   );
   private static final Identifier SERPENT = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/memory_bar_backing.png"
   );
   private static final Identifier NOTCH = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/memory_bar_notch.png"
   );
   private static final Identifier NOTCH_NOW = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/memory_bar_notch_red.png"
   );
   private static final int SERPENT_W = 152;
   private static final int SERPENT_H = 150;
   private static final int SLOT_X = 36;
   private static final int[] SLOT_Y = new int[]{16, 49, 82, 115};
   private static final int[] SLOT_W = new int[]{88, 90, 90, 90};
   private static final int SLOT_H = 9;
   private static final int WORD_ABOVE = 15;
   private static final int NOTCH_W = 5;
   private static final int NOTCH_NOW_W = 4;
   private static final int NOTCH_H = 13;
   private static final int IN_MIND = 0;
   private static final int RECENT = 1;
   private static final int KEPT = 2;
   private static final String[] GROUP_TITLES = new String[]{
      "book.dominanceambitionbookofdragons.relations.in_mind",
      "book.dominanceambitionbookofdragons.relations.recent",
      "book.dominanceambitionbookofdragons.relations.kept"
   };
   private static final int ROW = 18;
   private static final String[] BARS = new String[]{"like", "fear", "anger", "familiar"};
   private static final int[] WELL_SIDE = new int[]{1, -1, -1, 1};
   private static final boolean[] SIGNED = new boolean[]{true, true, true, false};
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private final UUID dragon;
   private UUID picked;
   private int pickedGroup;
   private int scroll;
   private DragonRelationsSpread.Line hovered;
   private int hoveredBar = -1;
   private Component hoveredReading;
   private List<DragonRelationsSpread.Line> shown = List.of();
   private static final int DAY_SECONDS = 1200;

   public DragonRelationsSpread(UUID dragon) {
      super(EDITOR);
      this.dragon = dragon;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      this.hovered = null;
      this.hoveredBar = -1;
      ClientDragonPages.ask(this.dragon);
      DragonPageMessage.Page page = ClientDragonPages.get(this.dragon);
      boolean live = page != null && page.live();
      this.shown = live ? lines(page) : List.of();
      this.drawTitle(graphics, font, false, Component.translatable("book.dominanceambitionbookofdragons.dragon.met"), true, leftX, topY);
      if (!live) {
         this.drawText(graphics, font, "LP_LIST", List.of(Component.translatable("book.dominanceambitionbookofdragons.dragon.away")), 9075298, leftX, topY);
      } else {
         this.renderList(graphics, font, leftX, topY, mouseX, mouseY);
         DragonRelationsSpread.Line who = this.pickedOf(this.shown);
         if (who != null) {
            this.renderDetail(graphics, font, who, leftX, topY, mouseX, mouseY);
         }
      }

      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
      if (this.hoveredBar >= 0 && !BookLayoutEditor.ENABLED) {
         BookRenderHelper.drawHint(
            graphics,
            font,
            List.of(this.hoveredReading, Component.translatable("book.dominanceambitionbookofdragons.relations.bar." + BARS[this.hoveredBar])),
            mouseX,
            mouseY,
            170,
            4144959
         );
      }
   }

   private static List<DragonRelationsSpread.Line> lines(DragonPageMessage.Page page) {
      List<List<DragonPageMessage.Acquaintance>> groups = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

      for (DragonPageMessage.Acquaintance a : page.met()) {
         int group = a.tier() == 0 ? 0 : (a.tier() == 2 ? 2 : 1);
         groups.get(group).add(a);
      }

      List<DragonRelationsSpread.Line> out = new ArrayList<>();

      for (int group = 0; group < groups.size(); group++) {
         if (!groups.get(group).isEmpty()) {
            heading(out, group);

            for (DragonPageMessage.Acquaintance a : groups.get(group)) {
               out.add(new DragonRelationsSpread.Line(group, a, null));
            }
         }
      }

      if (out.isEmpty()) {
         out.add(new DragonRelationsSpread.Line(1, null, "book.dominanceambitionbookofdragons.dragon.none_met"));
      }

      return out;
   }

   private static void heading(List<DragonRelationsSpread.Line> out, int group) {
      out.add(new DragonRelationsSpread.Line(group, null, null));
      out.add(new DragonRelationsSpread.Line(group, null, null, true));
   }

   private DragonRelationsSpread.Line pickedOf(List<DragonRelationsSpread.Line> lines) {
      DragonRelationsSpread.Line first = null;

      for (DragonRelationsSpread.Line line : lines) {
         if (line.who() != null) {
            if (first == null) {
               first = line;
            }

            if (line.group() == this.pickedGroup && line.who().id().equals(this.picked)) {
               return line;
            }
         }
      }

      return first;
   }

   private void renderList(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY) {
      int x = this.sx("LP_LIST", leftX);
      int y = this.sy("LP_LIST", topY);
      int w = this.ew("LP_LIST", 154);
      int rows = Math.max(1, this.eh("LP_LIST", 184) / 18);
      this.scroll = Math.max(0, Math.min(this.scroll, this.shown.size() - rows));
      DragonRelationsSpread.Line who = this.pickedOf(this.shown);
      int icon = BookRenderHelper.crisp(16);

      for (int i = 0; i < rows && this.scroll + i < this.shown.size(); i++) {
         DragonRelationsSpread.Line line = this.shown.get(this.scroll + i);
         int ry = y + i * 18;
         int ty = ry + (18 - 9) / 2 + 1;
         if (line.empty() != null) {
            graphics.text(font, BookText.of(Component.translatable(line.empty())), x, ty, 9075298, false);
         } else if (line.rule()) {
            BookRenderHelper.renderNative(graphics, UNDERLINE, x, ry - 4, w, 18);
         } else if (line.who() == null) {
            this.heading(graphics, font, line.group(), x, ty, w);
         } else {
            DragonPageMessage.Acquaintance a = line.who();
            boolean over = !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, x, ry, w, 18);
            if (over) {
               this.hovered = line;
            }

            if (line == who) {
               BookRenderHelper.renderStrip(graphics, x - 3, ry, w + 6, 18, 1);
            } else if (over) {
               graphics.fill(x - 2, ry, x + w + 2, ry + 18, 553648127);
            }

            CreatureIcon.draw(graphics, a.kind(), x, ry + (18 - icon) / 2, icon);
            Component word = BookText.of(standing(a));
            int wordW = font.width(word);
            Component name = fit(font, DragonNames.shown(a.name()).getString(), w - icon - 4 - wordW - 6);
            graphics.text(font, name, x + icon + 4, ty, 4144959, false);
            graphics.text(font, word, x + w - wordW, ty, 4144959, false);
         }
      }

      if (this.shown.size() > rows) {
         BookRenderHelper.renderScrollBar(graphics, x + w + 5, y, rows * 18, (float)this.scroll / (this.shown.size() - rows));
      }
   }

   private void heading(GuiGraphicsExtractor graphics, Font font, int group, int x, int y, int w) {
      Component title = BookText.title(Component.translatable(GROUP_TITLES[group]));
      graphics.text(font, title, x + (w - font.width(title)) / 2, y, 2039583, false);
   }

   private static Component fit(Font font, String text, int width) {
      Component out;
      for (out = BookText.literal(text); font.width(out) > width && text.length() > 1; out = BookText.literal(text + ".")) {
         text = text.substring(0, text.length() - 1);
      }

      return out;
   }

   private void renderDetail(GuiGraphicsExtractor graphics, Font font, DragonRelationsSpread.Line line, int leftX, int topY, int mouseX, int mouseY) {
      DragonPageMessage.Acquaintance a = line.who();
      this.drawTitle(graphics, font, true, DragonNames.shown(a.name()), false, leftX, topY);
      int slotW = this.ew("RP_ICON", 32);
      int slotH = this.eh("RP_ICON", 32);
      int icon = BookRenderHelper.crisp(Math.min(slotW, slotH));
      CreatureIcon.draw(graphics, a.kind(), this.sx("RP_ICON", leftX) + (slotW - icon) / 2, this.sy("RP_ICON", topY) + (slotH - icon) / 2, icon);
      List<Component> kind = new ArrayList<>();
      Component kindName = CreatureIcon.name(a.kind());
      if (kindName != null) {
         kind.add(kindName);
      }

      kind.add(Component.translatable(GROUP_TITLES[line.group()]).withStyle(s -> s.withColor(9075298)));
      this.drawText(graphics, font, "RP_KIND", kind, 4144959, leftX, topY);
      BookRenderHelper.renderNative(graphics, UNDERLINE_2, this.sx("RP_LINE", leftX), this.sy("RP_LINE", topY), this.ew("RP_LINE", 156), this.eh("RP_LINE", 7));
      int x = this.sx("RP_FEELINGS", leftX) + (this.ew("RP_FEELINGS", 152) - 152) / 2;
      int y = this.sy("RP_FEELINGS", topY) + (this.eh("RP_FEELINGS", 150) - 150) / 2;
      float[] held = new float[]{a.like(), a.fear(), a.anger(), a.familiarity()};
      float[] now = new float[]{Float.NaN, a.fearNow(), a.angerNow(), Float.NaN};

      for (int i = 0; i < BARS.length; i++) {
         wash(graphics, i, held[i], x + 36, y + SLOT_Y[i], SLOT_W[i]);
      }

      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SERPENT, x, y, (float) (0.0F), (float) (0.0F), 152, 150, 152, 150);

      for (int i = 0; i < BARS.length; i++) {
         int left = x + 36;
         int top = y + SLOT_Y[i];
         int w = SLOT_W[i];
         if (SIGNED[i]) {
            notch(graphics, NOTCH, 5, at(i, 0.0F, left, w), top);
         }

         if (!Float.isNaN(now[i])) {
            notch(graphics, NOTCH_NOW, 4, at(i, now[i], left, w), top);
         }

         Component word = BookText.of(side(i, WELL_SIDE[i] > 0));
         graphics.text(font, word, left + (w - font.width(word)) / 2, top - 15, 4144959, false);
         if (!BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, left - 3, top - 15 - 2, w + 6, 28)) {
            this.hoveredBar = i;
            this.hoveredReading = reading(i, held[i], now[i], leansHigh(held[i], now[i]));
         }
      }

      RenderSystem.disableBlend();
      if (a.secondsAgo() >= 0) {
         this.drawText(graphics, font, "RP_SEEN", List.of(seen(a.secondsAgo())), 9075298, leftX, topY);
      }
   }

   private static void wash(GuiGraphicsExtractor graphics, int bar, float held, int left, int top, int w) {
      int zero = at(bar, 0.0F, left, w);
      int end = at(bar, held, left, w);
      if (end != zero) {
         int tint = held * WELL_SIDE[bar] >= 0.0F ? 9086577 : 12548451;
         graphics.fill(Math.min(zero, end), top, Math.max(zero, end) + 1, top + 9, 0xFF000000 | tint);
      }
   }

   private static void notch(GuiGraphicsExtractor graphics, Identifier picture, int w, int at, int top) {
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, picture, at - w / 2, top - 2, (float) (0.0F), (float) (0.0F), w, 13, w, 13);
   }

   private static Component side(int bar, boolean high) {
      return Component.translatable("book.dominanceambitionbookofdragons.relations.side." + BARS[bar] + (high ? ".high" : ".low"));
   }

   private static Component reading(int bar, float held, float now, boolean high) {
      Component learned = Component.translatable("book.dominanceambitionbookofdragons.relations.amount", new Object[]{side(bar, high), percent(held)});
      if (Float.isNaN(now)) {
         return learned;
      } else {
         boolean across = percent(now) > 0 && now >= 0.0F != high;
         Object moment = across
            ? Component.translatable("book.dominanceambitionbookofdragons.relations.amount", new Object[]{side(bar, !high), percent(now)})
            : percent(now);
         return Component.translatable("book.dominanceambitionbookofdragons.relations.now", new Object[]{learned, moment});
      }
   }

   private static boolean leansHigh(float held, float now) {
      return percent(held) <= 0 && !Float.isNaN(now) ? now >= 0.0F : held >= 0.0F;
   }

   private static int percent(float value) {
      return Math.round(Math.abs(value) * 100.0F);
   }

   private static int at(int bar, float value, int left, int w) {
      float good = value * WELL_SIDE[bar];
      float share = SIGNED[bar] ? (Math.max(-1.0F, Math.min(1.0F, good)) + 1.0F) / 2.0F : Math.max(0.0F, Math.min(1.0F, good));
      return left + Math.round(share * (w - 1));
   }

   private static Component seen(int seconds) {
      if (seconds < 5) {
         return Component.translatable("book.dominanceambitionbookofdragons.dragon.seen_now");
      } else if (seconds < 120) {
         return Component.translatable("book.dominanceambitionbookofdragons.dragon.seen_seconds", new Object[]{seconds});
      } else if (seconds < 1200) {
         return Component.translatable("book.dominanceambitionbookofdragons.dragon.seen_minutes", new Object[]{seconds / 60});
      } else {
         int days = seconds / 1200;
         return days == 1
            ? Component.translatable("book.dominanceambitionbookofdragons.dragon.seen_day")
            : Component.translatable("book.dominanceambitionbookofdragons.dragon.seen_days", new Object[]{days});
      }
   }

   private static Component standing(DragonPageMessage.Acquaintance a) {
      String type = a.relation();
      if (!type.isEmpty()) {
         int color = switch (type) {
            case "attacks", "rival", "eats" -> 10035230;
            case "afraid", "uncomfortable" -> 10511914;
            case "pack", "plays_with" -> 3045946;
            default -> 9075298;
         };
         return Component.translatable("book.dominanceambitionbookofdragons.relation." + type).withStyle(s -> s.withColor(color));
      } else {
         return opinion(a);
      }
   }

   private static Component opinion(DragonPageMessage.Acquaintance a) {
      boolean known = a.secondsAgo() >= 0 || !a.relation().isEmpty();
      String key;
      int color;
      if (!known && a.familiarity() < 0.05F && Math.abs(a.like()) < 0.05F && a.fear() < 0.05F) {
         key = "unmet";
         color = 9075298;
      } else if (a.like() >= 0.5F) {
         key = "close";
         color = 3045946;
      } else if (a.fear() >= 0.3F) {
         key = "wary";
         color = 10511914;
      } else if (a.like() <= -0.3F) {
         key = "dislikes";
         color = 10035230;
      } else if (a.like() >= 0.15F) {
         key = "friendly";
         color = 3045946;
      } else {
         key = "neutral";
         color = 9075298;
      }

      return Component.translatable("book.dominanceambitionbookofdragons.opinion." + key).withStyle(s -> s.withColor(color));
   }

   @Override
   protected boolean handleMouseClicked(double mouseX, double mouseY, int button, int leftX, int topY) {
      if (button != 0) {
         return false;
      } else if (this.hovered == null) {
         return false;
      } else {
         this.picked = this.hovered.who().id();
         this.pickedGroup = this.hovered.group();
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         return true;
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double amount, int leftX, int topY) {
      if (super.mouseScrolled(mouseX, mouseY, amount, leftX, topY)) {
         return true;
      } else if (!BookRenderHelper.isMouseOver(
         mouseX, mouseY, this.sx("LP_LIST", leftX), this.sy("LP_LIST", topY), this.ew("LP_LIST", 154) + 8, this.eh("LP_LIST", 184)
      )) {
         return false;
      } else {
         this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * 3);
         return true;
      }
   }

   @Override
   public void left() {
      this.hovered = null;
   }

   static {
      EDITOR.addText("LP_LIST", "Who it knows", 8930508, false, 26, 36, 154, 184, 1.0F);
      EDITOR.add("RP_ICON", "Creature icon", 1087154688, true, 4, 30, 32, 32, 1.0F);
      EDITOR.addText("RP_KIND", "Kind and memory", 2263244, true, 40, 34, 118, 22, 1.0F);
      EDITOR.add("RP_LINE", "Detail underline", 16737792, true, 0, 66, 156, 7, 1.0F);
      EDITOR.add("RP_FEELINGS", "Feelings (serpent)", 2271812, true, 4, 70, 152, 150, 1.0F);
      EDITOR.addText("RP_SEEN", "Last seen", 9075298, true, 4, 221, 152, 10, 1.0F);
      stored("relations", EDITOR);
   }

   private record Line(int group, DragonPageMessage.Acquaintance who, String empty, boolean rule) {
      Line(int group, DragonPageMessage.Acquaintance who, String empty) {
         this(group, who, empty, false);
      }
   }
}
