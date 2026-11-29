package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookCompass;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonPages;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonRegistry;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientPaintedDragons;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientPins;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.PaintedDragonsMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RemovePaintedMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class PaintedListSpread extends EditableBookSpread {
   public static final int PER_PAGE = 5;
   public static final int PER_SPREAD = 10;
   private static final int INK = 4144959;
   private static final int FADED = 9075298;
   private static final int ICON = 32;
   private static final int SPLAT = 22;
   private static final int SPLAT_LEFT = 2;
   private static final int HEAD = 16;
   private static final int STRIP_GROW = 2;
   private static final Identifier SPLAT_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/paint_splat.png"
   );
   private static final float FRESH = 0.6F;
   private static final float FADING = 0.25F;
   private static final long TICKS_A_DAY = 24000L;
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private final int spreadIndex;
   private PaintedDragonsMessage.Row hovered;
   private UUID hoveredPin;
   private UUID removing;
   private int askX;
   private int askY;
   private int[] yes;
   private int[] no;

   public PaintedListSpread(int spreadIndex) {
      super(EDITOR);
      this.spreadIndex = spreadIndex;
   }

   public static List<PaintedDragonsMessage.Row> rows() {
      List<PaintedDragonsMessage.Row> out = new ArrayList<>();

      for (PaintedDragonsMessage.Row row : ClientPaintedDragons.rows()) {
         if (!owned(row)) {
            out.add(row);
         }
      }

      out.sort(
         Comparator.<PaintedDragonsMessage.Row, Boolean>comparing(rowx -> !rowx.on())
            .thenComparing(Comparator.comparingLong(PaintedDragonsMessage.Row::paintedAt).reversed())
      );
      return out;
   }

   private static boolean owned(PaintedDragonsMessage.Row row) {
      for (SyncTamedDragonsMessage.TamedDragonRecord record : ClientDragonRegistry.getDragons()) {
         if (record.uuid().equals(row.dragon())) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      ClientPaintedDragons.ask();
      if (this.spreadIndex == 0) {
         this.drawTitle(graphics, font, false, Component.translatable("book.dominanceambitionbookofdragons.chapter.painted"), true, leftX, topY);
      }

      List<PaintedDragonsMessage.Row> rows = rows();
      this.hovered = null;
      this.hoveredPin = null;
      int first = this.spreadIndex * 10;
      this.page(graphics, font, "LP_LIST", rows, first, leftX, topY, mouseX, mouseY, partialTick);
      this.page(graphics, font, "RP_LIST", rows, first + 5, leftX, topY, mouseX, mouseY, partialTick);
      if (this.spreadIndex == 0 && rows.isEmpty()) {
         this.drawText(graphics, font, "LP_LIST", List.of(Component.translatable("book.dominanceambitionbookofdragons.painted.empty")), 4144959, leftX, topY);
      }

      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
      if (!BookLayoutEditor.ENABLED) {
         if (this.removing != null) {
            this.renderRemove(graphics, font, mouseX, mouseY);
         } else if (this.hoveredPin != null) {
            BookRenderHelper.drawHint(
               graphics,
               font,
               List.of(
                  Component.translatable(
                     ClientPins.pinned(this.hoveredPin) ? "book.dominanceambitionbookofdragons.unpin" : "book.dominanceambitionbookofdragons.pin"
                  )
               ),
               mouseX,
               mouseY,
               170,
               4144959
            );
         } else if (this.hovered != null) {
            this.drawPanel(graphics, font, card(this.hovered, partialTick), mouseX, mouseY, 170, 4144959);
         }
      }
   }

   private void page(
      GuiGraphicsExtractor graphics,
      Font font,
      String list,
      List<PaintedDragonsMessage.Row> rows,
      int first,
      int leftX,
      int topY,
      int mouseX,
      int mouseY,
      float partialTick
   ) {
      for (int i = 0; i < 5 && first + i < rows.size(); i++) {
         PaintedDragonsMessage.Row row = rows.get(first + i);
         int[] at = this.row(list, i, leftX, topY);
         boolean over = !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, at[0], at[1], at[2], at[3]);
         if (over) {
            this.hovered = row;
         }

         int lift = over ? 1 : 0;
         DragonListSpread.drawRowStrip(graphics, at, 32, lift, 2);
         int x = at[0] - lift;
         int cy = at[1] + at[3] / 2 - lift;
         splat(graphics, row, x + 5 - 2, cy - 11);
         DragonType type = type(row);
         if (type != null) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DragonListSpread.head(type), x + 8, cy - 8, (float) (0.0F), (float) (0.0F), 16, 16, 64, 64, 64, 64);
         }

         int ink = row.on() ? 4144959 : 9075298;
         int textX = x + 32 + 4;
         int compassX = at[0] + at[2] - 26 - 4 - lift;
         int pinX = compassX - 8 - 3;
         int pinY = cy - 4;
         boolean overPin = over && BookRenderHelper.isMouseOver(mouseX, mouseY, pinX - 1, pinY - 1, 10, 10);
         if (overPin) {
            this.hoveredPin = row.dragon();
         }

         ClientPins.draw(graphics, pinX, pinY, ClientPins.pinned(row.dragon()), overPin);
         int textW = pinX - textX - 3;
         Component name = type == null ? Component.literal(row.species()) : Component.translatable(type.getEntityType().getDescriptionId());
         graphics.text(font, fit(font, name.getString(), textW), textX, cy - 9, ink, false);
         graphics.text(font, fit(font, state(row).getString(), textW), textX, cy + 1, 9075298, false);
         Vec3 target = target(row, partialTick);
         BookCompass.drawNeedle(graphics, compassX, cy - 13, 26, target, partialTick, ink, 9075298);
      }
   }

   private int[] row(String list, int index, int leftX, int topY) {
      int h = this.eh(list, 165) / 5;
      return new int[]{this.sx(list, leftX), this.sy(list, topY) + index * h, this.ew(list, 156), h};
   }

   private static void splat(GuiGraphicsExtractor graphics, PaintedDragonsMessage.Row row, int x, int y) {
      int rgb = row.rgb();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, row.on() ? 1.0F : 0.45F);
      graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SPLAT_TEXTURE, x, y, (float) (0.0F), (float) (0.0F), 22, 22, 22, 22);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.disableBlend();
   }

   private static Component fit(Font font, String text, int width) {
      Component out;
      for (out = BookText.literal(text); font.width(out) > width && text.length() > 1; out = BookText.literal(text + ".")) {
         text = text.substring(0, text.length() - 1);
      }

      return out;
   }

   private static DragonType type(PaintedDragonsMessage.Row row) {
      try {
         return DragonType.valueOf(row.species());
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   private static Vec3 target(PaintedDragonsMessage.Row row, float partialTick) {
      DragonBase body = row.on() ? ClientDragonPages.loaded(row.dragon()) : null;
      if (body != null) {
         return body.getPosition(partialTick);
      } else {
         Minecraft mc = Minecraft.getInstance();
         return mc.player != null && row.dimension().equals(mc.player.level().dimension().identifier().toString())
            ? new Vec3(row.x(), row.y(), row.z())
            : null;
      }
   }

   private static Component state(PaintedDragonsMessage.Row row) {
      Component paint;
      if (!row.on()) {
         paint = Component.translatable("book.dominanceambitionbookofdragons.painted.ended." + row.ended());
      } else {
         long now = ClientPaintedDragons.serverNow();
         float left = row.until() <= row.paintedAt() ? 0.0F : (float)(row.until() - now) / (float)(row.until() - row.paintedAt());
         paint = Component.translatable(
            left > 0.6F
               ? "book.dominanceambitionbookofdragons.painted.fresh"
               : (left > 0.25F ? "book.dominanceambitionbookofdragons.painted.fading" : "book.dominanceambitionbookofdragons.painted.thin")
         );
      }

      Component where = whereWord(row);
      return (Component)(where == null ? paint : Component.translatable("book.dominanceambitionbookofdragons.painted.state", new Object[]{paint, where}));
   }

   private static Component whereWord(PaintedDragonsMessage.Row row) {
      Vec3 at = target(row, 1.0F);
      String word = at == null ? "other_world" : BookCompass.distance(at);
      return word == null ? null : Component.translatable("book.dominanceambitionbookofdragons.dragon.where." + word);
   }

   private static List<Component> card(PaintedDragonsMessage.Row row, float partialTick) {
      List<Component> out = new ArrayList<>();
      DragonType type = type(row);
      out.add(type == null ? Component.literal(row.species()) : Component.translatable(type.getEntityType().getDescriptionId()));
      out.add(
         Component.translatable(row.glow() ? "book.dominanceambitionbookofdragons.painted.glow_paint" : "book.dominanceambitionbookofdragons.painted.paint")
            .withStyle(s -> s.withColor(row.rgb()))
      );
      long now = ClientPaintedDragons.serverNow();
      out.add(Component.translatable("book.dominanceambitionbookofdragons.painted.painted_ago", new Object[]{days(now - row.paintedAt())}));
      out.add(
         row.on()
            ? Component.translatable("book.dominanceambitionbookofdragons.painted.left", new Object[]{days(Math.max(0L, row.until() - now))})
            : Component.translatable("book.dominanceambitionbookofdragons.painted.ended." + row.ended())
      );
      Vec3 at = target(row, partialTick);
      String point = at == null ? null : BookCompass.point(at);
      if (point != null) {
         out.add(
            Component.translatable(
               "book.dominanceambitionbookofdragons.dragon.where.toward",
               new Object[]{Component.translatable("book.dominanceambitionbookofdragons.dragon.where.dir." + point)}
            )
         );
      }

      Component where = whereWord(row);
      if (where != null) {
         out.add(where);
      }

      return out;
   }

   private static Component days(long ticks) {
      if (ticks < 12000L) {
         return Component.translatable("book.dominanceambitionbookofdragons.painted.under_day");
      } else {
         long days = Math.max(1L, Math.round(ticks / 24000.0));
         return days == 1L
            ? Component.translatable("book.dominanceambitionbookofdragons.painted.day")
            : Component.translatable("book.dominanceambitionbookofdragons.painted.days", new Object[]{days});
      }
   }

   private void renderRemove(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
      Component remove = BookText.of(Component.translatable("book.dominanceambitionbookofdragons.painted.remove.yes"));
      Component keep = BookText.of(Component.translatable("book.dominanceambitionbookofdragons.painted.remove.no"));
      int[] panel = BookRenderHelper.drawHint(
         graphics,
         font,
         List.of(Component.translatable("book.dominanceambitionbookofdragons.painted.remove"), Component.literal(" "), Component.literal(" ")),
         this.askX,
         this.askY,
         170,
         4144959
      );
      if (panel != null) {
         int y = panel[1] + panel[3] - 6 - 9;
         int x = panel[0] + 6;
         int right = panel[0] + panel[2] - 6;
         this.yes = new int[]{x - 2, y - 2, font.width(remove) + 4, 9 + 3};
         this.no = new int[]{right - font.width(keep) - 2, y - 2, font.width(keep) + 4, 9 + 3};
         graphics.pose().pushMatrix();
         graphics.pose().translate((float) (0.0F), (float) (0.0F));
         answer(graphics, font, remove, this.yes, 10035230, mouseX, mouseY);
         answer(graphics, font, keep, this.no, 4144959, mouseX, mouseY);
         graphics.pose().popMatrix();
      }
   }

   private static void answer(GuiGraphicsExtractor graphics, Font font, Component text, int[] box, int colour, int mouseX, int mouseY) {
      if (BookRenderHelper.isMouseOver(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
         graphics.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], 822083583);
      }

      graphics.text(font, text, box[0] + 2, box[1] + 2, colour, false);
   }

   @Override
   protected boolean handleMouseClicked(double mouseX, double mouseY, int button, int leftX, int topY) {
      if (this.removing != null) {
         if (button == 0 && this.yes != null && BookRenderHelper.isMouseOver(mouseX, mouseY, this.yes[0], this.yes[1], this.yes[2], this.yes[3])) {
            ClientPaintedDragons.remove(this.removing);
            ControlNetwork.sendToServer(new RemovePaintedMessage(this.removing));
         }

         this.removing = null;
         return true;
      } else if (button == 1 && this.hovered != null) {
         this.removing = this.hovered.dragon();
         this.askX = (int)mouseX;
         this.askY = (int)mouseY;
         this.yes = null;
         this.no = null;
         return true;
      } else if (button == 0 && this.hoveredPin != null) {
         ClientPins.toggle(this.hoveredPin);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void left() {
      this.hovered = null;
      this.removing = null;
   }

   static {
      EDITOR.add("LP_LIST", "Painted (left)", 4246630, false, 24, 40, 156, 165, 1.0F);
      EDITOR.add("RP_LIST", "Painted (right)", 4246630, true, 2, 14, 156, 165, 1.0F);
      stored("painted", EDITOR);
   }
}
