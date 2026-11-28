package com.wildminds.liveengine.anim.core.model;

import org.joml.Matrix4fc;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.membrane.MembraneSeams;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigSocket;

public final class ModelMath {
   public static final int MEMBRANE_U = 3;
   public static final int MEMBRANE_V = 2;
   public static final float EDGE_EXTENSION = 0.09375F;

   private ModelMath() {
   }

   public static Vector3f corner(Model model, int corner, Matrix4fc[] rows, Vector3f out) {
      return rows[model.follow(corner)].transformPosition(model.pointX(corner), model.pointY(corner), model.pointZ(corner), out);
   }

   public static void face(Model model, int cube, int face, Matrix4fc[] rows, Vector3f[] out) {
      for (int k = 0; k < 4; k++) {
         corner(model, model.faceCorner(cube, face, k), rows, out[k]);
      }
   }

   public static void membraneCorners(Model model, int cube, Matrix4fc[] rows, Vector3f[] out) {
      for (int k = 0; k < 4; k++) {
         corner(model, model.cubeCorner(cube, k), rows, out[k]);
      }

      int p = model.profileOf(cube);
      if (p >= 0 && model.profiles()[p].edgeExtension()) {
         extend(out[0], out[1]);
         extend(out[3], out[2]);
      }
   }

   private static void extend(Vector3f corner, Vector3f neighbour) {
      float dx = corner.x - neighbour.x;
      float dy = corner.y - neighbour.y;
      float dz = corner.z - neighbour.z;
      float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(length * length <= 1.0E-9F)) {
         float k = 0.09375F / length;
         corner.add(dx * k, dy * k, dz * k);
      }
   }

   public static Vector3f point(Rig rig, Matrix4fc[] rows, int ref, Vector3f out) {
      RigSocket socket = rig.socketOf(ref);
      if (socket != null) {
         return rows[socket.bone()].transformPosition(socket.positionX() / 16.0F, socket.positionY() / 16.0F, socket.positionZ() / 16.0F, out);
      } else {
         RigBone b = rig.bone(ref);
         return rows[ref].transformPosition(b.pivotX() / 16.0F, b.pivotY() / 16.0F, b.pivotZ() / 16.0F, out);
      }
   }

   public static String pointName(Rig rig, int ref) {
      RigSocket socket = rig.socketOf(ref);
      return socket != null ? socket.name() : rig.bone(ref).name();
   }

   public static Vector3f dorsal(Model.Profile profile, Matrix4fc[] rows, Vector3f p1, Vector3f p2, Vector3f p4, Vector3f out) {
      if (profile.anchor() >= 0) {
         rows[profile.anchor()].transformDirection(profile.dorsalX(), profile.dorsalY(), profile.dorsalZ(), out);
         if (out.lengthSquared() > 1.0E-9F) {
            return out.normalize();
         }
      }

      out.set(p2).sub(p1);
      float ax = out.x;
      float ay = out.y;
      float az = out.z;
      float bx = p4.x - p1.x;
      float by = p4.y - p1.y;
      float bz = p4.z - p1.z;
      out.set(ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx);
      return out.lengthSquared() > 1.0E-9F ? out.normalize() : out.set(0.0F, 1.0F, 0.0F);
   }

   public static Vector3f membranePoint(Model.Profile profile, Vector3f[] corners, Vector3f dorsal, float height, float lift, float u, float v, Vector3f out) {
      Vector3f p1 = corners[0];
      Vector3f p2 = corners[1];
      Vector3f p3 = corners[2];
      Vector3f p4 = corners[3];
      float w00 = (1.0F - u) * (1.0F - v);
      float w10 = u * (1.0F - v);
      float w11 = u * v;
      float w01 = (1.0F - u) * v;
      float px = p1.x * w00 + p2.x * w10 + p3.x * w11 + p4.x * w01;
      float py = p1.y * w00 + p2.y * w10 + p3.y * w11 + p4.y * w01;
      float pz = p1.z * w00 + p2.z * w10 + p3.z * w11 + p4.z * w01;
      float uSpan = profile.uStart() + (profile.uEnd() - profile.uStart()) * u;
      float taper = (profile.creasePeak() == 1 ? uSpan : 1.0F - uSpan) * MembraneSeams.pinned(profile.pinU0(), profile.pinU1(), u);
      float shape = (1.0F - Math.abs(2.0F * v - 1.0F)) * taper;
      float d = lift - height * shape;
      return out.set(px + dorsal.x * d, py + dorsal.y * d, pz + dorsal.z * d);
   }

   public static void bounds(Model model, Matrix4fc[] rows, float[] bounds) {
      Vector3f p = new Vector3f();
      bounds[0] = bounds[1] = bounds[2] = Float.MAX_VALUE;
      bounds[3] = bounds[4] = bounds[5] = -Float.MAX_VALUE;

      for (int c = 0; c < model.corners(); c++) {
         corner(model, c, rows, p);
         bounds[0] = Math.min(bounds[0], p.x);
         bounds[1] = Math.min(bounds[1], p.y);
         bounds[2] = Math.min(bounds[2], p.z);
         bounds[3] = Math.max(bounds[3], p.x);
         bounds[4] = Math.max(bounds[4], p.y);
         bounds[5] = Math.max(bounds[5], p.z);
      }
   }
}
