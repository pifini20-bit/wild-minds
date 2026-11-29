package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonClass;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;

public final class BookTabs {
   public static final int LEVELS = 5;
   private static final int RIBBON_W = 34;
   private static final int RIBBON_H = 20;
   private static final int RIBBON_PITCH = 22;
   private static final int SEAT = 10;
   private static final int BOX_W = 32;
   private static final int ICON = 16;
   private static final int SLIDE = 6;
   private static final float SETTLE = 0.25F;
   private static final String ART = "_ART";
   private static final String ICON_SLOT = "_ICON";
   private static final String NEW_SLOT = "_NEW";
   private static final int MARK = 8;
   public static final String MANUAL = "MANUAL";
   public static final String ALBUM = "ALBUM";
   public static final String TRACKED = "TRACKED";
   public static final BookLayoutEditor EDITOR = new BookLayoutEditor();
   private static final Map<String, Boolean> ON_RIGHT;
   private final Map<String, Float> out = new HashMap<>();
   private final Map<String, Float> shownX = new HashMap<>();
   private final Map<String, Boolean> shownRight = new HashMap<>();
   private final Map<String, String> shownLevel = new HashMap<>();
   private final Map<String, int[]> boxes = new HashMap<>();
   private final Map<String, Float> drawnOut = new HashMap<>();
   private long lastFrame = Long.MIN_VALUE;
   private BookTabs.Tab hovered;
   private static final float APPEAR_MS = 260.0F;
   private static final float APPEAR_STAGGER = 0.12F;
   private static final Identifier GENERIC_RIBBONS;
   private static final List<String> GENERIC_ORDER;
   private static final ItemStack PAINTBALL;
   private static final Identifier ALBUM_ICON;
   private static final Identifier MANUAL_ICON;

   private static String slot(String key, boolean right) {
      return "TAB_" + key + (right ? "_R" : "_L");
   }

   private static String level(boolean right, int level) {
      return "LEVEL_" + (right ? "R" : "L") + level;
   }

   public static boolean shows(String slot) {
      if (slot.startsWith("LEVEL_")) {
         return true;
      } else {
         String owner = null;

         for (DragonClass c : ClassProgress.present()) {
            if (slot.startsWith("TAB_" + c.name() + "_")) {
               owner = c.name();
            }
         }

         for (String chapter : List.of("MANUAL", "ALBUM", "TRACKED")) {
            if (slot.startsWith("TAB_" + chapter + "_")) {
               owner = chapter;
            }
         }

         if (owner == null) {
            return false;
         } else {
            String box = box(slot);
            if (box.endsWith("_R") != ON_RIGHT.getOrDefault(owner, true)) {
               return false;
            } else if (box.equals(slot)) {
               return true;
            } else {
               String selected = EDITOR.selected();
               return selected != null && box(selected).equals(box);
            }
         }
      }
   }

   private static String box(String slot) {
      if (slot.endsWith("_ART")) {
         return slot.substring(0, slot.length() - "_ART".length());
      } else if (slot.endsWith("_ICON")) {
         return slot.substring(0, slot.length() - "_ICON".length());
      } else {
         return slot.endsWith("_NEW") ? slot.substring(0, slot.length() - "_NEW".length()) : slot;
      }
   }

   private static Identifier ribbon(DragonClass dragonClass) {
      return Identifier.fromNamespaceAndPath(
         "dominanceambitionbookofdragons", "textures/gui/book/pagemarker" + (ClassProgress.ORDER.indexOf(dragonClass) % 3 + 1) + "_dyes.png"
      );
   }

