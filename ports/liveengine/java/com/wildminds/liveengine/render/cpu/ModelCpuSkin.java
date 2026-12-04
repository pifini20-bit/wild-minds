package com.wildminds.liveengine.render.cpu;

import com.mojang.blaze3d.vertex.VertexConsumer;
import javax.annotation.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.rig.BoneMatrices;
import com.wildminds.liveengine.render.BonePalettes;

/**
 * A compiled model skinned on the CPU and drawn into a vertex consumer: the engine's cube skinning shader
 * ({@code fauna_cubes_feedback.vsh}) in Java, for 26.2, where the engine's own GL skinning path (render/gpu) is not
 * ported. Plain cubes (ranges 0 and 1), subdivided cubes (range 2, a 2x2 grid each face) and membranes (range 3: a
 * wing's panel, billowed along its profile). A bone not drawn hides every face of its cubes.
 */
public final class ModelCpuSkin {
   private static final int GRID = 2;
   private static final int MEMBRANE_U = 3;
   private static final int MEMBRANE_V = 2;

   private ModelCpuSkin() {
   }

   public static void draw(Model model, BonePalettes.Frame frame, @Nullable float[] heights, Matrix4f rootPose, Matrix3f rootNormal, VertexConsumer out,
      int light, int overlay, int argb) {
      Matrix4f[] rows = rows(frame, rootPose);
      boolean[] drawn = drawMask(frame.layout());
      int poses = frame.pose().length;
      float rootScale = rootNormal.transform(new Vector3f(0.0F, 1.0F, 0.0F)).length();
      Vector3f[] c = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
      float[] tu = new float[4];
      float[] tv = new float[4];
      for (int cube = 0; cube < model.cubes(); cube++) {
         int bone = model.boneOf(cube);
         if (bone >= 0 && bone < drawn.length && !drawn[bone]) {
            continue;
         }
         int range = model.range(cube);
         if (range == 3) {
            membrane(model, cube, rows, poses, frame, heights, rootPose, rootScale, out, light, overlay, argb);
            continue;
         }
         for (int face = 0; face < 6; face++) {
            if ((model.faceMask(cube) & 1 << face) == 0) {
               continue;
            }
            if (!corner(model, rows, drawn, poses, model.faceCorner(cube, face, 0), c[0])
               || !corner(model, rows, drawn, poses, model.faceCorner(cube, face, 1), c[1])
               || !corner(model, rows, drawn, poses, model.faceCorner(cube, face, 2), c[2])
               || !corner(model, rows, drawn, poses, model.faceCorner(cube, face, 3), c[3])) {
               continue;
            }
            for (int k = 0; k < 4; k++) {
               tu[k] = model.u(cube, face, k);
               tv[k] = model.v(cube, face, k);
            }
            if (range == 2) {
               for (int cj = 0; cj < GRID; cj++) {
                  for (int ci = 0; ci < GRID; ci++) {
                     float u0 = (float) ci / GRID, u1 = (float) (ci + 1) / GRID, v0 = (float) cj / GRID, v1 = (float) (cj + 1) / GRID;
                     quad(out, bilinear(c, u0, v0), bilinear(c, u1, v0), bilinear(c, u1, v1), bilinear(c, u0, v1),
                        bi(tu, u0, v0), bi(tv, u0, v0), bi(tu, u1, v0), bi(tv, u1, v0), bi(tu, u1, v1), bi(tv, u1, v1), bi(tu, u0, v1), bi(tv, u0, v1),
                        null, light, overlay, argb);
                  }
               }
            } else {
               quad(out, c[0], c[1], c[2], c[3], tu[0], tv[0], tu[1], tv[1], tu[2], tv[2], tu[3], tv[3], null, light, overlay, argb);
            }
         }
      }
   }

