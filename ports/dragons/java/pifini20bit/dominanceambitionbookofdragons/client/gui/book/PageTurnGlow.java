package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Map.Entry;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

public final class PageTurnGlow {
   private static final int W = 29;
   private static final int H = 28;
   private static final int REACH = 6;
   private static final int GLOW_W = 41;
   private static final int GLOW_H = 40;
   private static final int[] GLOW_RGB = new int[]{255, 36, 24};
   private static final long PULSE_MS = 1100L;
   private static final float TINT = 0.7F;
   private static final float TINT_G = 0.22F;
   private static final float TINT_B = 0.16F;
   private static final float EMBERS_A_SECOND = 16.0F;
   private static final float LIFE_MIN = 0.7F;
   private static final float LIFE_MAX = 1.4F;
   private static final float RISE_MIN = 10.0F;
   private static final float RISE_MAX = 24.0F;
   private static final float DRIFT = 7.0F;
   private static final float FADE_IN = 0.12F;
   private static final int EMBER_BORN = 16730652;
   private static final int EMBER_DYING = 10489866;
   private static final float GAP_SECONDS = 0.25F;
   private static final Map<Identifier, PageTurnGlow.Glow> GLOWS = new HashMap<>();
   private final List<List<PageTurnGlow.Ember>> embers = List.of(new ArrayList<>(), new ArrayList<>());
   private final float[] owed = new float[2];
   private final long[] last = new long[]{Long.MIN_VALUE, Long.MIN_VALUE};
   private final Random random = new Random();

   public static void forget() {
      for (PageTurnGlow.Glow glow : GLOWS.values()) {
         if (glow.texture() != null) {
            Minecraft.getInstance().getTextureManager().release(glow.texture());
         }
      }

      GLOWS.clear();
   }

