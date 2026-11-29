package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookManager;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClassProgress;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonRegistry;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientPins;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class DragonListSpread extends EditableBookSpread {
   public static final int PER_PAGE = 5;
   public static final int PER_SPREAD = 10;
   private static final int HEAD = 32;
   private static final int CLASS_ICON = 16;
   private static final int[] BOND_COLORS = new int[]{6050634, 8019002, 3104650, 3045946, 12600858};
   private static final int DEVOTED = 11565584;
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private final BookManager book;
   private final int spreadIndex;
   private SyncTamedDragonsMessage.TamedDragonRecord hovered;
   private UUID hoveredPin;
   private static final int STRIP_PAD = 3;
   private static final int STRIP_MARGIN = 5;
   private static final int[] BOND_LINES = new int[]{0, 200, 400, 600, 900};
   private static final String[] BOND_NAMES = new String[]{"wild", "tolerant", "curious", "friendly", "bonded"};

   public DragonListSpread(BookManager book, int spreadIndex) {
      super(EDITOR);
      this.book = book;
      this.spreadIndex = spreadIndex;
   }

   private static List<SyncTamedDragonsMessage.TamedDragonRecord> dragons() {
      List<SyncTamedDragonsMessage.TamedDragonRecord> out = new ArrayList<>(ClientDragonRegistry.getDragons());
      out.sort(
         Comparator.comparingInt(DragonListSpread::bookOrder)
            .thenComparing(Comparator.comparingLong(SyncTamedDragonsMessage.TamedDragonRecord::tamedAt).reversed())
            .thenComparing(SyncTamedDragonsMessage.TamedDragonRecord::displayName)
      );
      return out;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      if (this.spreadIndex == 0) {
         this.drawTitle(graphics, font, false, Component.translatable("book.dominanceambitionbookofdragons.chapter.album"), true, leftX, topY);
      }

      List<SyncTamedDragonsMessage.TamedDragonRecord> dragons = dragons();
      this.hovered = null;
      this.hoveredPin = null;
      int first = this.spreadIndex * 10;
      this.page(graphics, font, "LP_LIST", dragons, first, leftX, topY, mouseX, mouseY);
      this.page(graphics, font, "RP_LIST", dragons, first + 5, leftX, topY, mouseX, mouseY);
      if (this.spreadIndex == 0 && dragons.isEmpty()) {
         this.drawText(graphics, font, "LP_LIST", List.of(Component.translatable("book.dominanceambitionbookofdragons.dragons.empty")), 4144959, leftX, topY);
      }

      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
      if (this.hoveredPin != null) {
         BookRenderHelper.drawHint(
            graphics,
            font,
            List.of(
               Component.translatable(ClientPins.pinned(this.hoveredPin) ? "book.dominanceambitionbookofdragons.unpin" : "book.dominanceambitionbookofdragons.pin")
            ),
            mouseX,
            mouseY,
            160,
            4144959
         );
      } else if (this.hovered != null) {
         this.drawPanel(graphics, font, card(this.hovered), mouseX, mouseY, 160, 4144959);
      }
   }

   private void page(
      GuiGraphicsExtractor graphics,
      Font font,
      String list,
      List<SyncTamedDragonsMessage.TamedDragonRecord> dragons,
      int first,
      int leftX,
      int topY,
      int mouseX,
      int mouseY
   ) {
      for (int i = 0; i < 5 && first + i < dragons.size(); i++) {
         SyncTamedDragonsMessage.TamedDragonRecord record = dragons.get(first + i);
         int[] row = this.row(list, i, leftX, topY);
         boolean over = !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, row[0], row[1], row[2], row[3]);
         if (over) {
            this.hovered = record;
         }

         int lift = over ? 1 : 0;
         drawRowStrip(graphics, row, 32, lift);
         DragonType type = typeOf(record);
         int y = row[1] + (row[3] - 32) / 2 - lift;
         if (type != null) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, head(type), row[0] - lift, y, (float) (0.0F), (float) (0.0F), 32, 32, 64, 64, 64, 64);
            ClassProgress.drawIcon(graphics, ClassProgress.classOf(type), row[0] + row[2] - 16 - 3 - lift, row[1] + (row[3] - 16) / 2 - lift, 16);
         }

         int pinX = row[0] + row[2] - 16 - 3 - 8 - 3 - lift;
         int pinY = row[1] + (row[3] - 8) / 2 - lift;
         boolean overPin = over && BookRenderHelper.isMouseOver(mouseX, mouseY, pinX - 1, pinY - 1, 10, 10);
         if (overPin) {
            this.hoveredPin = record.uuid();
         }

         ClientPins.draw(graphics, pinX, pinY, ClientPins.pinned(record.uuid()), overPin);
         int nameX = row[0] + 32 + 4 - lift;
         int nameW = row[2] - 32 - 4 - 16 - 4 - 3 - 8 - 3;
         String text = DragonNames.shown(record.displayName()).getString();

         Component name;
         for (name = BookText.literal(text); font.width(name) > nameW && text.length() > 1; name = BookText.literal(text)) {
            text = text.substring(0, text.length() - 1);
         }

         graphics.text(font, name, nameX, row[1] + (row[3] - 7) / 2 - lift, bondColor(record), false);
      }
   }

   public static void drawRowStrip(GuiGraphicsExtractor graphics, int[] row, int icon, int lift) {
      drawRowStrip(graphics, row, icon, lift, 0);
   }

   public static void drawRowStrip(GuiGraphicsExtractor graphics, int[] row, int icon, int lift, int grow) {
      int x = row[0] + icon / 2;
      int y = row[1] + 5 - grow - lift;
      BookRenderHelper.renderStrip(graphics, x - lift, y, row[2] - icon / 2, row[3] - 2 * (5 - grow), 1 + 2 * lift);
   }

   private int[] row(String list, int index, int leftX, int topY) {
      int h = this.eh(list, 185) / 5;
      return new int[]{this.sx(list, leftX), this.sy(list, topY) + index * h, this.ew(list, 156), h};
   }

   private static int bookOrder(SyncTamedDragonsMessage.TamedDragonRecord record) {
      DragonType type = typeOf(record);
      return type == null ? Integer.MAX_VALUE : ClassProgress.bookOrder(type);
   }

   static DragonType typeOf(SyncTamedDragonsMessage.TamedDragonRecord record) {
      try {
         return DragonType.valueOf(record.type());
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public static Identifier head(DragonType type) {
      String id = BuiltInRegistries.ENTITY_TYPE.getKey(type.getEntityType()).getPath();
      return Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/item/" + id + "_spawn_egg.png");
   }

   private static int bond(int affection) {
      int out = 0;

      for (int i = 0; i < BOND_LINES.length; i++) {
         if (affection >= BOND_LINES[i]) {
            out = i;
         }
      }

      return out;
   }

   public static int bondColor(int affection) {
      return affection >= 1000 ? 11565584 : BOND_COLORS[Math.min(BOND_COLORS.length - 1, bond(affection))];
   }

   public static Component bondName(int affection) {
      String key = affection >= 1000 ? "devoted" : BOND_NAMES[bond(affection)].toLowerCase(Locale.ROOT);
      return Component.translatable("book.dominanceambitionbookofdragons.bond." + key).withStyle(s -> s.withColor(bondColor(affection)));
   }

   private static int bondColor(SyncTamedDragonsMessage.TamedDragonRecord record) {
      return bondColor(record.affection());
   }

   private static List<Component> card(SyncTamedDragonsMessage.TamedDragonRecord record) {
      List<Component> out = new ArrayList<>();
      out.add(DragonNames.shown(record.displayName()));
      DragonType type = typeOf(record);
      if (type != null) {
         out.add(Component.translatable(type.getEntityType().getDescriptionId()));
      }

      out.add(bondName(record.affection()));
      return out;
   }

   @Override
   protected boolean handleMouseClicked(double mouseX, double mouseY, int button, int leftX, int topY) {
      if (button == 0 && this.hoveredPin != null) {
         ClientPins.toggle(this.hoveredPin);
         return true;
      } else if (button == 0 && this.hovered != null) {
         this.book.openDragon(this.hovered.uuid());
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void left() {
      this.hovered = null;
   }

   static {
      EDITOR.add("LP_LIST", "Dragons (left)", 4246630, false, 24, 40, 156, 165, 1.0F);
      EDITOR.add("RP_LIST", "Dragons (right)", 4246630, true, 2, 14, 156, 165, 1.0F);
      stored("dragons", EDITOR);
   }
}
