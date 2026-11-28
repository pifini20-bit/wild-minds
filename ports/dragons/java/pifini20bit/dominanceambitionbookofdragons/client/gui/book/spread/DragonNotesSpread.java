package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.NotesPad;

public class DragonNotesSpread extends NotesSpread {
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();

   public DragonNotesSpread(NotesPad pad, int firstNotesPage) {
      super(EDITOR, pad, firstNotesPage);
   }

   @Override
   protected boolean firstSpread() {
      return false;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      this.renderNotes(graphics, font, "LP_NOTES", this.firstNotesPage, leftX, topY);
      this.renderNotes(graphics, font, "RP_NOTES", this.firstNotesPage + 1, leftX, topY);
      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
   }

   static {
      EDITOR.addText("LP_NOTES_TEXT", "Notes (left)", 6710886, false, 24, 30, 156, 170, 1.0F);
      EDITOR.addText("RP_NOTES_TEXT", "Notes (right)", 6710886, true, 2, 30, 156, 170, 1.0F);
      stored("dragon_notes", EDITOR);
   }
}