   public void render(GuiGraphicsExtractor graphics, int x, int y, boolean isLeft, boolean hovered) {
      Identifier picture = BookRenderHelper.pageTurn(isLeft, hovered);
      PageTurnGlow.Glow glow = GLOWS.computeIfAbsent(picture, PageTurnGlow::make);
      int side = isLeft ? 0 : 1;
      long now = Util.getMillis();
      float dt = this.last[side] == Long.MIN_VALUE ? 0.0F : (float)(now - this.last[side]) / 1000.0F;
      this.last[side] = now;
      if (dt > 0.25F) {
         this.embers.get(side).clear();
         dt = 0.0F;
      }

      float wave = 0.5F + 0.5F * (float)Math.sin(now % 1100L / 1100.0 * 2.0 * Math.PI);
      float strength = 0.4F + 0.6F * wave * wave;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      if (glow.texture() != null) {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, strength);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, glow.texture(), x - 6, y - 6, (float) (0.0F), (float) (0.0F), 41, 40, 41, 40);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      RenderSystem.disableBlend();
      this.embers(graphics, this.embers.get(side), side, glow.fold(), x, y, dt);
   }

   private void embers(GuiGraphicsExtractor graphics, List<PageTurnGlow.Ember> list, int side, int[] fold, int x, int y, float dt) {
      if (fold.length > 0) {
         this.owed[side] = this.owed[side] + dt * 16.0F;

         while (this.owed[side] >= 1.0F) {
            this.owed[side]--;
            list.add(this.ember(fold));
         }
      }

      Iterator<PageTurnGlow.Ember> it = list.iterator();

      while (it.hasNext()) {
         PageTurnGlow.Ember e = it.next();
         e.age += dt;
         if (e.age >= e.life) {
            it.remove();
         } else {
            e.x = e.x + e.vx * dt;
            e.y = e.y + e.vy * dt;
            float t = e.age / e.life;
            float alpha = Math.min(1.0F, e.age / 0.12F) * (1.0F - t);
            int px = x + Math.round(e.x + (float)Math.sin(e.age * 5.0F + e.phase) * 1.2F);
            int py = y + Math.round(e.y);
            int s = e.big && t < 0.5F ? 2 : 1;
            graphics.fill(px, py, px + s, py + s, Math.round(alpha * 255.0F) << 24 | mix(16730652, 10489866, t));
         }
      }
   }

   private PageTurnGlow.Ember ember(int[] fold) {
      int at = this.random.nextInt(fold.length / 2) * 2;
      PageTurnGlow.Ember e = new PageTurnGlow.Ember();
      e.x = fold[at];
      e.y = fold[at + 1];
      e.vx = (this.random.nextFloat() * 2.0F - 1.0F) * 7.0F;
      e.vy = -(10.0F + this.random.nextFloat() * 14.0F);
      e.life = 0.7F + this.random.nextFloat() * 0.7F;
      e.phase = this.random.nextFloat() * 6.2832F;
      e.big = this.random.nextFloat() < 0.35F;
      return e;
   }

   private static int mix(int from, int to, float t) {
      int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * t);
      int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * t);
      int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
      return r << 16 | g << 8 | b;
   }

   private static PageTurnGlow.Glow make(Identifier picture) {
      Identifier id = Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "page_turn_glow_" + GLOWS.size());
      Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(picture);
      if (resource.isEmpty()) {
         return new PageTurnGlow.Glow(null, new int[0]);
      } else {
         try {
            PageTurnGlow.Glow var42;
            try (InputStream in = resource.get().open()) {
               NativeImage image = NativeImage.read(in);

               label306: {
                  PageTurnGlow.Glow var34;
                  try {
                     int[][] abgr = new int[29][28];
                     Map<Integer, Integer> tones = new HashMap<>();
                     boolean top = false;
                     boolean bottom = false;
                     boolean left = false;
                     boolean right = false;

                     for (int px = 0; px < Math.min(29, image.getWidth()); px++) {
                        for (int py = 0; py < Math.min(28, image.getHeight()); py++) {
                           int c = net.minecraft.util.ARGB.toABGR(image.getPixel(px, py));
                           if (c >>> 24 != 0) {
                              abgr[px][py] = c;
                              tones.merge(c & 16777215, 1, Integer::sum);
                              top |= py == 0;
                              bottom |= py == 27;
                              left |= px == 0;
                              right |= px == 28;
                           }
                        }
                     }

                     if (!tones.isEmpty()) {
                        float margin = luminance(Collections.max(tones.entrySet(), Entry.comparingByValue()).getKey());
                        boolean[][] lit = new boolean[29][28];

                        for (int px = 0; px < 29; px++) {
                           for (int pyx = 0; pyx < 28; pyx++) {
                              lit[px][pyx] = abgr[px][pyx] >>> 24 != 0 && luminance(abgr[px][pyx]) > margin;
                           }
                        }

                        boolean[][] flap = new boolean[29][28];
                        List<int[]> flapPixels = new ArrayList<>();

                        for (int px = 0; px < 29; px++) {
                           for (int pyx = 0; pyx < 28; pyx++) {
                              flap[px][pyx] = abgr[px][pyx] >>> 24 != 0 && touches(lit, px, pyx);
                              if (flap[px][pyx]) {
                                 flapPixels.add(new int[]{px, pyx});
                              }
                           }
                        }

                        NativeImage out = new NativeImage(41, 40, true);
                        List<Integer> fold = new ArrayList<>();

                        for (int gx = 0; gx < 41; gx++) {
                           for (int gy = 0; gy < 40; gy++) {
                              out.setPixelABGR(gx, gy, 0);
                              int px = gx - 6;
                              int pyxx = gy - 6;
                              boolean inside = px >= 0 && pyxx >= 0 && px < 29 && pyxx < 28;
                              if (inside && flap[px][pyxx]) {
                                 int c = abgr[px][pyxx];
                                 int g = Math.round((c >> 8 & 0xFF) * 0.22F);
                                 int b = Math.round((c >> 16 & 0xFF) * 0.16F);
                                 out.setPixelABGR(gx, gy, Math.round(178.5F) << 24 | b << 16 | g << 8 | c & 0xFF);
                              } else if ((px >= 0 || !left) && (px < 29 || !right) && (pyxx >= 0 || !top) && (pyxx < 28 || !bottom)) {
                                 double near = Double.MAX_VALUE;

                                 for (int[] s : flapPixels) {
                                    near = Math.min(near, (double)((s[0] - px) * (s[0] - px) + (s[1] - pyxx) * (s[1] - pyxx)));
                                 }

                                 double d = Math.sqrt(near);
                                 if (!(d > 6.0)) {
                                    if (inside && abgr[px][pyxx] >>> 24 == 0 && d < 1.5) {
                                       fold.add(px);
                                       fold.add(pyxx);
                                    }

                                    double t = Math.min(1.0, 1.0 - (d - 1.0) / 6.0);
                                    int alpha = (int)Math.round(t * t * 235.0);
                                    out.setPixelABGR(gx, gy, alpha << 24 | GLOW_RGB[2] << 16 | GLOW_RGB[1] << 8 | GLOW_RGB[0]);
                                 }
                              }
                           }
                        }

                        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "liveengine", out));
                        var42 = new PageTurnGlow.Glow(id, fold.stream().mapToInt(Integer::intValue).toArray());
                        break label306;
                     }

                     var34 = new PageTurnGlow.Glow(null, new int[0]);
                  } catch (Throwable var31) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var30) {
                           var31.addSuppressed(var30);
                        }
                     }

                     throw var31;
                  }

                  if (image != null) {
                     image.close();
                  }

                  return var34;
               }

               if (image != null) {
                  image.close();
               }
            }

            return var42;
         } catch (IOException var33) {
            return new PageTurnGlow.Glow(null, new int[0]);
         }
      }
   }

   private static float luminance(int abgr) {
      return 0.299F * (abgr & 0xFF) + 0.587F * (abgr >> 8 & 0xFF) + 0.114F * (abgr >> 16 & 0xFF);
   }

   private static boolean touches(boolean[][] set, int x, int y) {
      for (int dx = -1; dx <= 1; dx++) {
         for (int dy = -1; dy <= 1; dy++) {
            int nx = x + dx;
            int ny = y + dy;
            if (nx >= 0 && ny >= 0 && nx < 29 && ny < 28 && set[nx][ny]) {
               return true;
            }
         }
      }

      return false;
   }

   private static final class Ember {
      float x;
      float y;
      float vx;
      float vy;
      float age;
      float life;
      float phase;
      boolean big;
   }

   private record Glow(Identifier texture, int[] fold) {
   }
}
