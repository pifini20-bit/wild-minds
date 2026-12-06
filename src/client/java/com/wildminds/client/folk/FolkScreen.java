package com.wildminds.client.folk;

import com.wildminds.folk.FolkMenu;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/**
 * One of the Wild Folk's menu (FolkMenu): a slim dark panel beside it (the world goes on, and it stays in view): its name
 * on a dark header bar; on the left its personality and its trade as square badges, and how good friends you are, ten
 * hearts stacked up; on the right what you can do, a column of buttons: Talk, Notes, Gift, Follow or Stay, its Workshop,
 * Trade. Notes opens beside it what you know of it.
 */
public final class FolkScreen extends Screen {
   static final int W = 144;
   static final int H = 172;
   static final int PANEL = 0xF035343B;
   static final int BEVEL = 0xFF585563;
   static final int HEADER = 0xFF24232A;
   static final int BADGE = 0xFF45434D;
   static final int BUTTON = 0xFF2A2930;
   static final int BUTTON_HOVER = 0xFF4A4856;
   static final int BUTTON_TOP = 0xFF55535F;
   static final int TEXT = 0xFFFFFFFF;
   static final int SOFT = 0xFFB9B6C6;
   static final int ACCENT = 0xFFF0A0A8;
   private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HALF = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier EMPTY = Identifier.withDefaultNamespace("hud/heart/container");
   private final FolkMenu.Open open;
   private boolean notes;
   private int left;
   private int top;

   FolkScreen(FolkMenu.Open open) {
      super(Component.literal(open.name()));
      this.open = open;
   }

   public static void opened(FolkMenu.Open open) {
      Minecraft.getInstance().gui.setScreen(new FolkScreen(open));
      Dialogue.talkingWith(open.entity(), open.name());
   }

   @Override
   protected void init() {
      // beside it: right of the middle of the screen, where it stands
      this.left = Math.min(this.width - W - 4, this.width / 2 + 28);
      this.top = (this.height - H) / 2;
      List<Flat> column = new ArrayList<>();
      column.add(new Flat("Talk", () -> {
         this.act("talk");
         this.minecraft.gui.setScreen(new ChatScreen("", false));
      }));
      column.add(new Flat("Notes", () -> this.notes = !this.notes));
      column.add(new Flat("Gift", () -> {
         this.act("gift");
         this.onClose();
      }));
      column.add(new Flat(this.open.following() ? "Stay" : "Follow", () -> {
         this.act(this.open.following() ? "stay" : "follow");
         this.onClose();
      }));
      if (this.open.mask() >= 0) {
         // a champion has no counter either: it takes its mask on and off
         column.add(new Flat("Mask: " + new String[] {"Auto", "On", "Off"}[this.open.mask() % 3], () -> this.act("mask")));
      } else if (this.open.musician()) {
         // a musician has no counter; it sets the music of the place it is by
         column.add(new Flat("Music", () -> this.act("music")));
      } else {
         Flat workshop = new Flat("Workshop", () -> this.act("workshop"));
         workshop.active = this.open.workshop();
         column.add(workshop);
      }
      Flat trade = new Flat("Trade", () -> this.act("trade"));
      trade.active = this.open.trades();
      column.add(trade);
      for (int i = 0; i < column.size(); i++) {
         Flat b = column.get(i);
         b.setX(this.left + 42);
         b.setY(this.top + 22 + i * 24);
         this.addRenderableWidget(b);
      }
   }