   /**
    * A body's compiled model (and worn pieces) skinned with the body's pose this frame, into {@code type} (render/gpu's
    * ModelSkin.draw on the CPU); false when the body has no pose this frame or the pose is not the model's rig.
    */
   public static boolean drawBody(com.wildminds.liveengine.chassis.FaunaBase body, float partialTick, Model model, java.util.List<Model> worn,
      com.wildminds.liveengine.anim.core.rig.Rig rig, net.minecraft.client.renderer.rendertype.RenderType type, com.mojang.blaze3d.vertex.PoseStack root,
      int light, int overlay, float red, float green, float blue, float alpha, com.wildminds.liveengine.compat.client.MultiBufferSource buffers) {
      if (type == null) {
         return true;
      }
      BonePalettes.Frame frame = BonePalettes.frame(body.getId());
      if (frame == null || frame.pose().length != model.bones()) {
         return false;
      }
      Matrix4f rootPose = new Matrix4f(root.last().pose());
      Matrix3f rootNormal = new Matrix3f(root.last().normal());
      VertexConsumer out = buffers.getBuffer(type);
      int argb = net.minecraft.util.ARGB.colorFromFloat(alpha, red, green, blue);
      draw(model, frame, com.wildminds.liveengine.render.membrane.MembraneProfiles.heights(body, partialTick, model, rig, frame), rootPose, rootNormal, out, light, overlay, argb);
      for (Model piece : worn) {
         draw(piece, frame, com.wildminds.liveengine.render.membrane.MembraneProfiles.heights(body, partialTick, piece, rig, frame), rootPose, rootNormal, out, light, overlay, argb);
      }
      return true;
   }

   /** Palette rows (bones, then helpers), each with the root pose applied. */
   private static Matrix4f[] rows(BonePalettes.Frame frame, Matrix4f rootPose) {
      Matrix4f[] pose = frame.pose();
      Matrix4f[] helpers = frame.helpers();
      Matrix4f[] rows = new Matrix4f[pose.length + helpers.length];
      for (int i = 0; i < pose.length; i++) {
         rows[i] = new Matrix4f(rootPose).mul(pose[i]);
      }
      for (int i = 0; i < helpers.length; i++) {
         rows[pose.length + i] = new Matrix4f(rootPose).mul(helpers[i]);
      }
      return rows;
   }

   private static boolean corner(Model model, Matrix4f[] rows, boolean[] drawn, int poses, int corner, Vector3f into) {
      int row = model.follow(corner);
      if (row < 0 || row >= rows.length || row < poses && row < drawn.length && !drawn[row]) {
         return false;
      }
      rows[row].transformPosition(model.pointX(corner), model.pointY(corner), model.pointZ(corner), into);
      return true;
   }

   private static void membrane(Model model, int cube, Matrix4f[] rows, int poses, BonePalettes.Frame frame, @Nullable float[] heights, Matrix4f rootPose,
      float rootScale, VertexConsumer out, int light, int overlay, int argb) {
      Vector3f p1 = new Vector3f(), p2 = new Vector3f(), p3 = new Vector3f(), p4 = new Vector3f();
      boolean[] all = new boolean[0];
      if (!corner(model, rows, all, 0, model.faceCorner(cube, 4, 0), p1) || !corner(model, rows, all, 0, model.faceCorner(cube, 4, 1), p2)
         || !corner(model, rows, all, 0, model.faceCorner(cube, 4, 2), p3) || !corner(model, rows, all, 0, model.faceCorner(cube, 4, 3), p4)) {
         return;
      }
      int p = model.profileOf(cube);
      Model.Profile[] profiles = model.profiles();
      if (p < 0 || p >= profiles.length) {
         return;
      }
      Model.Profile profile = profiles[p];
      if (profile.edgeExtension()) {
         Vector3f e1 = new Vector3f(p1).sub(p2);
         if (e1.lengthSquared() > 1e-9F) p1.add(e1.normalize().mul(1.5F / 16.0F));
         Vector3f e4 = new Vector3f(p4).sub(p3);
         if (e4.lengthSquared() > 1e-9F) p4.add(e4.normalize().mul(1.5F / 16.0F));
      }
      Vector3f dorsal = new Vector3f();
      int anchor = (int) profile.anchor();
      if (anchor >= 0 && anchor < rows.length) {
         rows[anchor].transformDirection(profile.dorsalX(), profile.dorsalY(), profile.dorsalZ(), dorsal);
      }
      if (dorsal.lengthSquared() <= 1e-9F) {
         dorsal = new Vector3f(p2).sub(p1).cross(new Vector3f(p4).sub(p1));
      }
      dorsal = dorsal.lengthSquared() > 1e-9F ? dorsal.normalize() : new Vector3f(0.0F, 1.0F, 0.0F);
      float height = (heights != null && p < heights.length ? heights[p] : 0.0F) * rootScale;
      boolean peak = (int) profile.creasePeak() == 1;
      Vector3f[] corners = {p1, p2, p3, p4};
      for (int side = 0; side < 2; side++) {
         int uvFace = side == 0 ? 4 : 5;
         float[] fu = new float[4], fv = new float[4];
         for (int k = 0; k < 4; k++) {
            fu[k] = model.u(cube, uvFace, k);
            fv[k] = model.v(cube, uvFace, k);
         }
         for (int cell = 0; cell < MEMBRANE_U * MEMBRANE_V; cell++) {
            int ci = cell % MEMBRANE_U, cj = cell / MEMBRANE_U;
            Vector3f[] q = new Vector3f[4];
            float[] qu = new float[4], qv = new float[4];
            for (int k = 0; k < 4; k++) {
               int di = k == 1 || k == 2 ? 1 : 0;
               int dj = side == 0 ? (k >= 2 ? 1 : 0) : (k >= 2 ? 0 : 1);
               float u = (float) (ci + di) / MEMBRANE_U;
               float v = (float) (cj + dj) / MEMBRANE_V;
               float uSpan = profile.uStart() + (profile.uEnd() - profile.uStart()) * u;
               float taper = peak ? uSpan : 1.0F - uSpan;
               taper *= (profile.pinU0() ? u : 1.0F) * (profile.pinU1() ? 1.0F - u : 1.0F);
               float shape = (1.0F - Math.abs(2.0F * v - 1.0F)) * taper;
               q[k] = bilinear(corners, u, v).add(new Vector3f(dorsal).mul(-height * shape));
               qu[k] = bi(fu, u, v);
               qv[k] = bi(fv, u, v);
            }
            Vector3f n = side == 0 ? new Vector3f(dorsal) : new Vector3f(dorsal).negate();
            if (new Vector3f(q[2]).sub(q[0]).cross(new Vector3f(q[3]).sub(q[1])).dot(n) < 0.0F) {
               quad(out, q[0], q[3], q[2], q[1], qu[0], qv[0], qu[3], qv[3], qu[2], qv[2], qu[1], qv[1], n, light, overlay, argb);
            } else {
               quad(out, q[0], q[1], q[2], q[3], qu[0], qv[0], qu[1], qv[1], qu[2], qv[2], qu[3], qv[3], n, light, overlay, argb);
            }
         }
      }
   }

