package com.wildminds.client.folk;

import com.wildminds.net.Net;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * The box at the foot of the screen where the one of the Wild Folk you are talking with speaks: dark, framed, the
 * speaker's name above, the words typed out as they are said. It holds while you are near them and lingers a little
 * after the last word.
 */
public final class Dialogue {
   private static final int FILL = 0xD91B1C22;
   private static final int EDGE = 0xFF4F5361;
   private static final int NAME = 0xFFF2D58A;
   private static final int TEXT = 0xFFFFFFFF;
   private static final int WIDTH = 260;
   /** letters a tick */
   private static final float SPEED = 1.6F;
   /** how long the box stays after the line is fully out, in ticks */
   private static final int LINGER = 120;
   private static final double REACH = 12.0;

   private static int entity = -1;
   private static String name = "";
   private static @Nullable String line;
   private static int saidAt;
   private static int clock;

   private Dialogue() {
   }

   /** the folk whose menu was opened: their lines go to the box from now on */
   public static void talkingWith(int id, String who) {
      if (id != entity) {
         line = null;
      }
      entity = id;
      name = who;
   }

   /** a line someone said: the box shows it if they are the one we are talking with */
   public static void said(Net.Say say) {
      if (say.entityId() != entity || say.kind() == Net.EMOTE) {
         return;
      }
      line = say.text().getString();
      saidAt = clock;
   }

   public static void tick() {
      clock++;
      if (line == null) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      var e = mc.level == null ? null : mc.level.getEntity(entity);
      boolean done = clock - saidAt > line.length() / SPEED + LINGER;
      if (done || e == null || mc.player == null || e.distanceToSqr(mc.player) > REACH * REACH) {
         line = null;
      }
   }

   public static void clear() {
      entity = -1;
      line = null;
   }

   public static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      if (line == null) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      float age = clock - saidAt + delta.getGameTimeDeltaPartialTick(false);
      int shown = Math.min(line.length(), (int)(age * SPEED));
      int w = Math.min(WIDTH, g.guiWidth() - 20);
      // laid out for the whole line, so the box does not grow as it types
      List<FormattedCharSequence> full = font.split(Component.literal(line), w - 16);
      List<FormattedCharSequence> typed = font.split(Component.literal(line.substring(0, shown)), w - 16);
      int h = 20 + full.size() * 10;
      int x0 = (g.guiWidth() - w) / 2;
      // over the hotbar and the hearts, below the middle of the screen
      int y0 = g.guiHeight() - 64 - h;
      g.fill(x0, y0, x0 + w, y0 + h, FILL);
      g.fill(x0, y0, x0 + w, y0 + 1, EDGE);
      g.fill(x0, y0 + h - 1, x0 + w, y0 + h, EDGE);
      g.fill(x0, y0, x0 + 1, y0 + h, EDGE);
      g.fill(x0 + w - 1, y0, x0 + w, y0 + h, EDGE);
      g.text(font, Component.literal(name).withStyle(s -> s.withBold(true)), x0 + 8, y0 + 5, NAME, false);
      for (int i = 0; i < typed.size(); i++) {
         g.text(font, typed.get(i), x0 + 8, y0 + 17 + i * 10, TEXT, false);
      }
      if (shown >= line.length() && (int)(age / 8) % 2 == 0) {
         // the little mark that says they are done
         g.fill(x0 + w - 12, y0 + h - 7, x0 + w - 7, y0 + h - 5, TEXT);
      }
   }
}
