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