   private static void icon(GuiGraphicsExtractor graphics, BookTabs.Tab tab, int x, int y, int size) {
      if (tab.dragonClass() != null) {
         ClassProgress.drawIcon(graphics, tab.dragonClass(), x, y, size);
      } else if ("TRACKED".equals(tab.key())) {
         graphics.pose().pushMatrix();
         graphics.pose().translate((float) (x), (float) (y));
         graphics.pose().scale((float) (size / 16.0F), (float) (size / 16.0F));
         graphics.item(PAINTBALL, 0, 0);
         graphics.pose().popMatrix();
         RenderSystem.clear(256, (net.minecraft.util.Util.getPlatform() == net.minecraft.util.Util.OS.OSX));
      } else {
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, "ALBUM".equals(tab.key()) ? ALBUM_ICON : MANUAL_ICON, x, y, (float) (0.0F), (float) (0.0F), size, size, 16, 16, 16, 16);
      }
   }

   private static Component name(BookTabs.Tab tab) {
      if (tab.dragonClass() != null) {
         return ClassProgress.name(tab.dragonClass());
      } else {
         String var1 = tab.key();

         return Component.translatable(switch (var1) {
            case "ALBUM" -> "book.dominanceambitionbookofdragons.chapter.album";
            case "TRACKED" -> "book.dominanceambitionbookofdragons.chapter.painted";
            default -> "book.dominanceambitionbookofdragons.chapter.manual";
         });
      }
   }

   private static boolean right(BookTabs.Tab tab, int current) {
      return current < tab.start();
   }

   private static Map<String, Integer> levels(List<BookTabs.Tab> tabs, int current) {
      List<BookTabs.Tab> ahead = new ArrayList<>();
      List<BookTabs.Tab> passed = new ArrayList<>();

      for (BookTabs.Tab tab : tabs) {
         (right(tab, current) ? ahead : passed).add(tab);
      }

      ahead.sort(Comparator.comparingInt(BookTabs.Tab::start));
      passed.sort(Comparator.comparingInt(BookTabs.Tab::start).reversed());
      Map<String, Integer> levels = new HashMap<>();
      place(ahead, true, levels);
      place(passed, false, levels);
      return levels;
   }

   private static void place(List<BookTabs.Tab> side, boolean right, Map<String, Integer> levels) {
      List<List<BookTabs.Tab>> groups = new ArrayList<>();

      for (BookTabs.Tab tab : side) {
         groups.add(new ArrayList<>(List.of(tab)));
      }

      while (groups.size() > 5) {
         int best = 0;
         int fewest = Integer.MAX_VALUE;

         for (int i = 0; i + 1 < groups.size(); i++) {
            List<BookTabs.Tab> near = groups.get(i);
            BookTabs.Tab between = right ? near.get(near.size() - 1) : groups.get(i + 1).get(0);
            int pages = between.dragonClass() == null ? 1 : ClassProgress.species(between.dragonClass()).size();
            if (pages <= fewest) {
               fewest = pages;
               best = i;
            }
         }

         groups.get(best).addAll(groups.remove(best + 1));
      }

      for (int ix = 0; ix < groups.size(); ix++) {
         for (BookTabs.Tab tab : groups.get(ix)) {
            levels.put(tab.key(), ix + 1);
         }
      }
   }

   public void render(GuiGraphicsExtractor graphics, List<BookTabs.Tab> tabs, int current, int leftX, int topY, int mouseX, int mouseY) {
      this.hovered = null;
      this.boxes.clear();
      long now = Util.getMillis();
      float step = this.lastFrame == Long.MIN_VALUE ? 1.0F : Math.min(1.0F, (float)(now - this.lastFrame) / 260.0F);
      this.lastFrame = now;
      Map<String, Integer> levels = levels(tabs, current);
      List<BookTabs.Tab> order = new ArrayList<>(tabs);
      order.sort(Comparator.comparingInt(BookTabs.Tab::start));
      int waiting = 0;
      boolean open = current != 0;

      for (BookTabs.Tab tab : tabs) {
         String c = tab.key();
         float parked = -0.12F * order.indexOf(tab);
         Boolean wasRight = this.shownRight.get(c);
         boolean right = !open && wasRight != null ? wasRight : right(tab, current);
         String level = !open && this.shownLevel.containsKey(c) ? this.shownLevel.get(c) : level(right, levels.get(c));
         ON_RIGHT.put(c, right);
         String box = slot(c, right);
         int targetX = EDITOR.getX(level);
         EDITOR.get(box).x = targetX;
         Float shown = this.shownX.get(c);
         boolean sameSide = wasRight != null && wasRight == right;
         float x = shown != null && sameSide ? shown + (targetX - shown) * 0.25F : targetX;
         float appear = this.drawnOut.getOrDefault(c, parked);
         if (open && wasRight != null && !sameSide) {
            appear = -0.12F * waiting++;
         }

         appear = open ? Math.min(1.0F, appear + step) : Math.max(parked, Math.min(1.0F, appear) - step);
         this.drawnOut.put(c, appear);
         this.shownX.put(c, x);
         this.shownRight.put(c, right);
         this.shownLevel.put(c, level);
         int[] clip = new int[]{leftX + Math.round(x), topY + EDITOR.getY(box), EDITOR.getW(level), EDITOR.getH(box)};
         this.boxes.put(c, clip);
         if (!(appear <= 0.0F)) {
            boolean over = open && !BookLayoutEditor.ENABLED && BookRenderHelper.isMouseOver(mouseX, mouseY, clip[0], clip[1], clip[2], clip[3]);
            if (over) {
               this.hovered = tab;
            }

            float ext = this.out.getOrDefault(c, 0.0F);
            ext += ((over ? 1.0F : 0.0F) - ext) * 0.35F;
            this.out.put(c, ext);
            float outward = Math.max(0.0F, appear);
            float rest = 1.0F - outward;
            int hidden = Math.round(rest * rest * rest * 34.0F);
            int shift = (Math.round(6.0F * ext) - hidden) * (right ? 1 : -1);
            BookLayoutEditor.Slot art = EDITOR.get(box + "_ART");
            int artX = clip[0] + art.x + shift;
            int artY = clip[1] + art.y;
            DragonClass dragonClass = tab.dragonClass();
            Identifier picture = dragonClass == null ? GENERIC_RIBBONS : ribbon(dragonClass);
            int v = (dragonClass == null ? Math.max(0, GENERIC_ORDER.indexOf(c)) : ClassProgress.dye(ClassProgress.completion(dragonClass))) * 22;
            int rows = dragonClass == null ? GENERIC_ORDER.size() : 6;
            int sheetH = 22 * (rows - 1) + 20;
            int cutLeft = right ? Math.min(clip[0], artX) : clip[0];
            int cutRight = right ? clip[0] + clip[2] : Math.max(clip[0] + clip[2], artX + 34);
            graphics.enableScissor(cutLeft, clip[1], cutRight, clip[1] + clip[3]);
            if (right) {
               graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, picture, artX, artY, (float) (34.0F), (float) (v), 34, 20, -34, 20, 34, sheetH);
            } else {
               graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, picture, artX, artY, (float) (0.0F), (float) (v), 34, 20, 34, 20, 34, sheetH);
            }

            BookLayoutEditor.Slot icon = EDITOR.get(box + "_ICON");
            icon(graphics, tab, clip[0] + icon.x + shift, clip[1] + icon.y, Math.min(icon.w, icon.h));
            BookDepth.drawOver(graphics, Math.round(EDITOR.getScale(level)), leftX, topY);
            if (dragonClass != null && BookNews.unread(dragonClass)) {
               BookLayoutEditor.Slot mark = EDITOR.get(box + "_NEW");
               BookNews.draw(graphics, clip[0] + mark.x + shift, clip[1] + mark.y, Math.min(mark.w, mark.h));
            }

            graphics.disableScissor();
         }
      }
   }

   public void renderTooltip(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
      if (this.hovered != null) {
         if (this.hovered.dragonClass() == null) {
            BookRenderHelper.drawPanel(graphics, font, List.of(name(this.hovered)), mouseX, mouseY, 160, 4144959);
         } else {
            float done = ClassProgress.completion(this.hovered.dragonClass());
            BookRenderHelper.drawPanel(
               graphics,
               font,
               List.of(name(this.hovered), Component.translatable("book.dominanceambitionbookofdragons.tab.complete", new Object[]{ClassProgress.percent(done)})),
               mouseX,
               mouseY,
               160,
               4144959
            );
         }
      }
   }

   public int clicked(List<BookTabs.Tab> tabs, int current, int leftX, int topY, double mouseX, double mouseY) {
      if (current == 0) {
         return -1;
      } else {
         for (BookTabs.Tab tab : tabs) {
            int[] box = this.boxes.get(tab.key());
            if (box != null && BookRenderHelper.isMouseOver(mouseX, mouseY, box[0], box[1], box[2], box[3])) {
               Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
               return tab.start();
            }
         }

         return -1;
      }
   }

   static {
      for (int k = 1; k <= 5; k++) {
         int y = -12 - 10 * (k - 1);
         EDITOR.add(level(true, k), "Right level " + k + " (across; wheel: depth)", 1077136639, 3394815, false, true, 361 + 4 * (k - 1), y, 32, 8);
         EDITOR.add(level(false, k), "Left level " + k + " (across; wheel: depth)", 1077136639, 3394815, false, true, -9 - 4 * (k - 1), y, 32, 8);
         EDITOR.counted(level(true, k), 0, 7, k);
         EDITOR.counted(level(false, k), 0, 7, k);
      }

      for (int i = 0; i < ClassProgress.ORDER.size(); i++) {
         DragonClass c = ClassProgress.ORDER.get(i);
         String name = c.name().charAt(0) + c.name().substring(1).toLowerCase(Locale.ROOT);
         int y = 26 + i * 30;
         String right = slot(c.name(), true);
         String left = slot(c.name(), false);
         EDITOR.add(right, name + " ribbon height (right)", 1090497024, 16755200, false, true, 361, y, 32, 20);
         EDITOR.add(left, name + " ribbon height (left)", 1090497024, 16755200, false, true, -9, y, 32, 20);
         EDITOR.addChild(right + "_ART", right, name + " ribbon (right)", 3381759, false, -8, 0, 34, 20);
         EDITOR.addChild(left + "_ART", left, name + " ribbon (left)", 3381759, false, 6, 0, 34, 20);
         EDITOR.addChild(right + "_ICON", right, name + " icon (right)", 16724940, true, 0, 2, 16, 16);
         EDITOR.addChild(left + "_ICON", left, name + " icon (left)", 16724940, true, 16, 2, 16, 16);
         EDITOR.addChild(right + "_NEW", right, name + " new mark (right)", 16724736, true, 12, 0, 8, 8);
         EDITOR.addChild(left + "_NEW", left, name + " new mark (left)", 16724736, true, 12, 0, 8, 8);
      }

      String[] chapters = new String[]{"MANUAL", "ALBUM", "TRACKED"};
      String[] names = new String[]{"Manual", "My Dragons", "Tracked Dragons"};

      for (int i = 0; i < chapters.length; i++) {
         String right = "TAB_" + chapters[i] + "_R";
         String left = "TAB_" + chapters[i] + "_L";
         EDITOR.add(right, names[i] + " ribbon height (right)", 1090497024, 16755200, false, true, 361, 168 + 21 * i, 32, 20);
         EDITOR.add(left, names[i] + " ribbon height (left)", 1090497024, 16755200, false, true, -9, 178 + 21 * i, 32, 20);
         EDITOR.addChild(right + "_ART", right, names[i] + " ribbon (right)", 3381759, false, -8, 0, 34, 20);
         EDITOR.addChild(left + "_ART", left, names[i] + " ribbon (left)", 3381759, false, 6, 0, 34, 20);
         EDITOR.addChild(right + "_ICON", right, names[i] + " icon (right)", 16724940, true, 0, 2, 16, 16);
         EDITOR.addChild(left + "_ICON", left, names[i] + " icon (left)", 16724940, true, 16, 2, 16, 16);
      }

      BookLayoutStore.attach("tabs", EDITOR);
      ON_RIGHT = new HashMap<>();
      GENERIC_RIBBONS = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/pagemarker_generic.png");
      GENERIC_ORDER = List.of("MANUAL", "ALBUM", "TRACKED");
      PAINTBALL = new ItemStack((ItemLike)ModItems.PAINTBALL.get());
      ALBUM_ICON = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/own_dragons.png");
      MANUAL_ICON = Identifier.fromNamespaceAndPath("minecraft", "textures/item/saddle.png");
   }

   public record Tab(String key, @Nullable DragonClass dragonClass, int start) {
      public static BookTabs.Tab of(DragonClass dragonClass, int start) {
         return new BookTabs.Tab(dragonClass.name(), dragonClass, start);
      }
   }
}