   private void act(String action) {
      ClientPlayNetworking.send(new FolkMenu.Act(this.open.entity(), action));
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   static void panel(GuiGraphicsExtractor g, int l, int t, int w, int h) {
      g.fill(l - 1, t - 1, l + w + 1, t + h + 1, 0xFF18171C);
      g.fill(l, t, l + w, t + h, PANEL);
      g.fill(l, t, l + w, t + 1, BEVEL);
      g.fill(l, t, l + 1, t + h, BEVEL);
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      // (no darkening of the world: it stays in view)
      int l = this.left;
      int t = this.top;
      panel(g, l, t, W, H);
      g.fill(l + 1, t + 1, l + W, t + 16, HEADER);
      if (this.notes) {
         panel(g, this.notesLeft(), t, this.notesWidth(), H);
      }
   }

   private int notesLeft() {
      int right = this.left + W + 6;
      return right + 120 <= this.width ? right : this.left - 6 - this.notesWidth();
   }

   private int notesWidth() {
      return Math.max(120, Math.min(170, this.width - (this.left + W + 6) - 4));
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(g, mouseX, mouseY, partialTick);
      int l = this.left;
      int t = this.top;
      g.text(this.font, Component.literal(this.open.name()).withStyle(s -> s.withBold(true)), l + 6, t + 4, TEXT, false);
      String state = this.open.traveller() ? "Visiting" : this.open.following() ? "Following" : "";
      g.text(this.font, state, l + W - 5 - this.font.width(state), t + 4, this.open.following() ? ACCENT : SOFT, false);
      // the badges: its personality, its trade
      this.badge(g, l + 8, t + 22, this.open.personalityIcon());
      this.badge(g, l + 8, t + 46, this.open.jobIcon());
      // friendship: ten hearts, filling from the bottom
      int half = this.open.halfHearts();
      for (int i = 0; i < 10; i++) {
         int hy = t + H - 16 - i * 10;
         g.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, l + 13, hy, 9, 9);
         if (half >= i * 2 + 2) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, HEART, l + 13, hy, 9, 9);
         } else if (half == i * 2 + 1) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, HALF, l + 13, hy, 9, 9);
         }
      }

      if (inside(mouseX, mouseY, l + 8, t + 22, 20, 20)) {
         g.setTooltipForNextFrame(this.font, Component.literal(this.open.personalityLabel()), mouseX, mouseY);
      } else if (inside(mouseX, mouseY, l + 8, t + 46, 20, 20)) {
         g.setTooltipForNextFrame(this.font, Component.literal(this.open.job()), mouseX, mouseY);
      } else if (inside(mouseX, mouseY, l + 12, t + H - 106, 11, 100)) {
         g.setTooltipForNextFrame(this.font, Component.literal("Friendship: " + half / 2 + (half % 2 == 1 ? "½" : "") + " / 10"), mouseX, mouseY);
      }

      if (this.notes) {
         int x = this.notesLeft() + 6;
         int y = t + 6;
         g.text(this.font, Component.literal("Notes").withStyle(s -> s.withBold(true)), x, y, TEXT, false);
         y += 14;
         for (String n : this.open.notes()) {
            for (FormattedCharSequence line : this.font.split(Component.literal(n), this.notesWidth() - 12)) {
               if (y > t + H - 10) {
                  break;
               }

               g.text(this.font, line, x, y, SOFT, false);
               y += 10;
            }

            y += 3;
         }
      }
   }

   private void badge(GuiGraphicsExtractor g, int x, int y, net.minecraft.world.item.ItemStack icon) {
      g.fill(x, y, x + 20, y + 20, BADGE);
      g.fill(x, y, x + 20, y + 1, BEVEL);
      g.item(icon, x + 2, y + 2);
   }

   private static boolean inside(int mx, int my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   /** A flat, dark button with a light top edge, lighter under the mouse. */
   static final class Flat extends AbstractButton {
      private final Runnable press;
      /** drawn as the one picked of a set */
      boolean chosen;

      Flat(String label, Runnable press) {
         this(label, 96, 20, press);
      }

      Flat(String label, int w, int h, Runnable press) {
         super(0, 0, w, h, Component.literal(label));
         this.press = press;
      }

      @Override
      public void onPress(InputWithModifiers input) {
         this.press.run();
      }

      @Override
      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
         int x = this.getX();
         int y = this.getY();
         boolean lit = this.active && this.isHoveredOrFocused();
         g.fill(x, y, x + this.width, y + this.height, this.chosen ? 0xFF5B5872 : lit ? BUTTON_HOVER : BUTTON);
         g.fill(x + 1, y, x + this.width - 1, y + 1, this.chosen ? ACCENT : lit ? 0xFF7A778A : BUTTON_TOP);
         var font = Minecraft.getInstance().font;
         String label = this.getMessage().getString();
         g.text(font, label, x + (this.width - font.width(label)) / 2, y + (this.height - 8) / 2, this.active ? TEXT : 0xFF6E6B7A, false);
      }

      @Override
      protected void updateWidgetNarration(NarrationElementOutput output) {
         this.defaultButtonNarrationText(output);
      }
   }
}
