package com.wildminds.liveengine.compat.v26;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class VertsImpl {
   private VertsImpl() {
   }

   public static void posColor(VertexConsumer c, Matrix4f m, float x, float y, float z, float r, float g, float b, float a) {
      c.addVertex(m, x, y, z).setColor(r, g, b, a);
   }

   public static void line(VertexConsumer c, Pose p, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
      float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
      float len = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (len < 1.0E-6F) {
         dx = 0.0F; dy = 1.0F; dz = 0.0F;
      } else {
         dx /= len; dy /= len; dz /= len;
      }
      c.addVertex(p, x1, y1, z1).setColor(r, g, b, a).setNormal(p, dx, dy, dz).setLineWidth(1.0F);
      c.addVertex(p, x2, y2, z2).setColor(r, g, b, a).setNormal(p, dx, dy, dz).setLineWidth(1.0F);
   }

   public static void posTexColor(VertexConsumer c, Matrix4f m, float x, float y, float z, float u, float v, float r, float g, float b, float a) {
      c.addVertex(m, x, y, z).setUv(u, v).setColor(r, g, b, a);
   }

   public static void posColorNormal(VertexConsumer c, Pose p, float x, float y, float z, float r, float g, float b, float a, float nx, float ny, float nz) {
      c.addVertex(p, x, y, z).setColor(r, g, b, a).setNormal(p, nx, ny, nz);
   }

   public static void particle(VertexConsumer c, float x, float y, float z, float u, float v, float r, float g, float b, float a, int lightU, int lightV) {
      c.addVertex(x, y, z).setUv(u, v).setColor(r, g, b, a).setUv2(lightU, lightV);
   }

   public static void entity(
      VertexConsumer c,
      Matrix4f m,
      Matrix3f n,
      float x,
      float y,
      float z,
      float r,
      float g,
      float b,
      float a,
      float u,
      float v,
      int overlayU,
      int overlayV,
      int lightU,
      int lightV,
      float nx,
      float ny,
      float nz
   ) {
      org.joml.Vector3f nn = n.transform(new org.joml.Vector3f(nx, ny, nz)).normalize();
      c.addVertex(m, x, y, z).setColor(r, g, b, a).setUv(u, v).setUv1(overlayU, overlayV).setUv2(lightU, lightV).setNormal(nn.x, nn.y, nn.z);
   }

   public static void entity(
      VertexConsumer c,
      Matrix4f m,
      Matrix3f n,
      float x,
      float y,
      float z,
      float r,
      float g,
      float b,
      float a,
      float u,
      float v,
      int overlay,
      int light,
      float nx,
      float ny,
      float nz
   ) {
      org.joml.Vector3f nn = n.transform(new org.joml.Vector3f(nx, ny, nz)).normalize();
      c.addVertex(m, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(nn.x, nn.y, nn.z);
   }

   public static void entity(
      VertexConsumer c, float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlay, int light, float nx, float ny, float nz
   ) {
      c.addVertex(x, y, z, net.minecraft.util.ARGB.colorFromFloat(a, r, g, b), u, v, overlay, light, nx, ny, nz);
   }
}
