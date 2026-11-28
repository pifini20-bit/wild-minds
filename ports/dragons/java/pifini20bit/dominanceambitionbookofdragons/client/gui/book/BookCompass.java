package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class BookCompass {
   public static final int SIZE = 26;
   private static final Identifier BACKING = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/compassbacking.png"
   );
   private static final int NEEDLE_CELL = 2;
   private static final String[] POINTS = new String[]{"north", "north_east", "east", "south_east", "south", "south_west", "west", "north_west"};

   private BookCompass() {
   }

   public static void draw(GuiGraphicsExtractor graphics, int x, int y, int size, @Nullable Vec3 at, float partialTick, int ink, int faded) {
      BookRenderHelper.renderOverlayTexture(graphics, BACKING, x, y, 26, 26);
      drawNeedle(graphics, x, y, size, at, partialTick, ink, faded);
   }

   public static void drawNeedle(GuiGraphicsExtractor graphics, int x, int y, int size, @Nullable Vec3 at, float partialTick, int ink, int faded) {
      Minecraft mc = Minecraft.getInstance();
      if (at != null && mc.player != null) {
         Vec3 me = mc.player.getPosition(partialTick);
         float toward = (float)(Mth.atan2(-(at.x() - me.x), at.z() - me.z) * 180.0F / (float)Math.PI);
         float turn = Mth.wrapDegrees(toward - mc.player.getViewYRot(partialTick));
         needle(graphics, x + size / 2, y + size / 2, size / 2 - 3, turn, ink, faded);
      }
   }

   @Nullable
   public static String distance(Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      } else {
         double dx = at.x() - mc.player.getX();
         double dz = at.z() - mc.player.getZ();
         double d = Math.sqrt(dx * dx + dz * dz);
         return d < 24.0 ? "close" : (d < 128.0 ? "near" : (d < 512.0 ? "far" : "very_far"));
      }
   }

   @Nullable
   public static String point(Vec3 at) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      } else {
         double bearing = Math.toDegrees(Math.atan2(at.x() - mc.player.getX(), -(at.z() - mc.player.getZ())));
         return POINTS[Math.floorMod(Math.round(bearing / 45.0), 8)];
      }
   }

   private static void needle(GuiGraphicsExtractor graphics, int cx, int cy, int r, float turn, int ink, int faded) {
      double a = Math.toRadians(-turn);
      double cos = Math.cos(a);
      double sin = Math.sin(a);

      for (int gy = -r; gy <= r; gy += 2) {
         for (int gx = -r; gx <= r; gx += 2) {
            double px = gx + 1.0;
            double py = gy + 1.0;
            double lx = px * cos - py * sin;
            double ly = px * sin + py * cos;
            int colour = needleAt(lx, ly, r, ink, faded);
            if (colour != 0) {
               graphics.fill(cx + gx, cy + gy, cx + gx + 2, cy + gy + 2, colour);
            }
         }
      }
   }

   private static int needleAt(double x, double y, int r, int ink, int faded) {
      double head = r * 0.45;
      if (y <= -r + head && y >= -r) {
         double half = (y + r) / head * 3.0;
         return Math.abs(x) <= half ? 0xFF000000 | ink : 0;
      } else if (Math.abs(x) > 1.0) {
         return 0;
      } else if (y < 0.0 && y > -r) {
         return 0xFF000000 | ink;
      } else {
         return y >= 0.0 && y <= r - 2 ? 0xFF000000 | faded : 0;
      }
   }
}
