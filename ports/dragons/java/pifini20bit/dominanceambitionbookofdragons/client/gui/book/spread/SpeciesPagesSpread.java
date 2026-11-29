package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import java.util.ArrayList;
import java.util.List;
import com.wildminds.liveengine.variant.CreatureVariant;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookNews;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookTips;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.DragonPortrait;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.NotesPad;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.RadarGraph;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.Deviants;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.SpeciesFacts;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class SpeciesPagesSpread extends EditableBookSpread {
   private static final int INK = 4144959;
   private static final int GRAPH_GRID = 1073741824;
   private static final int GRAPH_FILL = -2140452309;
   private static final int GRAPH_LINE = -9745877;
   private static final Identifier TEMPERAMENT_BACKING = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/overlaytemperament.png"
   );
   private static final Identifier TAMING_BACKING = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/overlaytaming.png"
   );
   private static final int BACKING_W = 167;
   private static final int BACKING_H = 96;
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private static final Identifier DEVIANT_BACKDROP = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/iconbacking.png"
   );
   private static final int DEVIANT_BACKDROP_SIZE = 88;
   private final DragonType type;
   private final NotesPad pad;
   private final int firstNotesPage;
   private final boolean nature;
   private final List<CreatureVariant> deviants;
   private int deviant;
   private int hoveredTrait = -1;

   private SpeciesPagesSpread(DragonType type, NotesPad pad, int firstNotesPage, boolean nature, List<CreatureVariant> deviants) {
      super(EDITOR);
      this.type = type;
      this.pad = pad;
      this.firstNotesPage = firstNotesPage;
      this.nature = nature;
      this.deviants = deviants;
   }

   public static SpeciesPagesSpread nature(DragonType type, NotesPad pad, List<CreatureVariant> deviants) {
      return new SpeciesPagesSpread(type, pad, 0, true, deviants);
   }

   public static SpeciesPagesSpread notes(DragonType type, NotesPad pad, int first) {
      return new SpeciesPagesSpread(type, pad, first, false, List.of());
   }

   private boolean natureSpread() {
      return this.nature;
   }

   @Override
   protected boolean usesSlot(String name) {
      if (name.startsWith("RP_NOTES0_")) {
         return this.natureSpread() && this.deviants.isEmpty();
      } else if (name.startsWith("RP_DEV_")) {
         return this.natureSpread() && !this.deviants.isEmpty();
      } else {
         boolean notes = name.startsWith("LP_NOTES_") || name.startsWith("RP_NOTES_");
         return this.natureSpread() != notes;
      }
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      if (this.natureSpread()) {
         BookNews.read(this.type);
         int tier = SpeciesFacts.tier(this.type);
         this.section(
            graphics,
            font,
            "LP_TEMP",
            "temperament",
            TEMPERAMENT_BACKING,
            SpeciesFacts.temperamentJournal(this.type, tier),
            tier,
            leftX,
            topY,
            this.eh("LP_TEMP_TEXT", 80)
         );
         if (tier >= 1) {
            this.renderTraits(graphics, font, leftX, topY);
         }

         this.hoveredTrait = tier >= 1 && !BookLayoutEditor.ENABLED
            ? RadarGraph.labelAt(
               font,
               traitLabels(),
               SpeciesFacts.TRAITS.size(),
               this.sx("LP_TRAITS", leftX),
               this.sy("LP_TRAITS", topY),
               this.ew("LP_TRAITS", 158),
               this.eh("LP_TRAITS", 90),
               this.es("LP_TRAITS"),
               mouseX,
               mouseY
            )
            : -1;
         List<ItemStack> treasures = tier >= 1 ? SpeciesFacts.knownTreasures(this.type) : List.of();
         int tameHeight = treasures.isEmpty()
            ? this.eh("RP_TAME_TEXT", 80)
            : Math.min(this.eh("RP_TAME_TEXT", 80), this.sy("RP_TAME_ITEMS", topY) - this.sy("RP_TAME_TEXT", topY));
         this.section(graphics, font, "RP_TAME", "taming", TAMING_BACKING, SpeciesFacts.tamingJournal(this.type, tier), tier, leftX, topY, tameHeight);
         if (!treasures.isEmpty()) {
            this.drawItems(graphics, "RP_TAME_ITEMS", treasures, leftX, topY);
         }

         if (this.deviants.isEmpty()) {
            this.renderNotes(graphics, font, "RP_NOTES0", 0, leftX, topY);
         } else {
            this.renderDeviant(graphics, font, leftX, topY);
         }
      } else {
         this.renderNotes(graphics, font, "LP_NOTES", this.firstNotesPage, leftX, topY);
         this.renderNotes(graphics, font, "RP_NOTES", this.firstNotesPage + 1, leftX, topY);
         this.hoveredTrait = -1;
      }

      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
      if (this.hoveredTrait >= 0) {
         this.drawPanel(graphics, font, BookTips.trait(SpeciesFacts.TRAITS.get(this.hoveredTrait)), mouseX, mouseY, 170, 4144959);
      }
   }

   private static List<Component> traitLabels() {
      List<Component> labels = new ArrayList<>();

      for (String trait : SpeciesFacts.TRAITS) {
         labels.add(Component.translatable("book.dominanceambitionbookofdragons.trait." + trait));
      }

      return labels;
   }

   private void section(
      GuiGraphicsExtractor graphics,
      Font font,
      String slot,
      String title,
      Identifier backingTexture,
      List<Component> journal,
      int tier,
      int leftX,
      int topY,
      int height
   ) {
      this.drawTitle(graphics, font, slot.startsWith("RP_"), Component.translatable("book.dominanceambitionbookofdragons.field.title." + title), true, leftX, topY);
      if (tier >= 1) {
         String backing = slot + "_OVL";
         BookRenderHelper.renderOverlayTexture(
            graphics, backingTexture, this.sx(backing, leftX), this.sy(backing, topY), this.ew(backing, 167), this.eh(backing, 96)
         );
      }

      this.drawJournal(graphics, font, slot + "_TEXT", journal, 4144959, leftX, topY, height);
   }

   private void renderDeviant(GuiGraphicsExtractor graphics, Font font, int leftX, int topY) {
      int at = Math.floorMod(this.deviant, this.deviants.size());
      CreatureVariant shown = this.deviants.get(at);
      Component title = this.deviants.size() > 1
         ? Component.translatable("book.dominanceambitionbookofdragons.deviant.title.more", new Object[]{Deviants.name(shown), at + 1, this.deviants.size()})
         : Component.translatable("book.dominanceambitionbookofdragons.deviant.title", new Object[]{Deviants.name(shown)});
      this.drawCentered(graphics, font, "RP_DEV_TITLE", title, 2039583, leftX, topY);
      BookRenderHelper.renderScaledTexture(
         graphics,
         DEVIANT_BACKDROP,
         this.sx("RP_DEV_BACKDROP", leftX),
         this.sy("RP_DEV_BACKDROP", topY),
         this.ew("RP_DEV_BACKDROP", 52),
         this.eh("RP_DEV_BACKDROP", 52),
         88,
         88
      );
      DragonPortrait.draw(
         graphics,
         Deviants.portraitId(shown),
         this.type,
         Deviants.look(shown, this.type),
         this.sx("RP_DEV_FIGURE", leftX),
         this.sy("RP_DEV_FIGURE", topY),
         this.ew("RP_DEV_FIGURE", 56),
         this.eh("RP_DEV_FIGURE", 56)
      );
      this.drawJournal(graphics, font, "RP_DEV_TEXT", Deviants.differences(shown, this.type), 4144959, leftX, topY);
   }

   private void renderNotes(GuiGraphicsExtractor graphics, Font font, String slot, int page, int leftX, int topY) {
      if (page < this.pad.pageCount()) {
         Component title = Component.translatable("book.dominanceambitionbookofdragons.notes.title", new Object[]{page + 1});
         if (slot.equals("RP_NOTES0")) {
            this.drawCentered(graphics, font, slot + "_TITLE", title, 2039583, leftX, topY);
         } else {
            this.drawTitle(graphics, font, slot.startsWith("RP_"), title, false, leftX, topY);
         }

         String text = slot + "_TEXT";
         this.pad.render(graphics, font, page, this.sx(text, leftX), this.sy(text, topY), this.ew(text, 156), this.eh(text, 170), this.ts(text), 4144959);
      }
   }

   private void renderTraits(GuiGraphicsExtractor graphics, Font font, int leftX, int topY) {
      RadarGraph.draw(
         graphics,
         font,
         traitLabels(),
         SpeciesFacts.traits(this.type),
         this.sx("LP_TRAITS", leftX),
         this.sy("LP_TRAITS", topY),
         this.ew("LP_TRAITS", 158),
         this.eh("LP_TRAITS", 90),
         this.es("LP_TRAITS"),
         4144959,
         1073741824,
         -2140452309,
         -9745877
      );
   }

   @Override
   protected boolean handleMouseClicked(double mouseX, double mouseY, int button, int leftX, int topY) {
      if (button != 0) {
         return false;
      } else if (!this.natureSpread()
         || this.deviants.size() <= 1
         || !this.over("RP_DEV_TITLE", mouseX, mouseY, leftX, topY) && !this.over("RP_DEV_FIGURE", mouseX, mouseY, leftX, topY)) {
         if (this.natureSpread() && !this.deviants.isEmpty()) {
            return false;
         } else {
            String[] slots = this.natureSpread() ? new String[]{"RP_NOTES0_TEXT"} : new String[]{"LP_NOTES_TEXT", "RP_NOTES_TEXT"};
            int[] pages = this.natureSpread() ? new int[]{0} : new int[]{this.firstNotesPage, this.firstNotesPage + 1};

            for (int i = 0; i < slots.length; i++) {
               if (this.over(slots[i], mouseX, mouseY, leftX, topY) && pages[i] < this.pad.pageCount()) {
                  this.pad.focus(pages[i]);
                  return true;
               }
            }

            this.pad.unfocus();
            return false;
         }
      } else {
         this.deviant++;
         return true;
      }
   }

   private boolean over(String slot, double mouseX, double mouseY, int leftX, int topY) {
      return BookRenderHelper.isMouseOver(mouseX, mouseY, this.sx(slot, leftX), this.sy(slot, topY), this.ew(slot, 0), this.eh(slot, 0));
   }

   @Override
   public boolean charTyped(net.minecraft.client.input.CharacterEvent event$) {
      char character = (char) event$.codepoint();
      int modifiers = 0;
      return this.pad.charTyped(character);
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers, int leftX, int topY) {
      return this.pad.keyPressed(keyCode) ? true : super.keyPressed(keyCode, scanCode, modifiers, leftX, topY);
   }

   @Override
   public void left() {
      this.pad.unfocus();
      this.pad.save();
   }

   static {
      EDITOR.add("LP_TEMP_OVL", "Temperament backing", 16737792, false, 20, 32, 167, 96, 1.0F);
      EDITOR.addText("LP_TEMP_TEXT", "Temperament", 8930508, false, 28, 40, 151, 80, 1.0F);
      EDITOR.add("LP_TRAITS", "Traits", 2263244, false, 24, 132, 158, 90, 0.5F);
      EDITOR.add("RP_TAME_OVL", "Taming backing", 16737792, true, -4, 32, 167, 96, 1.0F);
      EDITOR.addText("RP_TAME_TEXT", "Taming", 2271812, true, 4, 40, 151, 80, 1.0F);
      EDITOR.add("RP_TAME_ITEMS", "Treasures", 13378116, true, 86, 110, 68, 16, 1.0F);
      EDITOR.addText("RP_NOTES0_TITLE", "Notes title (first)", 11162880, true, 0, 134, 160, 10, 1.0F);
      EDITOR.addText("RP_NOTES0_TEXT", "Notes (first)", 6710886, true, 2, 148, 156, 78, 1.0F);
      EDITOR.addText("RP_DEV_TITLE", "Deviant title", 11162880, true, 0, 134, 160, 10, 1.0F);
      EDITOR.add("RP_DEV_BACKDROP", "Deviant backdrop", 1087154688, true, 2, 148, 52, 52, 1.0F);
      EDITOR.add("RP_DEV_FIGURE", "Deviant portrait", 1073794048, true, 0, 146, 56, 56, 1.0F);
      EDITOR.addText("RP_DEV_TEXT", "Deviant", 8930508, true, 60, 148, 98, 78, 0.9F);
      EDITOR.addText("LP_NOTES_TEXT", "Notes (left)", 6710886, false, 24, 30, 156, 170, 1.0F);
      EDITOR.addText("RP_NOTES_TEXT", "Notes (right)", 6710886, true, 2, 30, 156, 170, 1.0F);
      stored("species_pages", EDITOR);
   }
}
