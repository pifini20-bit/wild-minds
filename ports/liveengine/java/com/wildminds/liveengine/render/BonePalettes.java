package com.wildminds.liveengine.render;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.model.Helpers;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.rig.BoneMatrices;
import com.wildminds.liveengine.util.PerfClock;

public final class BonePalettes {
   public static final PerfClock.Section CLOCK = PerfClock.client("rig.fk");
   private static final Map<Integer, BonePalettes.State> STATES = new ConcurrentHashMap<>();

   private BonePalettes() {
   }

   public static BonePalettes.Frame frame(int entityId) {
      BonePalettes.State state = STATES.get(entityId);
      if (state != null && state.layout != null && state.frame == PerfClock.frameId()) {
         if (state.normalsFrame != state.frame) {
            if (state.normals.length != state.palette.length) {
               state.normals = state.layout.newNormals();
            }

            state.layout.computeNormals(state.normals);
            state.normalsFrame = state.frame;
         }

         return new BonePalettes.Frame(state.layout, state.palette, state.normals, state.helpers, state.helperNormals);
      } else {
         return null;
      }
   }

   public static void update(int entityId, Skeleton model, Matrix4f modelToWorld) {
      if (model != null) {
         int frame = PerfClock.frameId();
         BonePalettes.State state = STATES.computeIfAbsent(entityId, id -> new BonePalettes.State());
         if (state.forModel != model) {
            state.forModel = model;
            state.layout = BoneMatrices.of(model);
            state.palette = state.layout.newPalette();
            int helpers = model.rig().helpers().size();
            state.helpers = new Matrix4f[helpers];
            state.helperNormals = new Matrix3f[helpers];

            for (int h = 0; h < helpers; h++) {
               state.helpers[h] = new Matrix4f();
               state.helperNormals[h] = new Matrix3f();
            }

            state.byIndex = new Matrix4f[state.palette.length];
            state.frame = Integer.MIN_VALUE;
         }

         state.toWorld.set(modelToWorld);
         if (state.frame != frame) {
            long t0 = CLOCK.start();

            try {
               state.layout.compute(state.palette);
               if (state.helpers.length > 0) {
                  helpers(state, model);
               }

               state.frame = frame;
            } finally {
               CLOCK.end(t0);
            }
         }
      }
   }

   private static void helpers(BonePalettes.State state, Skeleton model) {
      for (int i = 0; i < state.palette.length; i++) {
         state.byIndex[state.layout.bone(i).index()] = state.palette[i];
      }

      Helpers.compute(model.rig(), model.pose(), state.byIndex, state.helpers);

      for (int h = 0; h < state.helpers.length; h++) {
         state.helpers[h].normal(state.helperNormals[h]);
      }
   }

   public static Vec3 worldPosition(int entityId, String boneName, Vec3 body) {
      Vec3 offset = localOffset(entityId, boneName);
      return offset == null ? null : offset.add(body);
   }

   public static Vec3 localOffset(int entityId, String boneName) {
      return localOffset(entityId, boneName, null);
   }

   public static Vec3 localOffset(int entityId, String boneName, @Nullable Vector3f pivot) {
      BonePalettes.State state = STATES.get(entityId);
      if (state != null && state.layout != null && state.frame != Integer.MIN_VALUE) {
         int i = state.layout.indexOf(boneName);
         if (i < 0) {
            return null;
         } else {
            Bone bone = state.layout.bone(i);
            Vector3f local = pivot != null
               ? new Vector3f(pivot.x() / 16.0F, pivot.y() / 16.0F, pivot.z() / 16.0F)
               : new Vector3f(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
            Vector3f model = state.palette[i].transformPosition(local);
            Vector3f world = state.toWorld.transformPosition(model);
            return new Vec3(world.x(), world.y(), world.z());
         }
      } else {
         return null;
      }
   }

   public static Matrix4f worldMatrix(int entityId, String boneName) {
      BonePalettes.State state = STATES.get(entityId);
      if (state != null && state.layout != null && state.frame != Integer.MIN_VALUE) {
         int i = state.layout.indexOf(boneName);
         return i < 0 ? null : new Matrix4f(state.toWorld).mul(state.palette[i]);
      } else {
         return null;
      }
   }

   @Nullable
   public static Matrix4f modelToWorld(int entityId) {
      BonePalettes.State state = STATES.get(entityId);
      return state != null && state.layout != null && state.frame != Integer.MIN_VALUE ? new Matrix4f(state.toWorld) : null;
   }

   public static boolean ready(int entityId) {
      BonePalettes.State state = STATES.get(entityId);
      return state != null && state.frame != Integer.MIN_VALUE;
   }

   public static void forget(int entityId) {
      STATES.remove(entityId);
   }

   public static void clear() {
      STATES.clear();
   }

   public static int tracked() {
      return STATES.size();
   }

   public record Frame(BoneMatrices layout, Matrix4f[] pose, Matrix3f[] normals, Matrix4f[] helpers, Matrix3f[] helperNormals) {
   }

   private static final class State {
      Skeleton forModel;
      BoneMatrices layout;
      Matrix4f[] palette = new Matrix4f[0];
      Matrix3f[] normals = new Matrix3f[0];
      Matrix4f[] helpers = new Matrix4f[0];
      Matrix3f[] helperNormals = new Matrix3f[0];
      Matrix4f[] byIndex = new Matrix4f[0];
      int frame = Integer.MIN_VALUE;
      int normalsFrame = Integer.MIN_VALUE;
      Matrix4f toWorld = new Matrix4f();
   }
}
