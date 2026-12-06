package com.wildminds.client;

import com.wildminds.net.Net;
import com.wildminds.villager.Mood;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The bubbles over creatures' heads, and the villagers' status tags, drawn on the screen where their heads are (the
 * world's camera of this frame, projected), smaller further off, hidden behind walls:
 * <ul>
 * <li>speech: a white bubble, its words typed out as they are said, the speaker's name on a tab above it;</li>
 * <li>a shout: a yellow bubble edged in red, bold, shaking as it comes;</li>
 * <li>a thought: a grey bubble, italic, little rounds rising to it;</li>
 * <li>an emote (an animal's mark): a small round bubble popping up, the mark in its colour.</li>
 * </ul>
 * A villager looked at shows its name and trade, its mood (coloured) and what it is doing.
 */
public final class Bubbles {
   static final int WRAP = 150;
   private static final Map<Integer, Bubble> BUBBLES = new HashMap<>();
   private static final Map<Integer, Net.Entry> STATUS = new HashMap<>();
   private static long clock;
   private static @Nullable Vec3 camPos;
   private static final Matrix4f VIEW_PROJ = new Matrix4f();

   /** One bubble: what, what kind, when it came, for how long. */
   record Bubble(byte kind, String text, long born, int ticks, int tint) {
   }

   private Bubbles() {
   }

   static void said(Net.Say say) {
      if (!ClientConfig.get.bubbles || say.kind() == Net.EMOTE && !ClientConfig.get.emotes) {
         return;
      }

      BUBBLES.put(say.entityId(), new Bubble(say.kind(), say.text().getString(), clock, Math.max(20, say.ticks()), say.tint()));
   }

   static void status(Net.Status status) {
      STATUS.clear();
      for (Net.Entry e : status.entries()) {
         STATUS.put(e.entityId(), e);
      }
   }

   static void clear() {
      BUBBLES.clear();
      STATUS.clear();
   }

   static void tick() {
      clock++;
      BUBBLES.values().removeIf(b -> clock - b.born > b.ticks);
   }

   /** This frame's camera (the world drawn): where it is, and how it projects. */
   static void camera(CameraRenderState camera) {
      camPos = camera.pos;
      VIEW_PROJ.set(camera.projectionMatrix).mul(camera.viewRotationMatrix);
   }

   /** Tests: what {@code entityId} is saying now, if anything. */
   public static @Nullable String sayingOf(int entityId) {
      Bubble b = BUBBLES.get(entityId);
      return b == null ? null : b.text;
   }

   // ---- drawing

   static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      // (with the HUD hidden, F1, the game does not draw this at all)
      if (mc.level == null || camPos == null) {
         return;
      }

      float partial = delta.getGameTimeDeltaPartialTick(false);
      Entity looked = lookedAt(mc, partial);
      String tags = ClientConfig.get.statusTags;
      // the far first, so the near are drawn over them
      List<Entity> who = new ArrayList<>();
      for (int id : BUBBLES.keySet()) {
         Entity e = mc.level.getEntity(id);
         if (e != null) {
            who.add(e);
         }
      }

      for (int id : STATUS.keySet()) {
         Entity e = mc.level.getEntity(id);
         if (e != null && !who.contains(e) && ("near".equals(tags) && e.distanceTo(mc.getCameraEntity()) < 6.0F || "look".equals(tags) && e == looked)) {
            who.add(e);
         }
      }

      Vec3 cam = camPos;
      // the near first: they keep their places; the further are lifted clear of them (a line down to their speaker)
      who.sort((a, b) -> Double.compare(a.position().distanceToSqr(cam), b.position().distanceToSqr(cam)));
      List<Placed> placed = new ArrayList<>();
      for (Entity e : who) {
         boolean tagged = e == looked || "near".equals(tags) && e.distanceTo(mc.getCameraEntity()) < 6.0F;
         Placed p = place(g, mc, e, partial, tagged);
         if (p == null) {
            continue;
         }

         for (int tries = 0; tries < 8; tries++) {
            boolean clear = true;
            for (Placed q : placed) {
               if (p.overlaps(q)) {
                  p.lift += (p.bottom() - q.top()) + 2.0F;
                  clear = false;
               }
            }

            if (clear) {
               break;
            }
         }

         placed.add(p);
      }

      // drawn far to near, so the near are on top
      for (int i = placed.size() - 1; i >= 0; i--) {
         draw(g, mc, placed.get(i), partial);
      }
   }

   /** Where one creature's bubble and tag go on the screen: its head, its size, how far it is lifted. */
   static final class Placed {
      final Entity e;
      final float sx;
      final float sy;
      final float scale;
      final boolean tagged;
      final float width;
      final float height;
      float lift;

      Placed(Entity e, float sx, float sy, float scale, boolean tagged, float width, float height) {
         this.e = e;
         this.sx = sx;
         this.sy = sy;
         this.scale = scale;
         this.tagged = tagged;
         this.width = width;
         this.height = height;
      }

      float top() {
         return this.sy - this.lift - this.height;
      }

      float bottom() {
         return this.sy - this.lift;
      }

      boolean overlaps(Placed o) {
         return Math.abs(this.sx - o.sx) * 2.0F < this.width + o.width && this.top() < o.bottom() && o.top() < this.bottom();
      }
   }

   private static @Nullable Placed place(GuiGraphicsExtractor g, Minecraft mc, Entity e, float partial, boolean tagged) {
      Vec3 head = e.getPosition(partial).add(0.0, e.getBbHeight() + (e.shouldShowName() ? 0.55 : 0.3), 0.0);
      double d = head.distanceTo(camPos);
      if (d > ClientConfig.get.range || d < 0.5) {
         return null;
      }

      if (!ClientConfig.get.throughWalls) {
         HitResult hit = mc.level.clip(new ClipContext(camPos, head, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.getCameraEntity()));
         if (hit.getType() != HitResult.Type.MISS && hit.getLocation().distanceTo(camPos) < d - 0.6) {
            return null;
         }
      }

      Vector4f clip = VIEW_PROJ.transform(new Vector4f((float)(head.x - camPos.x), (float)(head.y - camPos.y), (float)(head.z - camPos.z), 1.0F));
      if (clip.w <= 0.05F) {
         return null;
      }

      float sx = (clip.x / clip.w * 0.5F + 0.5F) * g.guiWidth();
      float sy = (0.5F - clip.y / clip.w * 0.5F) * g.guiHeight();
      if (sx < -200 || sx > g.guiWidth() + 200 || sy < -200 || sy > g.guiHeight() + 200) {
         return null;
      }

      float scale = (float)(Mth.clamp(3.6 / d, 0.36, 0.85) * ClientConfig.get.scale);
      Net.Entry status = STATUS.get(e.getId());
      boolean tag = tagged && status != null && e instanceof com.wildminds.folk.WildFolk;
      Bubble b = BUBBLES.get(e.getId());
      if (!tag && b == null) {
         return null;
      }

      int[] tagSize = tag ? tagSize(mc.font, status) : new int[]{0, 0};
      int[] bubbleSize = b == null ? new int[]{0, 0} : bubbleSize(mc.font, b);
      return new Placed(e, sx, sy, scale, tag, Math.max(tagSize[0], bubbleSize[0]) * scale, (tagSize[1] + bubbleSize[1]) * scale);
   }

   private static void draw(GuiGraphicsExtractor g, Minecraft mc, Placed p, float partial) {
      if (p.lift > 3.0F) {
         // a line down to whoever it belongs to
         g.fill((int)p.sx, (int)(p.sy - p.lift), (int)p.sx + 1, (int)p.sy, 0x90FFFFFF);
      }

      g.pose().pushMatrix();
      g.pose().translate(p.sx, p.sy - p.lift);
      g.pose().scale(p.scale, p.scale);
      Net.Entry status = STATUS.get(p.e.getId());
      int lift = 0;
      if (p.tagged && status != null) {
         lift = drawTag(g, mc.font, status);
      }

      Bubble b = BUBBLES.get(p.e.getId());
      if (b != null) {
         g.pose().translate(0.0F, -lift);
         drawBubble(g, mc.font, b, partial, status == null ? null : status.name());
      }

      g.pose().popMatrix();
   }

   /** A status tag's size (width, height with its gap). */
   private static int[] tagSize(Font font, Net.Entry s) {
      Mood mood = Mood.values()[Mth.clamp(s.mood(), 0, Mood.values().length - 1)];
      int top = font.width(s.name()) + font.width(" \u00B7 ") + font.width(s.job());
      int bottom = font.width(mood.label) + font.width(" \u00B7 ") + font.width(s.doing()) + 8;
      return new int[]{Math.max(top, bottom) + 8, 27};
   }

   /** A bubble's size (width, height with its tail and its name's tab). */
   private static int[] bubbleSize(Font font, Bubble b) {
      if (b.kind == Net.EMOTE) {
         return new int[]{(int)((Math.max(font.width(b.text), 5) + 6) * 1.4F), 24};
      }

      List<FormattedCharSequence> full = font.split(Component.literal(b.text).withStyle(b.kind == Net.SHOUT ? ChatFormatting.BOLD : ChatFormatting.RESET), WRAP);
      int w = 0;
      for (FormattedCharSequence l : full) {
         w = Math.max(w, font.width(l));
      }

      return new int[]{w + 10, full.size() * 10 + 7 + 5 + 10};
   }

   /** The villager (with a status) the player looks at, out to the bubbles' range: the nearest the look passes through. */
   public static @Nullable Entity lookedAt(Minecraft mc, float partial) {
      Entity viewer = mc.getCameraEntity();
      if (viewer == null) {
         return null;
      }

      Vec3 eye = viewer.getEyePosition(partial);
      Vec3 end = eye.add(viewer.getViewVector(partial).scale(ClientConfig.get.range));
      Entity best = null;
      double bestD = Double.MAX_VALUE;
      for (int id : STATUS.keySet()) {
         Entity e = mc.level.getEntity(id);
         if (e == null) {
            continue;
         }

         var hit = e.getBoundingBox().inflate(0.25).clip(eye, end);
         if (hit.isPresent() && hit.get().distanceToSqr(eye) < bestD) {
            bestD = hit.get().distanceToSqr(eye);
            best = e;
         }
      }

      return best;
   }

   /** The status tag, its bottom at the head; returns its height. */
   private static int drawTag(GuiGraphicsExtractor g, Font font, Net.Entry s) {
      Mood mood = Mood.values()[Mth.clamp(s.mood(), 0, Mood.values().length - 1)];
      Component top = Component.literal(s.name()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD).append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
         .append(s.job().copy().withStyle(ChatFormatting.GRAY));
      Component bottom = Component.literal(mood.label).withColor(mood.color).append(Component.literal(" · ").withStyle(ChatFormatting.DARK_GRAY))
         .append(s.doing().copy().withStyle(ChatFormatting.WHITE));
      int w = Math.max(font.width(top), font.width(bottom) + 8) + 8;
      int h = 24;
      int x0 = -w / 2;
      int y0 = -h;
      g.fill(x0, y0, x0 + w, y0 + h, 0xA0101014);
      g.fill(x0, y0, x0 + w, y0 + 1, 0x60FFFFFF);
      g.text(font, top, x0 + 4, y0 + 3, 0xFFFFFFFF, true);
      // the mood's dot
      g.fill(x0 + 4, y0 + 15, x0 + 9, y0 + 20, 0xFF000000 | mood.color);
      g.text(font, bottom, x0 + 12, y0 + 13, 0xFFFFFFFF, true);
      return h + 3;
   }

   /** A bubble, its tail's tip at (0, 0). */
   private static void drawBubble(GuiGraphicsExtractor g, Font font, Bubble b, float partial, @Nullable String name) {
      float age = clock - b.born + partial;
      float alpha = Mth.clamp(age / 4.0F, 0.0F, 1.0F) * Mth.clamp((b.ticks - age) / 10.0F, 0.0F, 1.0F);
      if (alpha < 0.06F) {
         return;
      }

      if (b.kind == Net.EMOTE) {
         drawEmote(g, font, b, age, alpha);
         return;
      }

      // typed out as said
      int shown = Math.min(b.text.length(), (int)(age * 2.6F) + 1);
      String text = b.text.substring(0, shown);
      Component c = switch (b.kind) {
         case Net.SHOUT -> Component.literal(text).withStyle(ChatFormatting.BOLD);
         case Net.THOUGHT -> Component.literal(text).withStyle(ChatFormatting.ITALIC);
         default -> Component.literal(text);
      };
      // laid out for the whole line, so the bubble does not grow as it types
      List<FormattedCharSequence> full = font.split(Component.literal(b.text).withStyle(b.kind == Net.SHOUT ? ChatFormatting.BOLD : ChatFormatting.RESET), WRAP);
      List<FormattedCharSequence> lines = font.split(c, WRAP);
      int w = 0;
      for (FormattedCharSequence l : full) {
         w = Math.max(w, font.width(l));
      }

      int padX = 5;
      int padY = 4;
      int bw = w + 2 * padX;
      int bh = full.size() * 10 + 2 * padY - 1;
      int tail = 5;
      int x0 = -bw / 2;
      int y0 = -tail - bh;
      if (b.kind == Net.SHOUT && age < 12.0F) {
         // shaking as it is shouted
         g.pose().translate((float)Math.sin(age * 2.7) * 1.2F, (float)Math.cos(age * 3.1) * 0.8F);
      }

      int bg;
      int edge;
      int ink;
      switch (b.kind) {
         case Net.SHOUT -> {
            bg = 0xFFF2B0;
            edge = 0xC0281C;
            ink = 0x7A1010;
         }
         case Net.THOUGHT -> {
            bg = 0xE6E9F0;
            edge = 0x8A93A6;
            ink = 0x4A5060;
         }
         default -> {
            bg = 0xFFFFFF;
            edge = 0x2E2E36;
            ink = 0x202028;
         }
      }

      int a = (int)(alpha * 240.0F) << 24;
      int ae = (int)(alpha * 255.0F) << 24;
      roundRect(g, x0, y0, x0 + bw, y0 + bh, ae | edge, a | bg);
      if (b.kind == Net.THOUGHT) {
         // little rounds rising to it
         roundRect(g, -3, -tail + 1, 2, -tail + 5, ae | edge, a | bg);
         roundRect(g, -1, -2, 2, 1, ae | edge, a | bg);
      } else {
         // the tail, down to the speaker
         for (int i = 0; i < tail; i++) {
            int half = tail - i;
            g.fill(-half - 1, y0 + bh - 1 + i, half + 1, y0 + bh + i, ae | edge);
            if (half > 1) {
               g.fill(-half, y0 + bh - 1 + i, half, y0 + bh + i, a | bg);
            }
         }
      }

      int y = y0 + padY;
      for (int i = 0; i < lines.size(); i++) {
         int lw = font.width(full.get(Math.min(i, full.size() - 1)));
         g.text(font, lines.get(i), -lw / 2, y, ae | ink, false);
         y += 10;
      }

      if (name != null && b.kind != Net.THOUGHT) {
         // the speaker's name, on a tab over the bubble's corner
         int nw = font.width(name);
         int nx = x0 + 3;
         int ny = y0 - 9;
         roundRect(g, nx - 3, ny - 1, nx + nw + 3, ny + 9, ae | edge, ae | 0x3A3A48);
         g.text(font, name, nx, ny, ae | 0xFFD866, false);
      }
   }

   /** An animal's mark: a small round bubble, popping up. */
   private static void drawEmote(GuiGraphicsExtractor g, Font font, Bubble b, float age, float alpha) {
      float pop = age < 5.0F ? 0.6F + 0.55F * (float)Math.sin(age / 5.0F * Math.PI * 0.75) : 1.0F;
      g.pose().pushMatrix();
      g.pose().translate(0.0F, -6.0F - (float)Math.sin(age * 0.25) * 1.0F);
      g.pose().scale(pop * 1.4F, pop * 1.4F);
      int ae = (int)(alpha * 255.0F) << 24;
      int tint = b.tint == 0 ? 0xFFFFFF : b.tint & 0xFFFFFF;
      int w = Math.max(font.width(b.text), 5) + 6;
      roundRect(g, -w / 2, -12, w - w / 2, 0, ae | 0x202028, (int)(alpha * 230.0F) << 24 | 0xFFFFFF);
      g.text(font, Component.literal(b.text).withStyle(ChatFormatting.BOLD), -font.width(b.text) / 2 - 1, -10, ae | tint, true);
      g.pose().popMatrix();
   }

   /** A rectangle with its corners cut (a rounded look): an edge and a fill. */
   private static void roundRect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int edge, int fill) {
      g.fill(x0 + 1, y0, x1 - 1, y1, edge);
      g.fill(x0, y0 + 1, x1, y1 - 1, edge);
      g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, fill);
      g.fill(x0 + 2, y0 + 1, x1 - 2, y0 + 2, fill);
   }
}