   private static void quad(VertexConsumer out, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float ua, float va, float ub, float vb, float uc, float vc, float ud,
      float vd, @Nullable Vector3f normal, int light, int overlay, int argb) {
      Vector3f n = normal != null ? normal : new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
      if (n.lengthSquared() > 0.0F) {
         n.normalize();
      } else {
         n.set(0.0F, 1.0F, 0.0F);
      }
      vertex(out, a, ua, va, n, light, overlay, argb);
      vertex(out, b, ub, vb, n, light, overlay, argb);
      vertex(out, c, uc, vc, n, light, overlay, argb);
      vertex(out, d, ud, vd, n, light, overlay, argb);
   }

   private static void vertex(VertexConsumer out, Vector3f p, float u, float v, Vector3f n, int light, int overlay, int argb) {
      out.addVertex(p.x, p.y, p.z).setColor(argb).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(n.x, n.y, n.z);
   }

   private static Vector3f bilinear(Vector3f[] c, float u, float v) {
      return new Vector3f(c[0]).mul((1 - u) * (1 - v)).add(new Vector3f(c[1]).mul(u * (1 - v))).add(new Vector3f(c[2]).mul(u * v))
         .add(new Vector3f(c[3]).mul((1 - u) * v));
   }

   private static float bi(float[] t, float u, float v) {
      return t[0] * (1 - u) * (1 - v) + t[1] * u * (1 - v) + t[2] * u * v + t[3] * (1 - u) * v;
   }

   /** Which bones are drawn: reachable (no hiding parent), not hidden, not collapsed to nothing (render/gpu's GpuSkin). */
   public static boolean[] drawMask(BoneMatrices layout) {
      int n = layout.size();
      boolean[] reachable = reachableMask(layout);
      boolean[] draw = new boolean[n];
      for (int i = 0; i < n; i++) {
         Bone bone = layout.bone(i);
         draw[i] = reachable[i] && !bone.isHidden() && !collapsed(bone);
      }
      return draw;
   }

   public static boolean[] reachableMask(BoneMatrices layout) {
      int n = layout.size();
      boolean[] reachable = new boolean[n];
      for (int i = 0; i < n; i++) {
         int p = layout.parentOf(i);
         if (p < 0) {
            reachable[i] = true;
         } else {
            Bone parent = layout.bone(p);
            reachable[i] = reachable[p] && !parent.isHidingChildren() && (parent.isHidden() || !collapsed(parent));
         }
      }
      return reachable;
   }

   private static boolean collapsed(Bone bone) {
      return bone.getScaleX() == 0.0F && bone.getScaleY() == 0.0F && bone.getScaleZ() == 0.0F;
   }
}
