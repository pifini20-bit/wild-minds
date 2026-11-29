package pifini20bit.dominanceambitionbookofdragons.client.gui.hud;

import com.mojang.blaze3d.opengl.GlStateManager.DestFactor;
import com.mojang.blaze3d.opengl.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class Reticles {
   public static final List<String> SHAPES = List.of("cross", "dot", "circle", "ring_dot", "brackets", "chevron");
   private static final String FOLDER = "textures/gui/reticle";
   private static final Identifier WHITE = Identifier.tryParse("dominanceambitionbookofdragons:textures/gui/white.png");
   private static final Map<String, Identifier> TEXTURES = new HashMap<>();

   private Reticles() {
   }

   public static List<String> styles() {
      List<String> out = new ArrayList<>(SHAPES);
      Minecraft.getInstance().getResourceManager().listResources("textures/gui/reticle", path -> path.getPath().endsWith(".png")).keySet().stream().map(id -> {
         String name = id.getPath().substring("textures/gui/reticle".length() + 1, id.getPath().length() - 4);
         return id.getNamespace().equals("dominanceambitionbookofdragons") ? name : id.getNamespace() + ":" + name;
      }).sorted().forEach(out::add);
      return out;
   }

   public static void draw(GuiGraphicsExtractor g, String style, int x, int y, int size, int argb) {
      int r = Math.max(1, size / 2);
      boolean[][] mask = SHAPES.contains(style) ? mask(style, r) : null;
      if (mask != null || texture(style) != null) {
         float a = (argb >>> 24 & 0xFF) / 255.0F;
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(SourceFactor.ONE_MINUS_DST_COLOR, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ONE, DestFactor.ZERO);
         RenderSystem.setShaderColor((argb >> 16 & 0xFF) / 255.0F * a, (argb >> 8 & 0xFF) / 255.0F * a, (argb & 0xFF) / 255.0F * a, 1.0F);
         if (mask == null) {
            int half = size / 2;
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture(style), x - half, y - half, (float) (0.0F), (float) (0.0F), size, size, size, size);
         } else {
            spans(g, mask, x - r, y - r);
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.defaultBlendFunc();
      }
   }

   private static void spans(GuiGraphicsExtractor g, boolean[][] mask, int left, int top) {
      for (int row = 0; row < mask.length; row++) {
         int col = 0;

         while (col < mask[row].length) {
            if (!mask[row][col]) {
               col++;
            } else {
               int start = col;

               while (col < mask[row].length && mask[row][col]) {
                  col++;
               }

               g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, WHITE, left + start, top + row, (float) (0.0F), (float) (0.0F), col - start, 1, 1, 1, 1, 1);
            }
         }
      }
   }

   private static boolean[][] mask(String shape, int r) {
      int n = 2 * r + 1;
      boolean[][] m = new boolean[n][n];
      switch (shape) {
         case "cross":
            for (int i = 0; i < n; i++) {
               m[r][i] = true;
               m[i][r] = true;
            }
            break;
         case "dot":
            for (int dy = -1; dy <= 1; dy++) {
               for (int dx = -1; dx <= 1; dx++) {
                  set(m, r + dx, r + dy);
               }
            }
            break;
         case "circle":
            ring(m, r);
            break;
         case "ring_dot":
            ring(m, r);
            m[r][r] = true;
            break;
         case "brackets":
            int b = Math.max(2, r / 2);

            for (int i = 0; i < b; i++) {
               set(m, i, 0);
               set(m, 0, i);
               set(m, n - 1 - i, 0);
               set(m, n - 1, i);
               set(m, i, n - 1);
               set(m, 0, n - 1 - i);
               set(m, n - 1 - i, n - 1);
               set(m, n - 1, n - 1 - i);
            }
            break;
         case "chevron":
            for (int i = 0; i <= r; i++) {
               set(m, r - i, r + i);
               set(m, r + i, r + i);
            }
            break;
         default:
            return null;
      }

      return m;
   }

   private static void ring(boolean[][] m, int r) {
      int points = Math.max(12, (int)Math.ceil((Math.PI * 4) * r));

      for (int i = 0; i < points; i++) {
         double a = (Math.PI * 2) * i / points;
         set(m, r + (int)Math.round(Math.cos(a) * r), r + (int)Math.round(Math.sin(a) * r));
      }
   }

   private static void set(boolean[][] m, int x, int y) {
      if (y >= 0 && y < m.length && x >= 0 && x < m[y].length) {
         m[y][x] = true;
      }
   }

   private static Identifier texture(String style) {
      Identifier id = TEXTURES.computeIfAbsent(style, name -> {
         Identifier named = Identifier.tryParse(name.contains(":") ? name : "dominanceambitionbookofdragons:" + name);
         return named == null ? null : Identifier.tryParse(named.getNamespace() + ":textures/gui/reticle/" + named.getPath() + ".png");
      });
      return id != null && !Minecraft.getInstance().getResourceManager().getResource(id).isEmpty() ? id : null;
   }

   public static int argb(String hex, double opacity) {
      int rgb = 16777215;

      try {
         rgb = Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16) & 16777215;
      } catch (NumberFormatException var5) {
      }

      int alpha = (int)Math.round(Math.max(0.0, Math.min(1.0, opacity)) * 255.0);
      return alpha << 24 | rgb;
   }
}
