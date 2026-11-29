package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.IBookSpread;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.RequestTamedDragonsMessage;

public class BookOfDragonsScreen extends Screen {
   public static final int BOOK_WIDTH = 384;
   public static final int BOOK_HEIGHT = 256;
   private static final int ARROW_LEFT_X_OFFSET = 19;
   private static final int ARROW_LEFT_Y_OFFSET = 205;
   private static final int ARROW_RIGHT_X_OFFSET = 335;
   private static final int ARROW_RIGHT_Y_OFFSET = 203;
   private static final BookLayoutEditor ARROW_EDITOR = new BookLayoutEditor();
   private long handShownAt;
   private final BookManager bookManager = new BookManager();
   private final BookTabs tabs = new BookTabs();
   @Nullable
   private final UUID target;
   private static final long SLIDE_MS = 320L;
   private static final int BACKDROP_TOP = -1072689136;
   private static final int BACKDROP_BOTTOM = -804253680;
   private static final int OFF_PAGE = -10000;
   private static final float OVER_PAGES = 600.0F;
   private long openedAt = Long.MIN_VALUE;
   private long closingAt = Long.MIN_VALUE;
   private final PageTurn pageTurn = new PageTurn();
   private final PageTurnGlow pageTurnGlow = new PageTurnGlow();

   public BookOfDragonsScreen() {
      this(null);
   }

   public BookOfDragonsScreen(@Nullable UUID targetDragonUUID) {
      super(Component.translatable("book.dominanceambitionbookofdragons.title"));
      this.target = targetDragonUUID;
   }

