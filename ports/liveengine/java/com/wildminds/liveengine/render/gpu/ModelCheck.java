package com.wildminds.liveengine.render.gpu;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.ModelMath;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.BonePalettes;
import com.wildminds.liveengine.render.membrane.MembraneProfiles;

public final class ModelCheck {
   public static final float TOLERANCE = 9.765625E-4F;
   private static final Set<Integer> PENDING = ConcurrentHashMap.newKeySet();

   private ModelCheck() {
   }

   public static String request(int entityId) {
      PENDING.add(entityId);
      return "§7checking on the next frame the body is drawn";
   }

   static void run(FaunaBase body, Model model, Rig rig, BonePalettes.Frame frame, boolean[] draw, boolean[] helperDraw, float partialTick) {
      if (!PENDING.isEmpty() && PENDING.remove(body.getId())) {
         float[] heights = MembraneProfiles.heights(body, partialTick, model, rig, frame);
         float[] gpu = ModelFeedback.readBack(ModelTables.of(model), new Matrix4f(), new Matrix3f(), frame, draw, helperDraw, heights);
         String message;
         if (gpu == null) {
            message = "§cthe check needs the feedback program: " + ModelFeedback.unavailableBecause();
         } else {
            message = compare(model, MembraneProfiles.rows(frame), draw, heights, gpu);
         }

         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null) {
            player.displayClientMessage(Component.literal(message), false);
         }
      }
   }

   private static String compare(Model model, Matrix4fc[] rows, boolean[] draw, float[] heights, float[] gpu) {
      float worst = 0.0F;
      int worstCube = -1;
      int checked = 0;
      int v = 0;
      Vector3f[] quad = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
      Vector3f[] corners = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
      Vector3f dorsal = new Vector3f();

      for (int r = 0; r < 4; r++) {
         for (int c = model.rangeStart(r); c < model.rangeStart(r) + model.rangeCount(r); c++) {
            int quads = ModelTables.quadVertices(r) / 4;
            boolean shown = model.boneOf(c) < draw.length && draw[model.boneOf(c)];

            for (int q = 0; q < quads; v += 4) {
               if (shown && !collapsed(gpu, v)) {
                  for (int k = 0; k < 4; k++) {
                     point(model, rows, heights, r, c, q, k, quad[k], corners, dorsal);
                  }

                  if (r == 3) {
                     windToward(quad, q < 6 ? dorsal : dorsal.negate(new Vector3f()));
                  }

                  for (int k = 0; k < 4; k++) {
                     Vector3f expected = quad[k];
                     float dx = gpu[(v + k) * 3] - expected.x;
                     float dy = gpu[(v + k) * 3 + 1] - expected.y;
                     float dz = gpu[(v + k) * 3 + 2] - expected.z;
                     float gap = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
                     checked++;
                     if (gap > worst) {
                        worst = gap;
                        worstCube = c;
                     }
                  }
               }

               q++;
            }
         }
      }

      String verdict = worst < 9.765625E-4F ? "§apass" : "§cfail";
      return String.format(
         Locale.ROOT,
         "%s §7%d vertices: largest gap §f%.6f §7blocks (%.3f px)%s",
         verdict,
         checked,
         worst,
         worst * 16.0F,
         worstCube < 0 ? "" : " on cube " + worstCube + ", range " + model.range(worstCube)
      );
   }

   private static void windToward(Vector3f[] quad, Vector3f normal) {
      Vector3f a = quad[2].sub(quad[0], new Vector3f());
      Vector3f b = quad[3].sub(quad[1], new Vector3f());
      if (!(a.cross(b).dot(normal) >= 0.0F)) {
         Vector3f swap = quad[1];
         quad[1] = quad[3];
         quad[3] = swap;
      }
   }

   private static boolean collapsed(float[] gpu, int v) {
      for (int k = 1; k < 4; k++) {
         if (gpu[(v + k) * 3] != gpu[v * 3] || gpu[(v + k) * 3 + 1] != gpu[v * 3 + 1] || gpu[(v + k) * 3 + 2] != gpu[v * 3 + 2]) {
            return false;
         }
      }

      return true;
   }

   private static boolean point(Model model, Matrix4fc[] rows, float[] heights, int r, int c, int q, int k, Vector3f out, Vector3f[] corners, Vector3f dorsal) {
      if (r == 3) {
         int cells = 6;
         int side = q / cells;
         int cell = q % cells;
         int ci = cell % 3;
         int cj = cell / 3;
         int di = k != 1 && k != 2 ? 0 : 1;
         int dj = side == 0 ? (k >= 2 ? 1 : 0) : (k >= 2 ? 0 : 1);
         ModelMath.membraneCorners(model, c, rows, corners);
         Model.Profile profile = model.profiles()[model.profileOf(c)];
         ModelMath.dorsal(profile, rows, corners[0], corners[1], corners[3], dorsal);
         float height = heights == null ? 0.0F : heights[model.profileOf(c)];
         ModelMath.membranePoint(profile, corners, dorsal, height, 0.0F, (ci + di) / 3.0F, (cj + dj) / 2.0F, out);
         return true;
      } else if (r != 2) {
         ModelMath.corner(model, model.faceCorner(c, q, k), rows, out);
         return true;
      } else {
         int cells = 4;
         int face = q / cells;
         int cell = q % cells;
         int ci = cell % 2;
         int cj = cell / 2;
         float u = (ci + (k != 1 && k != 2 ? 0 : 1)) / 2.0F;
         float w = (cj + (k >= 2 ? 1 : 0)) / 2.0F;
         ModelMath.face(model, c, face, rows, corners);
         out.set(0.0F).fma((1.0F - u) * (1.0F - w), corners[0]).fma(u * (1.0F - w), corners[1]).fma(u * w, corners[2]).fma((1.0F - u) * w, corners[3]);
         return true;
      }
   }
}
