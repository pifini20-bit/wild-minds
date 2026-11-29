package pifini20bit.dominanceambitionbookofdragons.client.gui.hud;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import pifini20bit.dominanceambitionbookofdragons.client.gui.qte.BuckingQteSkin;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinnedPlacesMessage;

public class HudPlacesScreen extends Screen {
   private static final int FRAME = -2130706433;
   private static final Component STRIP_SAMPLE = Component.translatable("dominanceambitionbookofdragons.config.hud.strip_sample");
   private final Screen parent;
   private HudPlacesScreen.Element dragged;
   private double grabX;
   private double grabY;
   private int dragX;
   private int dragY;

   public HudPlacesScreen(Screen parent) {
      super(Component.translatable("dominanceambitionbookofdragons.config.hud.move"));
      this.parent = parent;
   }

   private static List<PinnedPlacesMessage.Place> rows() {
      List<PinnedPlacesMessage.Place> pinned = PinnedHud.places();
      return pinned.isEmpty() ? PinnedHud.samples() : pinned;
   }

   protected void init() {
      int y = this.height - 27;
      this.addRenderableWidget(Button.builder(Component.translatable("dominanceambitionbookofdragons.config.defaults"), button -> {
         for (HudPlacesScreen.Element element : HudPlacesScreen.Element.values()) {
            element.place().reset();
         }
      }).bounds(this.width / 2 - 105, y, 100, 20).build());
      this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(this.width / 2 + 5, y, 100, 20).build());
   }

   private int[] box(HudPlacesScreen.Element element) {
      int[] box = switch (element) {
         case PINNED -> PinnedHud.box(this.width, this.height, rows().size());
         case BUCKING -> BuckingQteSkin.frameBox(this.width, this.height);
         case STRIP -> BookStrip.sampleBox(this.font, STRIP_SAMPLE, this.width, this.height);
      };
      if (element == this.dragged) {
         box[0] = Math.max(0, Math.min(this.width - box[2], this.dragX));
         box[1] = Math.max(0, Math.min(this.height - box[3], this.dragY));
      }

      return box;
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(graphics);
      this.drawElements(graphics, partialTick);
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   private void drawElements(GuiGraphicsExtractor graphics, float partialTick) {
      graphics.centeredText(this.font, this.title, this.width / 2, 12, 16777215);
      graphics.centeredText(this.font, Component.translatable("dominanceambitionbookofdragons.config.pinned.drag"), this.width / 2, 26, 10526880);

      for (HudPlacesScreen.Element element : HudPlacesScreen.Element.values()) {
         int[] box = this.box(element);
         graphics.renderOutline(box[0] - 2, box[1] - 2, box[2] + 4, box[3] + 4, -2130706433);
         switch (element) {
            case PINNED:
               PinnedHud.draw(graphics, this.font, box[0], box[1], rows(), partialTick);
               break;
            case BUCKING:
               BuckingQteSkin.drawFrame(graphics, box[0], box[1]);
               break;
            case STRIP:
               BookStrip.drawSample(graphics, this.font, STRIP_SAMPLE, box[0], box[1], this.width, this.height);
         }
      }
   }

   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event$, boolean doubleClick$) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      if (super.mouseClicked(event$, doubleClick$)) {
         return true;
      } else if (button != 0) {
         return false;
      } else {
         HudPlacesScreen.Element[] elements = HudPlacesScreen.Element.values();

         for (int i = elements.length - 1; i >= 0; i--) {
            int[] box = this.box(elements[i]);
            if (!(mouseX < box[0]) && !(mouseX >= box[0] + box[2]) && !(mouseY < box[1]) && !(mouseY >= box[1] + box[3])) {
               this.dragged = elements[i];
               this.grabX = mouseX - box[0];
               this.grabY = mouseY - box[1];
               this.dragX = box[0];
               this.dragY = box[1];
               return true;
            }
         }

         return false;
      }
   }

   public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event$, double dragX, double dragY) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      if (this.dragged == null) {
         return super.mouseDragged(event$, dragX, dragY);
      } else {
         this.dragX = (int)Math.round(mouseX - this.grabX);
         this.dragY = (int)Math.round(mouseY - this.grabY);
         return true;
      }
   }

   public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event$) {
      double mouseX = event$.x();
      double mouseY = event$.y();
      int button = event$.button();
      if (this.dragged == null) {
         return super.mouseReleased(event$);
      } else {
         int[] box = this.box(this.dragged);
         this.dragged.place().drop(this.width, this.height, box[0], box[1], box[2], box[3]);
         this.dragged = null;
         return true;
      }
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.parent);
   }

   private static enum Element {
      PINNED,
      BUCKING,
      STRIP;

      ModClientConfig.HudPlace place() {
         ModClientConfig config = ModClientConfig.INSTANCE;

         return switch (this) {
            case PINNED -> config.pinnedHud;
            case BUCKING -> config.buckingHud;
            case STRIP -> config.stripHud;
         };
      }
   }
}
