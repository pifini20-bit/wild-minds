package pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookCompass;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookLayoutEditor;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookTips;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonPages;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonRegistry;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.DragonPortrait;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.DragonStatGrader;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.RadarGraph;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.BondUnlocks;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.SpeciesFacts;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.DragonPageMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.GiveDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.OpenDragonGUIFromBookMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.ReleaseDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.RenameDragonMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class DragonPageSpread extends EditableBookSpread {
   private static final String[] STATS = new String[]{"CON", "ATH", "AGI", "PRW", "POT", "VIG"};
   private static final double OPEN_RANGE_SQ = 100.0;
   private static final int INK = 4144959;
   private static final int FADED = 9075298;
   private static final Identifier NEED_ICONS = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/needs.png");
   private static final int ICON = 9;
   private static final int[] STATE_COLORS = new int[]{3045946, 7035438, 10511914, 10035230};
   private static final int HOVER = 822083583;
   private static final int RENAME_ICON = 12;
   private static final Identifier BACKDROP = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/iconbacking.png");
   private static final int BACKDROP_SIZE = 88;
   private static final Identifier UNDERLINE_2 = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline2.png"
   );
   private static final Identifier UNDERLINE_3 = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline3.png"
   );
   private static final Identifier UNDERLINE_4 = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/underline4.png"
   );
   private static final String[] NEEDS = new String[]{"health", "hunger", "stamina", "rest"};
   private static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private final UUID dragon;
   private static final int COMPASS = 26;
   private boolean bondPinned;
   private boolean bondOpen;
   private int bondX;
   private int bondY;
   private int[] bondToggle;
   private int shownBond;
   private static final int TICKS_A_DAY = 24000;
   private static final long CONFIRM_MS = 3000L;
   private static final int WARN = 10035230;
   private long releaseArmed = Long.MIN_VALUE;
   private long giveArmed = Long.MIN_VALUE;
   private int giveIndex;
   private String naming;
   private static final ItemStack NAME_TAG = new ItemStack(Items.NAME_TAG);

   public DragonPageSpread(UUID dragon) {
      super(EDITOR);
      this.dragon = dragon;
   }

   private SyncTamedDragonsMessage.TamedDragonRecord record() {
      for (SyncTamedDragonsMessage.TamedDragonRecord r : ClientDragonRegistry.getDragons()) {
         if (r.uuid().equals(this.dragon)) {
            return r;
         }
      }

      return null;
   }

   @Override
   public void render(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY, float partialTick) {
      ClientDragonPages.ask(this.dragon);
      DragonPageMessage.Page page = ClientDragonPages.get(this.dragon);
      SyncTamedDragonsMessage.TamedDragonRecord record = this.record();
      Component name = DragonNames.shown(page != null ? page.name() : (record != null ? record.displayName() : null));
      DragonType type = typeOf(page != null ? page.type() : (record != null ? record.type() : null));
      int bond = page != null ? page.bond() : (record != null ? record.affection() : 0);
      this.drawTitle(
         graphics,
         font,
         false,
         (Component)(this.naming == null ? name : Component.literal(this.naming + (Util.getMillis() / 500L % 2L == 0L ? "_" : " "))),
         true,
         leftX,
         topY
      );
      this.renameIcon(graphics, leftX, topY, mouseX, mouseY);
      if (type != null) {
         BookRenderHelper.renderScaledTexture(
            graphics, BACKDROP, this.sx("LP_BACKDROP", leftX), this.sy("LP_BACKDROP", topY), this.ew("LP_BACKDROP", 88), this.eh("LP_BACKDROP", 88), 88, 88
         );
         this.line(graphics, UNDERLINE_2, "LP_UNDERLINE2", leftX, topY);
         this.line(graphics, UNDERLINE_3, "LP_UNDERLINE3", leftX, topY);
         DragonPortrait.draw(
            graphics,
            this.dragon,
            type,
            page != null ? page.genetics() : null,
            this.sx("LP_FIGURE", leftX),
            this.sy("LP_FIGURE", topY),
            this.ew("LP_FIGURE", 158),
            this.eh("LP_FIGURE", 110)
         );
         Component species = Component.translatable(type.getEntityType().getDescriptionId());
         Component second = DragonListSpread.bondName(bond);
         this.renderInfo(graphics, font, List.of(species, second), leftX, topY);
      }

      this.renderStats(graphics, font, page, leftX, topY);
      this.renderCompass(graphics, font, page, leftX, topY, partialTick);
      this.drawTitle(graphics, font, true, Component.translatable("book.dominanceambitionbookofdragons.dragon.temperament"), false, leftX, topY);
      this.line(graphics, UNDERLINE_2, "RP_TEMPER_LINE", leftX, topY);
      List<Component> labels = new ArrayList<>();

      for (String trait : SpeciesFacts.TRAITS) {
         labels.add(Component.translatable("book.dominanceambitionbookofdragons.trait." + trait));
      }

      if (page != null && page.temper().length == SpeciesFacts.TRAITS.size()) {
         RadarGraph.draw(
            graphics,
            font,
            labels,
            page.temper(),
            this.sx("RP_TRAITS", leftX),
            this.sy("RP_TRAITS", topY),
            this.ew("RP_TRAITS", 154),
            this.eh("RP_TRAITS", 80),
            this.es("RP_TRAITS"),
            4144959,
            1073741824,
            -2140452309,
            -9745877
         );
      } else if (page != null) {
         RadarGraph.draw(
            graphics,
            font,
            labels,
            new float[SpeciesFacts.TRAITS.size()],
            this.sx("RP_TRAITS", leftX),
            this.sy("RP_TRAITS", topY),
            this.ew("RP_TRAITS", 154),
            this.eh("RP_TRAITS", 80),
            this.es("RP_TRAITS"),
            4144959,
            1073741824,
            0,
            0
         );
      }

      this.drawCentered(graphics, font, "RP_NEEDS_TITLE", Component.translatable("book.dominanceambitionbookofdragons.dragon.needs"), 2039583, leftX, topY);
      this.line(graphics, UNDERLINE_4, "RP_NEEDS_LINE", leftX, topY);
      this.renderNeeds(graphics, font, page, leftX, topY);
      this.renderOpen(graphics, font, leftX, topY, mouseX, mouseY);
      this.renderHandOver(graphics, font, leftX, topY, mouseX, mouseY);
      this.renderEditorOverlay(graphics, font, leftX, topY, mouseX, mouseY);
      if (!BookLayoutEditor.ENABLED) {
         if (this.over("RP_GIVE", 46, mouseX, mouseY, leftX, topY)) {
            this.drawPanel(graphics, font, this.giveCard(), mouseX, mouseY, 170, 4144959);
         } else {
            this.shownBond = type != null ? bond : -1;
            if (this.bondPinned && type != null) {
               this.drawBond(graphics, font, type, bond);
            } else if (type != null && this.overInfoLine(font, DragonListSpread.bondName(bond), 1, mouseX, mouseY, leftX, topY)) {
               this.drawPanel(graphics, font, bondLines(bond), mouseX, mouseY, 170, 4144959);
            } else if (this.over("LP_RENAME", 12, mouseX, mouseY, leftX, topY)) {
               this.drawPanel(
                  graphics,
                  font,
                  List.of(
                     Component.translatable("book.dominanceambitionbookofdragons.dragon.rename"),
                     Component.translatable("book.dominanceambitionbookofdragons.dragon.rename.tip")
                  ),
                  mouseX,
                  mouseY,
                  170,
                  4144959
               );
            } else if (this.over("RP_RELEASE", 46, mouseX, mouseY, leftX, topY)) {
               this.drawPanel(
                  graphics,
                  font,
                  List.of(
                     Component.translatable("book.dominanceambitionbookofdragons.dragon.release"),
                     Component.translatable("book.dominanceambitionbookofdragons.dragon.release.tip")
                  ),
                  mouseX,
                  mouseY,
                  170,
                  4144959
               );
            } else if (BookRenderHelper.isMouseOver(
               mouseX, mouseY, this.sx("LP_COMPASS", leftX), this.sy("LP_COMPASS", topY), this.ew("LP_COMPASS", 26), this.eh("LP_COMPASS", 26)
            )) {
               this.drawPanel(graphics, font, this.compassCard(page, partialTick), mouseX, mouseY, 170, 4144959);
            } else {
               int stat = this.statAt(font, mouseX, mouseY, leftX, topY);
               int trait = page != null && page.temper().length == SpeciesFacts.TRAITS.size()
                  ? RadarGraph.labelAt(
                     font,
                     labels,
                     labels.size(),
                     this.sx("RP_TRAITS", leftX),
                     this.sy("RP_TRAITS", topY),
                     this.ew("RP_TRAITS", 154),
                     this.eh("RP_TRAITS", 80),
                     this.es("RP_TRAITS"),
                     mouseX,
                     mouseY
                  )
                  : -1;
               int need = page != null && page.live() ? this.needAt(font, mouseX, mouseY, leftX, topY) : -1;
               boolean unread = page != null
                  && page.temper().length != SpeciesFacts.TRAITS.size()
                  && BookRenderHelper.isMouseOver(
                     mouseX, mouseY, this.sx("RP_TRAITS", leftX), this.sy("RP_TRAITS", topY), this.ew("RP_TRAITS", 154), this.eh("RP_TRAITS", 80)
                  );
               if (unread) {
                  this.drawPanel(
                     graphics,
                     font,
                     List.of(
                        Component.translatable("book.dominanceambitionbookofdragons.dragon.temperament"),
                        Component.translatable("book.dominanceambitionbookofdragons.dragon.temperament.unread")
                     ),
                     mouseX,
                     mouseY,
                     170,
                     4144959
                  );
               } else if (stat >= 0) {
                  this.drawPanel(graphics, font, statCard(page, STATS[stat]), mouseX, mouseY, 170, 4144959);
               } else if (trait >= 0) {
                  this.drawPanel(graphics, font, BookTips.trait(SpeciesFacts.TRAITS.get(trait)), mouseX, mouseY, 170, 4144959);
               } else if (need >= 0) {
                  this.drawPanel(graphics, font, needCard(page, need), mouseX, mouseY, 170, 4144959);
               }
            }
         }
      }
   }

   @Nullable
   private Vec3 target(DragonPageMessage.Page page, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      } else {
         DragonBase body = ClientDragonPages.loaded(this.dragon);
         if (body != null) {
            return body.getPosition(partialTick);
         } else if (page != null && page.where().known()) {
            return !page.where().dimension().equals(mc.player.level().dimension().identifier().toString())
               ? null
               : new Vec3(page.where().x(), page.where().y(), page.where().z());
         } else {
            return null;
         }
      }
   }

   @Nullable
   private static String whereWord(DragonPageMessage.Page page, @Nullable Vec3 at) {
      String distance = at == null ? null : BookCompass.distance(at);
      if (distance != null) {
         return distance;
      } else if (page == null) {
         return null;
      } else if (page.where().kept()) {
         return "kept";
      } else {
         return page.where().known() ? "other_world" : "lost";
      }
   }

   private void renderCompass(GuiGraphicsExtractor graphics, Font font, DragonPageMessage.Page page, int leftX, int topY, float partialTick) {
      int x = this.sx("LP_COMPASS", leftX);
      int y = this.sy("LP_COMPASS", topY);
      int size = this.ew("LP_COMPASS", 26);
      Vec3 at = this.target(page, partialTick);
      BookCompass.draw(graphics, x, y, size, at, partialTick, 4144959, 9075298);
      String word = whereWord(page, at);
      if (word != null) {
         Component line = BookText.of(Component.translatable("book.dominanceambitionbookofdragons.dragon.where." + word));
         graphics.text(font, line, x + (size - font.width(line)) / 2, y + size + 1, 9075298, false);
      }
   }

   private List<Component> compassCard(DragonPageMessage.Page page, float partialTick) {
      List<Component> card = new ArrayList<>();
      card.add(Component.translatable("book.dominanceambitionbookofdragons.dragon.where"));
      Vec3 at = this.target(page, partialTick);
      String point = at == null ? null : BookCompass.point(at);
      if (point != null) {
         card.add(
            Component.translatable(
               "book.dominanceambitionbookofdragons.dragon.where.toward",
               new Object[]{Component.translatable("book.dominanceambitionbookofdragons.dragon.where.dir." + point)}
            )
         );
      }

      String word = whereWord(page, at);
      if (word != null) {
         card.add(Component.translatable("book.dominanceambitionbookofdragons.dragon.where." + word));
      }

      return card;
   }

   private void renderInfo(GuiGraphicsExtractor graphics, Font font, List<Component> lines, int leftX, int topY) {
      int cx = this.sx("LP_INFO", leftX) + this.ew("LP_INFO", 154) / 2;
      int y = this.sy("LP_INFO", topY);
      int pitch = BookText.line(font) + 1;

      for (int i = 0; i < lines.size(); i++) {
         Component line = BookText.of(lines.get(i));
         graphics.text(font, line, cx - font.width(line) / 2, y + i * pitch, 4144959, false);
      }
   }

   private static List<Component> bondLines(int bond) {
      return new ArrayList<>(
         List.of(
            Component.translatable("book.dominanceambitionbookofdragons.dragon.bond"),
            Component.translatable("book.dominanceambitionbookofdragons.dragon.bond.tip", new Object[]{bond, SocialBookTuning.bondLevel(bond)})
         )
      );
   }

   private void drawBond(GuiGraphicsExtractor graphics, Font font, DragonType type, int bond) {
      List<Component> lines = bondLines(bond);
      if (this.bondOpen) {
         float per = 100.0F;

         for (BondUnlocks.Unlock unlock : BondUnlocks.of(type)) {
            int colour = DragonListSpread.bondColor((int)((unlock.level() - 1) * per));
            lines.add(
               Component.translatable("book.dominanceambitionbookofdragons.bond.level", new Object[]{unlock.level(), unlock.text()})
                  .withStyle(s -> s.withColor(colour))
            );
         }
      }

      int[] panel = this.drawPanel(graphics, font, lines, this.bondX, this.bondY, 220, 4144959);
      this.bondToggle = null;
      if (panel != null) {
         String glyph = this.bondOpen ? "-" : "+";
         int gx = panel[0] + panel[2] - 6 - font.width(glyph);
         int gy = panel[1] + 6;
         graphics.pose().pushMatrix();
         graphics.pose().translate((float) (0.0F), (float) (0.0F));
         graphics.text(font, glyph, gx, gy, 4144959, false);
         graphics.pose().popMatrix();
         this.bondToggle = new int[]{gx - 3, gy - 3, font.width(glyph) + 6, 9 + 4};
      }
   }

   private boolean clickBond(double mouseX, double mouseY, int leftX, int topY) {
      if (this.bondPinned
         && this.bondToggle != null
         && BookRenderHelper.isMouseOver(mouseX, mouseY, this.bondToggle[0], this.bondToggle[1], this.bondToggle[2], this.bondToggle[3])) {
         this.bondOpen = !this.bondOpen;
         click();
         return true;
      } else if (!this.bondPinned
         && this.shownBond >= 0
         && this.overInfoLine(Minecraft.getInstance().font, DragonListSpread.bondName(this.shownBond), 1, (int)mouseX, (int)mouseY, leftX, topY)) {
         this.bondPinned = true;
         this.bondX = (int)mouseX;
         this.bondY = (int)mouseY;
         click();
         return true;
      } else {
         boolean was = this.bondPinned;
         this.unpinBond();
         return was;
      }
   }

   private void unpinBond() {
      this.bondPinned = false;
      this.bondOpen = false;
      this.bondToggle = null;
   }

   @Override
   public void left() {
      this.unpinBond();
      super.left();
   }

   private boolean overInfoLine(Font font, Component text, int index, int mouseX, int mouseY, int leftX, int topY) {
      int cx = this.sx("LP_INFO", leftX) + this.ew("LP_INFO", 154) / 2;
      int pitch = BookText.line(font) + 1;
      int width = font.width(BookText.of(text));
      return BookRenderHelper.isMouseOver(mouseX, mouseY, cx - width / 2, this.sy("LP_INFO", topY) + index * pitch, width, pitch);
   }

   private int needPitch(Font font) {
      return Math.max(BookText.line(font) + 4, this.eh("RP_NEEDS", 52) / NEEDS.length);
   }

   private int needAt(Font font, int mouseX, int mouseY, int leftX, int topY) {
      int x = this.sx("RP_NEEDS", leftX);
      int y = this.sy("RP_NEEDS", topY);
      int pitch = this.needPitch(font);

      for (int i = 0; i < NEEDS.length; i++) {
         if (BookRenderHelper.isMouseOver(mouseX, mouseY, x, y + i * pitch - 2, this.ew("RP_NEEDS", 150), pitch)) {
            return i;
         }
      }

      return -1;
   }

   private static List<Component> needCard(DragonPageMessage.Page page, int need) {
      Component name = Component.translatable("book.dominanceambitionbookofdragons.dragon." + NEEDS[need]);

      Component value = switch (need) {
         case 0 -> Component.translatable("book.dominanceambitionbookofdragons.need.of", new Object[]{Math.round(page.health()), Math.round(page.maxHealth())});
         case 1 -> Component.translatable("book.dominanceambitionbookofdragons.need.of", new Object[]{Math.round(page.food()), 100});
         case 2 -> Component.translatable("book.dominanceambitionbookofdragons.need.percent", new Object[]{Math.round(page.stamina() * 100.0F)});
         default -> Component.translatable("book.dominanceambitionbookofdragons.need.percent", new Object[]{Math.round((1.0F - page.sleepDebt()) * 100.0F)});
      };
      List<Component> card = new ArrayList<>(List.of(name, value));
      if (need == 0) {
         card.addAll(injuryLines(page.injury()));
      }

      return card;
   }

   private static List<Component> injuryLines(DragonPageMessage.Injury injury) {
      List<Component> lines = new ArrayList<>();
      if (!injury.hurt()) {
         return lines;
      } else {
         if (injury.down()) {
            lines.add(Component.translatable("book.dominanceambitionbookofdragons.injury.down"));
         }

         if (injury.weaker() > 0.0F) {
            lines.add(Component.translatable("book.dominanceambitionbookofdragons.injury.weaker", new Object[]{percent(injury.weaker())}));
         }

         if (!injury.broken().isEmpty()) {
            MutableComponent broken = Component.empty();

            for (String key : injury.broken()) {
               if (!broken.getSiblings().isEmpty()) {
                  broken.append(", ");
               }

               broken.append(Component.translatable(key));
            }

            lines.add(Component.translatable("book.dominanceambitionbookofdragons.injury.broken", new Object[]{broken}));
         }

         if (injury.mendTicks() > 0) {
            int days = (int)Math.ceil(injury.mendTicks() / 24000.0);
            lines.add(
               days <= 1
                  ? Component.translatable("book.dominanceambitionbookofdragons.injury.mends_day")
                  : Component.translatable("book.dominanceambitionbookofdragons.injury.mends_days", new Object[]{days})
            );
         }

         return lines;
      }
   }

   private static int percent(float share) {
      return Math.round(share * 100.0F);
   }

   private static List<Component> statCard(DragonPageMessage.Page page, String stat) {
      List<Component> card = new ArrayList<>(BookTips.stat(stat));
      if (page != null && page.injury().weaker() > 0.0F) {
         card.add(Component.translatable("book.dominanceambitionbookofdragons.injury.stat", new Object[]{percent(page.injury().weaker())}));
      }

      return card;
   }

   private int statAt(Font font, int mouseX, int mouseY, int leftX, int topY) {
      int x = this.sx("LP_STATS", leftX);
      int y = this.sy("LP_STATS", topY);
      int half = this.ew("LP_STATS", 154) / 2;
      int pitch = BookText.line(font) + 2;

      for (int i = 0; i < STATS.length; i++) {
         if (BookRenderHelper.isMouseOver(mouseX, mouseY, x + i / 3 * half, y + i % 3 * pitch - 1, 40, pitch)) {
            return i;
         }
      }

      return -1;
   }

   private void line(GuiGraphicsExtractor graphics, Identifier texture, String slot, int leftX, int topY) {
      BookRenderHelper.renderNative(graphics, texture, this.sx(slot, leftX), this.sy(slot, topY), this.ew(slot, 0), this.eh(slot, 0));
   }

   private void renderStats(GuiGraphicsExtractor graphics, Font font, DragonPageMessage.Page page, int leftX, int topY) {
      int x = this.sx("LP_STATS", leftX);
      int y = this.sy("LP_STATS", topY);
      int half = this.ew("LP_STATS", 154) / 2;
      int pitch = BookText.line(font) + 2;
      boolean known = page != null && page.stats().length == STATS.length;

      for (int i = 0; i < STATS.length; i++) {
         char grade = known ? DragonStatGrader.gradeFromScore(Math.round(page.stats()[i])) : 63;
         int color = known ? DragonStatGrader.gradeColor(grade) : 9075298;
         int cx = x + i / 3 * half;
         int cy = y + i % 3 * pitch;
         graphics.text(font, BookText.literal(STATS[i]), cx, cy, 4144959, false);
         graphics.text(font, BookText.literal(String.valueOf(grade)), cx + 30, cy, color, false);
      }
   }

   private void renderNeeds(GuiGraphicsExtractor graphics, Font font, DragonPageMessage.Page page, int leftX, int topY) {
      if (page != null) {
         if (!page.live()) {
            this.drawText(graphics, font, "RP_NEEDS", List.of(Component.translatable("book.dominanceambitionbookofdragons.dragon.away")), 9075298, leftX, topY);
         } else {
            String[] keys = NEEDS;
            DragonPageSpread.State[] states = new DragonPageSpread.State[]{health(page), fed(page), stamina(page), rest(page)};
            int x = this.sx("RP_NEEDS", leftX);
            int y = this.sy("RP_NEEDS", topY);
            int pitch = this.needPitch(font);
            int labelW = 0;

            for (String key : keys) {
               labelW = Math.max(labelW, font.width(BookText.of(Component.translatable("book.dominanceambitionbookofdragons.dragon." + key))));
            }

            int textX = x + 9 + 4;

            for (int i = 0; i < keys.length; i++) {
               if (states[i] != null) {
                  int ry = y + i * pitch;
                  RenderSystem.enableBlend();
                  graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, NEED_ICONS, x, ry - 1, (float) (i * 9), (float) (0.0F), 9, 9, 9 * keys.length, 9);
                  RenderSystem.disableBlend();
                  graphics.text(font, BookText.of(Component.translatable("book.dominanceambitionbookofdragons.dragon." + keys[i])), textX, ry, 4144959, false);
                  Component word = BookText.of(Component.translatable("book.dominanceambitionbookofdragons.need." + states[i].word()));
                  int wordX = textX + labelW + 8;
                  graphics.text(font, word, wordX, ry, STATE_COLORS[states[i].level()], false);
                  if (i == 0 && page.injury().weaker() > 0.0F) {
                     Component weaker = BookText.of(
                        Component.translatable("book.dominanceambitionbookofdragons.injury.short", new Object[]{percent(page.injury().weaker())})
                     );
                     graphics.text(font, weaker, wordX + font.width(word) + 4, ry, STATE_COLORS[states[i].level()], false);
                  }
               }
            }
         }
      }
   }

   private static DragonPageSpread.State health(DragonPageMessage.Page page) {
      if (page.injury().down()) {
         return new DragonPageSpread.State("collapsed", 3);
      } else if (page.injury().hurt()) {
         return new DragonPageSpread.State("injured", 2);
      } else {
         float share = page.maxHealth() > 0.0F ? page.health() / page.maxHealth() : 0.0F;
         if (share >= 0.75F) {
            return new DragonPageSpread.State("hale", 0);
         } else if (share >= 0.5F) {
            return new DragonPageSpread.State("scratched", 1);
         } else {
            return share >= 0.25F ? new DragonPageSpread.State("wounded", 2) : new DragonPageSpread.State("near_death", 3);
         }
      }
   }

   private static DragonPageSpread.State fed(DragonPageMessage.Page page) {
      float food = page.food();
      if (food < 0.0F) {
         return null;
      } else if (food >= 85.0F) {
         return new DragonPageSpread.State("full", 0);
      } else if (food >= 60.0F) {
         return new DragonPageSpread.State("fed", 0);
      } else if (food >= 40.0F) {
         return new DragonPageSpread.State("peckish", 1);
      } else {
         return food >= 30.0F ? new DragonPageSpread.State("hungry", 2) : new DragonPageSpread.State("starving", 3);
      }
   }

   private static DragonPageSpread.State stamina(DragonPageMessage.Page page) {
      float share = page.stamina();
      if (share < 0.0F) {
         return null;
      } else if (share >= 0.75F) {
         return new DragonPageSpread.State("fresh", 0);
      } else if (share >= 0.45F) {
         return new DragonPageSpread.State("steady", 1);
      } else {
         return share >= 0.2F ? new DragonPageSpread.State("winded", 2) : new DragonPageSpread.State("spent", 3);
      }
   }

   private static DragonPageSpread.State rest(DragonPageMessage.Page page) {
      if (page.sleepDebt() < 0.0F) {
         return null;
      } else {
         float rested = 1.0F - page.sleepDebt();
         if (rested >= 0.75F) {
            return new DragonPageSpread.State("rested", 0);
         } else if (rested >= 0.5F) {
            return new DragonPageSpread.State("drowsy", 1);
         } else {
            return rested >= 0.25F ? new DragonPageSpread.State("weary", 2) : new DragonPageSpread.State("exhausted", 3);
         }
      }
   }

   private static DragonType typeOf(String name) {
      if (name == null) {
         return null;
      } else {
         try {
            return DragonType.valueOf(name);
         } catch (IllegalArgumentException var2) {
            return null;
         }
      }
   }

   private boolean near() {
      DragonBase body = ClientDragonPages.loaded(this.dragon);
      Minecraft mc = Minecraft.getInstance();
      return body != null && mc.player != null && body.distanceToSqr(mc.player) <= 100.0;
   }

   private void renderOpen(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY) {
      int x = this.sx("RP_OPEN", leftX);
      int y = this.sy("RP_OPEN", topY);
      int w = this.ew("RP_OPEN", 50);
      int h = this.eh("RP_OPEN", 16);
      this.drawBacking(graphics, x, y, w, h);
      Component label = BookText.of(Component.translatable("book.dominanceambitionbookofdragons.dragon.open"));
      boolean near = this.near();
      graphics.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, near ? 4144959 : 9075298, false);
      if (near && !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, x, y, w, h)) {
         graphics.fill(x, y, x + w, y + h, 822083583);
      }
   }

   private static boolean armed(long since) {
      return since != Long.MIN_VALUE && Util.getMillis() - since < 3000L;
   }

   private boolean over(String slot, int width, double mouseX, double mouseY, int leftX, int topY) {
      return BookRenderHelper.isMouseOver(mouseX, mouseY, this.sx(slot, leftX), this.sy(slot, topY), this.ew(slot, width), this.eh(slot, 16));
   }

   private static List<Player> receivers() {
      Minecraft mc = Minecraft.getInstance();
      List<Player> near = new ArrayList<>();
      if (mc.level != null && mc.player != null) {
         double range = 16.0;

         for (Player other : mc.level.players()) {
            if (other != mc.player && !other.isSpectator() && other.distanceToSqr(mc.player) <= range * range) {
               near.add(other);
            }
         }

         near.sort(Comparator.comparingDouble(p -> p.distanceToSqr(mc.player)));
         return near;
      } else {
         return near;
      }
   }

   private Player receiver() {
      List<Player> near = receivers();
      return near.isEmpty() ? null : near.get(Math.floorMod(this.giveIndex, near.size()));
   }

   private List<Component> giveCard() {
      Player to = this.receiver();
      if (!this.near()) {
         return List.of(
            Component.translatable("book.dominanceambitionbookofdragons.dragon.give"), Component.translatable("book.dominanceambitionbookofdragons.dragon.too_far")
         );
      } else {
         return to == null
            ? List.of(
               Component.translatable("book.dominanceambitionbookofdragons.dragon.give"),
               Component.translatable("book.dominanceambitionbookofdragons.dragon.give_nobody")
            )
            : List.of(
               Component.translatable("book.dominanceambitionbookofdragons.dragon.give_to", new Object[]{to.getDisplayName()}),
               Component.translatable("book.dominanceambitionbookofdragons.dragon.give.tip")
            );
      }
   }

   private void renderHandOver(GuiGraphicsExtractor graphics, Font font, int leftX, int topY, int mouseX, int mouseY) {
      boolean near = this.near();
      this.button(
         graphics,
         font,
         "RP_GIVE",
         near && this.receiver() != null,
         armed(this.giveArmed),
         "book.dominanceambitionbookofdragons.dragon.give",
         leftX,
         topY,
         mouseX,
         mouseY
      );
      this.button(
         graphics, font, "RP_RELEASE", near, armed(this.releaseArmed), "book.dominanceambitionbookofdragons.dragon.release", leftX, topY, mouseX, mouseY
      );
   }

   private void button(GuiGraphicsExtractor graphics, Font font, String slot, boolean live, boolean armed, String key, int leftX, int topY, int mouseX, int mouseY) {
      int x = this.sx(slot, leftX);
      int y = this.sy(slot, topY);
      int w = this.ew(slot, 46);
      int h = this.eh(slot, 16);
      this.drawBacking(graphics, x, y, w, h);
      Component label = BookText.of(Component.translatable(armed ? "book.dominanceambitionbookofdragons.dragon.sure" : key));
      graphics.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, !live ? 9075298 : (armed ? 10035230 : 4144959), false);
      if (live && !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, x, y, w, h)) {
         graphics.fill(x, y, x + w, y + h, 822083583);
      }
   }

   private void renameIcon(GuiGraphicsExtractor graphics, int leftX, int topY, int mouseX, int mouseY) {
      int x = this.sx("LP_RENAME", leftX);
      int y = this.sy("LP_RENAME", topY);
      int size = this.ew("LP_RENAME", 12);
      if (this.naming != null || !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, x, y, size, size)) {
         graphics.fill(x, y, x + size, y + size, 822083583);
      }

      graphics.pose().pushMatrix();
      graphics.pose().translate((float) (x), (float) (y));
      graphics.pose().scale((float) (size / 16.0F), (float) (size / 16.0F));
      graphics.item(NAME_TAG, 0, 0);
      graphics.pose().popMatrix();
   }

   @Override
   protected boolean handleMouseClicked(double mouseX, double mouseY, int button, int leftX, int topY) {
      if (button == 0 && this.clickBond(mouseX, mouseY, leftX, topY)) {
         return true;
      } else if (button == 0 && this.over("LP_RENAME", 12, mouseX, mouseY, leftX, topY)) {
         if (this.naming == null) {
            this.naming = "";
         } else {
            this.nameIt();
         }

         click();
         return true;
      } else if (!this.near()) {
         return false;
      } else if (this.over("RP_GIVE", 46, mouseX, mouseY, leftX, topY)) {
         return this.clickGive(button);
      } else if (this.over("RP_RELEASE", 46, mouseX, mouseY, leftX, topY)) {
         return this.clickRelease(button);
      } else if (button != 0) {
         return false;
      } else if (!BookRenderHelper.isMouseOver(
         mouseX, mouseY, this.sx("RP_OPEN", leftX), this.sy("RP_OPEN", topY), this.ew("RP_OPEN", 50), this.eh("RP_OPEN", 16)
      )) {
         return false;
      } else {
         ControlNetwork.sendToServer(new OpenDragonGUIFromBookMessage(this.dragon));
         click();
         return true;
      }
   }

   private boolean clickGive(int button) {
      Player to = this.receiver();
      if (to == null) {
         return false;
      } else if (button == 1) {
         this.giveIndex++;
         this.giveArmed = Long.MIN_VALUE;
         click();
         return true;
      } else if (button != 0) {
         return false;
      } else {
         if (armed(this.giveArmed)) {
            ControlNetwork.sendToServer(new GiveDragonMessage(this.dragon, to.getUUID()));
            this.giveArmed = Long.MIN_VALUE;
         } else {
            this.giveArmed = Util.getMillis();
            this.releaseArmed = Long.MIN_VALUE;
         }

         click();
         return true;
      }
   }

   private boolean clickRelease(int button) {
      if (button != 0) {
         return false;
      } else {
         if (armed(this.releaseArmed)) {
            ControlNetwork.sendToServer(new ReleaseDragonMessage(this.dragon));
            this.releaseArmed = Long.MIN_VALUE;
         } else {
            this.releaseArmed = Util.getMillis();
            this.giveArmed = Long.MIN_VALUE;
         }

         click();
         return true;
      }
   }

   private void nameIt() {
      ControlNetwork.sendToServer(new RenameDragonMessage(this.dragon, this.naming));
      this.naming = null;
   }

   @Override
   public boolean keyPressed(int keyCode, int scanCode, int modifiers, int leftX, int topY) {
      if (this.naming == null) {
         return super.keyPressed(keyCode, scanCode, modifiers, leftX, topY);
      } else {
         if (keyCode == 257 || keyCode == 335) {
            this.nameIt();
         } else if (keyCode == 256) {
            this.naming = null;
         } else if (keyCode == 259 && !this.naming.isEmpty()) {
            this.naming = this.naming.substring(0, this.naming.length() - 1);
         }

         return true;
      }
   }

   @Override
   public boolean charTyped(net.minecraft.client.input.CharacterEvent event$) {
      char character = (char) event$.codepoint();
      int modifiers = 0;
      if (this.naming == null) {
         return false;
      } else {
         if (!Character.isISOControl(character) && character != 167 && this.naming.length() < 24) {
            this.naming = this.naming + character;
         }

         return true;
      }
   }

   private static void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   static {
      EDITOR.add("LP_BACKDROP", "Portrait backdrop", 1087154688, false, 59, 47, 88, 88, 1.0F);
      EDITOR.add("LP_FIGURE", "Portrait", 1073794048, false, 24, 36, 158, 110, 1.0F);
      EDITOR.add("LP_UNDERLINE2", "Portrait underline 2", 16737792, false, 27, 138, 156, 7, 1.0F);
      EDITOR.add("LP_UNDERLINE3", "Stats underline", 16737792, false, 32, 173, 146, 3, 1.0F);
      EDITOR.addText("LP_INFO", "Species, stage, bond", 8930508, false, 26, 150, 154, 22, 1.0F);
      EDITOR.addText("LP_STATS", "Grades", 2263244, false, 26, 176, 154, 40, 1.0F);
      EDITOR.add("LP_COMPASS", "Compass", 1087119940, false, 152, 38, 26, 26, 1.0F);
      EDITOR.add("RP_TEMPER_LINE", "Temperament underline", 16737792, true, 0, 26, 156, 7, 1.0F);
      EDITOR.add("RP_TRAITS", "Temperament", 2263244, true, 4, 36, 154, 80, 0.5F);
      EDITOR.addText("RP_NEEDS_TITLE", "Needs title", 11162880, true, 0, 120, 160, 10, 1.0F);
      EDITOR.add("RP_NEEDS_LINE", "Needs underline", 16737792, true, 2, 134, 156, 7, 1.0F);
      EDITOR.addText("RP_NEEDS", "Needs", 2271812, true, 6, 146, 150, 52, 1.0F);
      EDITOR.add("RP_OPEN", "Open button", 13378116, true, 6, 204, 50, 16, 1.0F);
      EDITOR.add("RP_GIVE", "Give button", 13378116, true, 59, 204, 46, 16, 1.0F);
      EDITOR.add("RP_RELEASE", "Release button", 13378116, true, 108, 204, 46, 16, 1.0F);
      EDITOR.add("LP_RENAME", "Rename button", 13378116, false, 168, 13, 12, 12, 1.0F);
      stored("dragon", EDITOR);
   }

   private record State(String word, int level) {
   }
}