   protected void init() {
      super.init();
      boolean first = this.openedAt == Long.MIN_VALUE;
      if (first) {
         this.openedAt = Util.getMillis();
      }

      this.bookManager.init();
      if (first && this.target != null) {
         this.bookManager.openOn(this.target);
      }

      BookDepth.reset();
      BookRenderHelper.forgetSizes();
      PageTurnGlow.forget();
      ControlNetwork.sendToServer(new RequestTamedDragonsMessage());
      ClientPaintedDragons.ask();
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      this.drawBook(graphics, mouseX, mouseY, partialTick);
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   private void drawBook(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      float up = this.raised();
      graphics.fillGradient(0, 0, this.width, this.height, faded(-1072689136, up), faded(-804253680, up));
      int leftX = this.bookX();
      int topY = this.bookY();
      boolean still = up >= 1.0F && this.closingAt == Long.MIN_VALUE;
      int mx = still ? mouseX : -10000;
      int my = still ? mouseY : -10000;
      this.bookManager.refresh();
      BookRenderHelper.renderBookBackground(graphics, leftX, topY);
      this.tabs.render(graphics, this.bookManager.tabs(), this.bookManager.shownIndex(), leftX, topY, mx, my);
      IBookSpread from = this.bookManager.turningFrom();
      if (from == null) {
         this.bookManager.getCurrent().render(graphics, this.font, leftX, topY, mx, my, partialTick);
      } else {
         this.pageTurn
            .render(
               graphics,
               this.font,
               this.bookManager::spreadAt,
               this.bookManager.turnsForward(),
               this.bookManager.turnFromIndex(),
               this.bookManager.getCurrentIndex(),
               this.bookManager.turnStarts(),
               this.bookManager.turnFronts(),
               this.bookManager.turnBacks(),
               this.bookManager.turnClock(),
               leftX,
               topY,
               partialTick
            );
      }

      this.renderPageTurnArrows(graphics, leftX, topY, mx, my);
      graphics.pose().pushMatrix();
      graphics.pose().translate((float) (0.0F), (float) (0.0F));
      this.renderIndexButton(graphics, leftX, topY, mx, my);
      graphics.pose().popMatrix();
      this.renderHandName(graphics, leftX, topY);
      this.tabs.setTooltipForNextFrame(graphics, this.font, mx, my);
      if (BookLayoutEditor.ENABLED) {
         ARROW_EDITOR.renderOverlay(graphics, this.font, leftX, topY, 0, mx, my);
         BookTabs.EDITOR.renderOverlay(graphics, this.font, leftX, topY, 0, mx, my, BookTabs::shows);
      }
   }

   private float raised() {
      long now = Util.getMillis();
      float t = this.closingAt != Long.MIN_VALUE
         ? 1.0F - Math.min(1.0F, (float)(now - this.closingAt) / 320.0F)
         : (this.openedAt == Long.MIN_VALUE ? 1.0F : Math.min(1.0F, (float)(now - this.openedAt) / 320.0F));
      float rest = 1.0F - t;
      return 1.0F - rest * rest * rest;
   }

   private static int faded(int argb, float share) {
      int alpha = Math.round((argb >>> 24) * share);
      return alpha << 24 | argb & 16777215;
   }

   private int bookX() {
      return (this.width - 384) / 2;
   }

   private int bookY() {
      int rest = (this.height - 256) / 2;
      return rest + Math.round((1.0F - this.raised()) * (this.height - rest));
   }

   private boolean closing() {
      return this.closingAt != Long.MIN_VALUE;
   }

   public void onClose() {
      if (this.closing()) {
         super.onClose();
      } else {
         long now = Util.getMillis();
         float t = this.openedAt == Long.MIN_VALUE ? 1.0F : Math.min(1.0F, (float)(now - this.openedAt) / 320.0F);
         this.closingAt = now - Math.round((1.0F - t) * 320.0F);
         this.bookManager.endTurn();
      }
   }

   public void tick() {
      super.tick();
      if (this.closing() && Util.getMillis() - this.closingAt >= 320L) {
         super.onClose();
      }
   }

   private void renderHandName(GuiGraphicsExtractor graphics, int leftX, int topY) {
      if (Util.getMillis() - this.handShownAt <= 2000L) {
         graphics.centeredText(this.font, BookText.name(), leftX + 192, topY + 256 + 4, 16777215);
      }
   }

   private void renderIndexButton(GuiGraphicsExtractor graphics, int leftX, int topY, int mouseX, int mouseY) {
      if (this.bookManager.getCurrentIndex() != 0) {
         int x = leftX + ARROW_EDITOR.getX("INDEX");
         int y = topY + ARROW_EDITOR.getY("INDEX");
         BookRenderHelper.renderIndexArrow(graphics, x, y);
         if (!BookLayoutEditor.ENABLED && this.overIndexButton(leftX, topY, mouseX, mouseY)) {
            graphics.fill(x, y, x + ARROW_EDITOR.getW("INDEX"), y + ARROW_EDITOR.getH("INDEX"), 822083583);
            BookRenderHelper.drawPanel(
               graphics, this.font, List.of(Component.translatable("book.dominanceambitionbookofdragons.index.toc")), mouseX, mouseY, 160, 4144959
            );
         }
      }
   }

   private boolean overIndexButton(int leftX, int topY, double mouseX, double mouseY) {
      return this.bookManager.getCurrentIndex() != 0
         && BookRenderHelper.isMouseOver(
            mouseX, mouseY, leftX + ARROW_EDITOR.getX("INDEX"), topY + ARROW_EDITOR.getY("INDEX"), ARROW_EDITOR.getW("INDEX"), ARROW_EDITOR.getH("INDEX")
         );
   }

   private void renderPageTurnArrows(GuiGraphicsExtractor graphics, int leftX, int topY, int mouseX, int mouseY) {
      int lax = leftX + arrowX("ARROW_LEFT", 19);
      int rax = leftX + arrowX("ARROW_RIGHT", 335);
      int lay = topY + arrowY("ARROW_LEFT", 205);
      int ray = topY + arrowY("ARROW_RIGHT", 203);
      boolean teach = !PageTurnLesson.learned();
      if (this.bookManager.canGoPrev()) {
         boolean hovered = BookRenderHelper.isMouseOver(mouseX, mouseY, lax, lay, 29, 28);
         BookRenderHelper.renderPageTurnLarge(graphics, lax, lay, true, hovered);
         if (teach) {
            this.pageTurnGlow.render(graphics, lax, lay, true, hovered);
         }
      }

      if (this.bookManager.canGoNext()) {
         boolean hovered = BookRenderHelper.isMouseOver(mouseX, mouseY, rax, ray, 29, 28);
         BookRenderHelper.renderPageTurnLarge(graphics, rax, ray, false, hovered);
         if (teach) {
            this.pageTurnGlow.render(graphics, rax, ray, false, hovered);
         }
      }
   }

   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event$, boolean doubleClick$) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      if (this.closing()) {
         return true;
      } else {
         int leftX = this.bookX();
         int topY = this.bookY();
         if (!BookLayoutEditor.ENABLED
            || !ARROW_EDITOR.mouseClicked(mouseX, mouseY, button, leftX, topY, 0)
               && !BookTabs.EDITOR.mouseClicked(mouseX, mouseY, button, leftX, topY, 0, BookTabs::shows)) {
            if (button == 0 && !BookLayoutEditor.ENABLED) {
               int start = this.tabs.clicked(this.bookManager.tabs(), this.bookManager.getCurrentIndex(), leftX, topY, mouseX, mouseY);
               if (start >= 0) {
                  this.bookManager.navigateTo(start);
                  return true;
               }

               if (this.overIndexButton(leftX, topY, mouseX, mouseY)) {
                  this.bookManager.navigateTo(0);
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                  return true;
               }
            }

            if (button == 0) {
               int lax = leftX + arrowX("ARROW_LEFT", 19);
               int rax = leftX + arrowX("ARROW_RIGHT", 335);
               int lay = topY + arrowY("ARROW_LEFT", 205);
               int ray = topY + arrowY("ARROW_RIGHT", 203);
               if (this.bookManager.canGoPrev() && BookRenderHelper.isMouseOver(mouseX, mouseY, lax, lay, 29, 28)) {
                  this.bookManager.prev();
                  PageTurnLesson.learn();
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                  return true;
               }

               if (this.bookManager.canGoNext() && BookRenderHelper.isMouseOver(mouseX, mouseY, rax, ray, 29, 28)) {
                  this.bookManager.next();
                  PageTurnLesson.learn();
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                  return true;
               }
            }

            return this.bookManager.getCurrent().mouseClicked(mouseX, mouseY, button, leftX, topY) ? true : super.mouseClicked(event$, doubleClick$);
         } else {
            return true;
         }
      }
   }

   public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event$, double dragX, double dragY) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      int leftX = this.bookX();
      int topY = this.bookY();
      if (!BookLayoutEditor.ENABLED
         || !ARROW_EDITOR.mouseDragged(mouseX, mouseY, leftX, topY, 0) && !BookTabs.EDITOR.mouseDragged(mouseX, mouseY, leftX, topY, 0)) {
         return this.bookManager.getCurrent().mouseDragged(mouseX, mouseY, button, dragX, dragY, leftX, topY)
            ? true
            : super.mouseDragged(event$, dragX, dragY);
      } else {
         return true;
      }
   }

   public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event$) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      if (BookLayoutEditor.ENABLED) {
         ARROW_EDITOR.mouseReleased();
         BookTabs.EDITOR.mouseReleased();
      }

      int leftX = this.bookX();
      int topY = this.bookY();
      this.bookManager.getCurrent().mouseReleased(mouseX, mouseY, button, leftX, topY);
      return super.mouseReleased(event$);
   }

   public boolean keyPressed(net.minecraft.client.input.KeyEvent event$) {
      int keyCode = event$.key();
      int scanCode = event$.scancode();
      int modifiers = event$.modifiers();
      if (keyCode == 76 && (modifiers & 2) != 0 && BookLayoutStore.editable()) {
         BookLayoutEditor.ENABLED = !BookLayoutEditor.ENABLED;
         return true;
      } else if (keyCode == 70 && (modifiers & 2) != 0 && BookLayoutStore.editable()) {
         BookText.cycle();
         this.handShownAt = Util.getMillis();
         return true;
      } else {
         int leftX = this.bookX();
         int topY = this.bookY();
         if (this.bookManager.getCurrent().keyPressed(keyCode, scanCode, modifiers, leftX, topY)) {
            return true;
         } else if (BookLayoutEditor.ENABLED && keyCode == 80) {
            ARROW_EDITOR.dump();
            BookTabs.EDITOR.dump();
            this.bookManager.dumpAllEditors();
            return true;
         } else {
            return super.keyPressed(event$);
         }
      }
   }

   public boolean charTyped(net.minecraft.client.input.CharacterEvent event$) {
      char character = (char) event$.codepoint();
      int modifiers = 0;
      return this.bookManager.getCurrent().charTyped(character, modifiers) ? true : super.charTyped(event$);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX$, double delta) {
      return this.scrolled(mouseX, mouseY, delta) ? true : super.mouseScrolled(mouseX, mouseY, 0.0, delta);
   }

   private boolean scrolled(double mouseX, double mouseY, double amount) {
      int leftX = this.bookX();
      int topY = this.bookY();
      return !BookLayoutEditor.ENABLED
            || !ARROW_EDITOR.mouseScrolled(mouseX, mouseY, amount, leftX, topY, 0, s -> true)
               && !BookTabs.EDITOR.mouseScrolled(mouseX, mouseY, amount, leftX, topY, 0, BookTabs::shows)
         ? this.bookManager.getCurrent().mouseScrolled(mouseX, mouseY, amount, leftX, topY)
         : true;
   }

   public void removed() {
      this.bookManager.getCurrent().left();
      this.bookManager.saveAll();
      this.pageTurn.close();
      super.removed();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static int arrowX(String slot, int def) {
      return ARROW_EDITOR.get(slot) != null ? ARROW_EDITOR.getX(slot) : def;
   }

   private static int arrowY(String slot, int def) {
      return ARROW_EDITOR.get(slot) != null ? ARROW_EDITOR.getY(slot) : def;
   }

   static {
      ARROW_EDITOR.add("ARROW_LEFT", "Left arrow", 1073807359, 65535, false, false, 19, 205, 29, 28);
      ARROW_EDITOR.add("ARROW_RIGHT", "Right arrow", 1090518784, 16776960, false, false, 335, 203, 29, 28);
      ARROW_EDITOR.add("INDEX", "Back to contents", 1090453759, 16711935, false, false, 182, 2, 20, 20);
      BookLayoutStore.attach("arrows", ARROW_EDITOR);
   }
}
