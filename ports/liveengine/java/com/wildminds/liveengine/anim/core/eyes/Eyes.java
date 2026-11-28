package com.wildminds.liveengine.anim.core.eyes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.math.LookFrame;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class Eyes {
   public static final int POSITION_KEYED = 1;
   public static final int SCALE_KEYED = 2;
   public static final float EDGE_OVERFLOW = 0.00375F;
   public static final double YOKE_CANT_MIN = 0.25;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final BoneAxis[] CHANNELS = new BoneAxis[]{
      BoneAxis.POS_X, BoneAxis.POS_Y, BoneAxis.POS_Z, BoneAxis.SCALE_X, BoneAxis.SCALE_Y, BoneAxis.SCALE_Z
   };
   private static final Map<Rig, Eyes.Shape> SHAPES = Collections.synchronizedMap(new WeakHashMap<>());
   private static final float DART_CELL_TICKS = 8.0F;
   private static final float DART_CHANCE = 0.35F;
   private static final int DART_LOOKBACK = 16;
   private static final float DART_REST_SHARE = 0.4F;
   private static final float DART_YAW = 18.0F;
   private static final float DART_PITCH = 10.0F;
   private static final float DART_SNAP_TICKS = 2.0F;
   private static final float DART_FOCUSED = 0.25F;

   private Eyes() {
   }

   public static void solve(
      Eyes.Body body,
      Eyes.Spec spec,
      Skeleton skeleton,
      RigWrite write,
      List<String> headChain,
      List<String> prefixes,
      float partialTick,
      Map<String, float[]> memory,
      Function<Bone, List<float[]>> boxes
   ) {
      if (!spec.isEmpty()) {
         List<Eyes.Eye> eyes = shape(skeleton, spec, boxes);
         if (!eyes.isEmpty()) {
            float mood = body.mood(partialTick);
            double[] bodyLook = gaze(body, partialTick);
            double reach = Math.sin(spec.range() * (float) (Math.PI / 180.0));

            for (Eyes.Eye eye : eyes) {
               Bone pupil = skeleton.getBoneOrNull(eye.pupil);
               if (pupil != null) {
                  float[] own = ownHead(skeleton, headChain, prefixes, body, pupil, partialTick);
                  double[] look = own == null ? bodyLook : headGaze(body, partialTick, own);
                  double[] g = LookFrame.apply(LookFrame.transpose(toModel(skeleton, pupil)), look);
                  double along = g[eye.out] * eye.outSign;
                  double[] moved = new double[]{g[0], g[1], g[2]};
                  moved[eye.out] = 0.0;
                  double[] yoke = along < 0.0 ? yokedSide(headToEye(skeleton, headChain, prefixes, pupil), eye.out, eye.outSign, g) : null;
                  if (yoke != null) {
                     double back = moved[0] * yoke[0] + moved[1] * yoke[1] + moved[2] * yoke[2];
                     if (back < 0.0) {
                        for (int a = 0; a < 3; a++) {
                           moved[a] -= 2.0 * back * yoke[a];
                        }
                     }
                  } else if (along < 0.0) {
                     double across = Math.sqrt(moved[0] * moved[0] + moved[1] * moved[1] + moved[2] * moved[2]);
                     if (across > 1.0E-6) {
                        for (int a = 0; a < 3; a++) {
                           moved[a] /= across;
                        }
                     }
                  }

                  int keyed = body.keyed(eye.pupil);
                  float[] shift = new float[3];
                  float[] scale = new float[]{1.0F, 1.0F, 1.0F};
                  if ((keyed & 2) == 0) {
                     scale[eye.width] = toward(mood, spec.narrow()[0], spec.wide()[0]);
                     scale[eye.length] = toward(mood, spec.narrow()[1], spec.wide()[1]);
                  }

                  for (int axis = 0; axis < 3; axis++) {
                     if (axis != eye.out) {
                        float opening = Math.max(0.0F, Math.min(-eye.lo[axis], eye.hi[axis]));
                        if (eye.half[axis] > 0.0F) {
                           scale[axis] = Math.min(scale[axis], Math.max(opening, eye.half[axis]) / eye.half[axis]);
                        }

                        float room = Math.max(0.0F, opening - eye.half[axis] * scale[axis]) + 0.00375F;
                        float gaze = (float)clamp(moved[axis] / reach, -1.0, 1.0) * spec.travel();
                        shift[axis] = clamp(gaze, -1.0F, 1.0F) * room;
                     }

                     shift[axis] += eye.middle[axis] * (1.0F - scale[axis]);
                  }

                  if ((keyed & 1) != 0) {
                     shift = new float[3];
                  }

                  float[] mem = memory.computeIfAbsent(eye.pupil, p -> unset());
                  write(write, eye.pupil, mem, 0, -shift[0] * 16.0F, false);
                  write(write, eye.pupil, mem, 1, shift[1] * 16.0F, false);
                  write(write, eye.pupil, mem, 2, shift[2] * 16.0F, false);

                  for (int axis = 0; axis < 3; axis++) {
                     write(write, eye.pupil, mem, 3 + axis, scale[axis], true);
                  }
               }
            }
         }
      }
   }

   private static float[] unset() {
      float[] mem = new float[12];
      Arrays.fill(mem, 0, 6, Float.NaN);
      return mem;
   }

   private static void write(RigWrite write, String bone, float[] mem, int c, float share, boolean scale) {
      BoneAxis axis = CHANNELS[c];
      float cur = write.read(bone, axis);
      boolean ours = !Float.isNaN(mem[c]) && cur == mem[c];
      float base = !ours ? cur : (scale ? cur / mem[6 + c] : cur - mem[6 + c]);
      float value = scale ? base * share : base + share;
      write.set(bone, axis, value);
      mem[c] = write.read(bone, axis);
      mem[6 + c] = share;
   }

   public static float toward(float mood, float narrow, float wide) {
      return mood < 0.0F ? lerp(-mood, 1.0F, narrow) : lerp(mood, 1.0F, wide);
   }

   private static double[] gaze(Eyes.Body body, float partialTick) {
      float[] look = body.look(partialTick);
      float darting = body.focused() ? 0.25F : 1.0F;
      float[] dart = dart(body.id(), body.ticks(partialTick));
      return direction(look[0] + dart[0] * darting, look[1] + dart[1] * darting);
   }

   private static float[] ownHead(Skeleton skeleton, List<String> head, List<String> prefixes, Eyes.Body body, Bone pupil, float partialTick) {
      if (head.isEmpty()) {
         return null;
      } else {
         for (Bone bone : BoneFk.ancestorsTopDown(pupil, skeleton)) {
            for (String prefix : prefixes) {
               if (bone.getName().equals(prefix + head.get(0))) {
                  return body.headLook(prefix, partialTick);
               }
            }
         }

         return null;
      }
   }

   private static double[] headToEye(Skeleton skeleton, List<String> head, List<String> prefixes, Bone pupil) {
      List<Bone> chain = BoneFk.ancestorsTopDown(pupil, skeleton);
      int start = 0;

      for (int i = chain.size() - 2; i >= 0 && start == 0 && !head.isEmpty(); i--) {
         for (String prefix : prefixes) {
            if (chain.get(i).getName().equals(prefix + head.get(0))) {
               start = i + 1;
            }
         }
      }

      double[] product = LookFrame.IDENTITY;

      for (int i = start; i < chain.size() - 1; i++) {
         Bone b = chain.get(i);
         product = LookFrame.mul(product, LookFrame.of(b.getRotX(), b.getRotY(), b.getRotZ()));
      }

      return LookFrame.transpose(product);
   }

   public static double[] yokedSide(double[] headToEye, int out, float outSign, double[] g) {
      double[] up = LookFrame.apply(headToEye, new double[]{0.0, 1.0, 0.0});
      double[] front = LookFrame.apply(headToEye, new double[]{0.0, 0.0, -1.0});
      double[] across = LookFrame.apply(headToEye, new double[]{1.0, 0.0, 0.0});
      double[] n = new double[3];
      n[out] = outSign;
      if (dot(n, across) * dot(g, across) >= 0.0) {
         return null;
      } else {
         double[] t = new double[]{up[1] * n[2] - up[2] * n[1], up[2] * n[0] - up[0] * n[2], up[0] * n[1] - up[1] * n[0]};
         double length = Math.sqrt(dot(t, t));
         if (length < 1.0E-6) {
            return null;
         } else {
            double ahead = dot(t, front) / length;
            if (Math.abs(ahead) < 0.25) {
               return null;
            } else {
               double s = Math.signum(ahead) / length;
               return new double[]{t[0] * s, t[1] * s, t[2] * s};
            }
         }
      }
   }

   private static double dot(double[] a, double[] b) {
      return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
   }

   private static double[] headGaze(Eyes.Body body, float partialTick, float[] angles) {
      float[] dart = dart(body.id(), body.ticks(partialTick));
      return direction(angles[0] + dart[0], angles[1] + dart[1]);
   }

   public static double[] direction(float yaw, float pitch) {
      double r = yaw * (float) (Math.PI / 180.0);
      double p = pitch * (float) (Math.PI / 180.0);
      return new double[]{Math.sin(r) * Math.cos(p), -Math.sin(p), -Math.cos(r) * Math.cos(p)};
   }

   public static float[] dart(int id, float ticks) {
      int cell = floor(ticks / 8.0F);
      int at = fixationAt(id, cell);
      int before = fixationAt(id, at - 1);
      float[] now = fixation(id, at);
      float[] was = fixation(id, before);
      float snap = clamp((ticks - at * 8.0F) / 2.0F, 0.0F, 1.0F);
      return new float[]{lerp(snap, was[0], now[0]), lerp(snap, was[1], now[1])};
   }

   private static int fixationAt(int id, int cell) {
      for (int back = 0; back < 16; back++) {
         if (unit(id, cell - back, 0) < 0.35F) {
            return cell - back;
         }
      }

      return cell - 16;
   }

   private static float[] fixation(int id, int cell) {
      return unit(id, cell, 1) < 0.4F
         ? new float[]{0.0F, 0.0F}
         : new float[]{(unit(id, cell, 2) * 2.0F - 1.0F) * 18.0F, (unit(id, cell, 3) * 2.0F - 1.0F) * 10.0F};
   }

   private static float unit(int id, int cell, int salt) {
      long h = id * -7046029254386353131L + cell * -4417276706812531889L + salt * 1609587929392839161L;
      h = (h ^ h >>> 33) * -49064778989728563L;
      h = (h ^ h >>> 33) * -4265267296055464877L;
      h ^= h >>> 33;
      return (float)(h >>> 40) / 1.6777216E7F;
   }

   private static double[] toModel(Skeleton skeleton, Bone pupil) {
      List<Bone> chain = BoneFk.ancestorsTopDown(pupil, skeleton);
      double[] product = LookFrame.IDENTITY;

      for (int i = 0; i < chain.size() - 1; i++) {
         Bone b = chain.get(i);
         product = LookFrame.mul(product, LookFrame.of(b.getRotX(), b.getRotY(), b.getRotZ()));
      }

      return product;
   }

   private static List<Eyes.Eye> shape(Skeleton skeleton, Eyes.Spec spec, Function<Bone, List<float[]>> boxes) {
      Eyes.Shape known = SHAPES.get(skeleton.rig());
      if (known != null && known.spec == spec) {
         return known.eyes;
      } else {
         List<Eyes.Eye> eyes = new ArrayList<>();

         for (String name : spec.pupils()) {
            Bone pupil = skeleton.getBoneOrNull(name);
            Eyes.Eye eye = pupil == null ? null : measure(pupil, boxes);
            if (eye != null) {
               eyes.add(eye);
            }
         }

         SHAPES.put(skeleton.rig(), new Eyes.Shape(spec, List.copyOf(eyes)));
         return eyes;
      }
   }

   private static Eyes.Eye measure(Bone pupil, Function<Bone, List<float[]>> boxes) {
      Bone parent = pupil.getParent();
      List<float[]> cubes = parent == null ? List.of() : boxes.apply(parent);
      List<float[]> own = boxes.apply(pupil);
      if (!cubes.isEmpty() && !own.isEmpty()) {
         float[] dot = union(own);
         float[] ball = union(cubes);
         int out = 0;
         float outSign = 1.0F;
         float best = -Float.MAX_VALUE;

         for (int axis = 0; axis < 3; axis++) {
            float above = dot[3 + axis] - ball[3 + axis];
            float below = ball[axis] - dot[axis];
            if (above > best) {
               best = above;
               out = axis;
               outSign = 1.0F;
            }

            if (below > best) {
               best = below;
               out = axis;
               outSign = -1.0F;
            }
         }

         float[] centre = new float[3];
         float[] half = new float[3];

         for (int axis = 0; axis < 3; axis++) {
            centre[axis] = (dot[axis] + dot[3 + axis]) / 2.0F;
            half[axis] = (dot[3 + axis] - dot[axis]) / 2.0F;
         }

         int a = (out + 1) % 3;
         int b = (out + 2) % 3;
         int width;
         if (Math.abs(half[a] - half[b]) < 1.0E-4F) {
            width = a == 1 ? b : a;
         } else {
            width = half[a] < half[b] ? a : b;
         }

         int length = width == a ? b : a;
         float[] lo = new float[3];
         float[] hi = new float[3];
         opening(cubes, ball, centre, half, a, b, lo, hi);
         opening(cubes, ball, centre, half, b, a, lo, hi);
         float[] middle = new float[]{centre[0] - pupil.getPivotX() / 16.0F, centre[1] - pupil.getPivotY() / 16.0F, centre[2] - pupil.getPivotZ() / 16.0F};
         return new Eyes.Eye(pupil.getName(), out, outSign, width, length, half, lo, hi, middle);
      } else {
         return null;
      }
   }

   public static void opening(List<float[]> cubes, float[] ball, float[] centre, float[] half, int axis, int across, float[] lo, float[] hi) {
      float c = centre[axis];
      float low = -Float.MAX_VALUE;
      float high = Float.MAX_VALUE;
      boolean on = false;
      boolean any = false;
      float onLow = Float.MAX_VALUE;
      float onHigh = -Float.MAX_VALUE;

      for (float[] box : cubes) {
         if (!(centre[across] < box[across]) && !(centre[across] > box[3 + across])) {
            any = true;
            if (c >= box[axis] && c <= box[3 + axis]) {
               on = true;
               onLow = Math.min(onLow, box[axis]);
               onHigh = Math.max(onHigh, box[3 + axis]);
            } else if (box[3 + axis] < c) {
               low = Math.max(low, box[3 + axis]);
            } else {
               high = Math.min(high, box[axis]);
            }
         }
      }

      if (on) {
         low = onLow;
         high = onHigh;
      } else if (!any) {
         low = ball[axis];
         high = ball[3 + axis];
      }

      lo[axis] = (low == -Float.MAX_VALUE ? c - half[axis] : low) - c;
      hi[axis] = (high == Float.MAX_VALUE ? c + half[axis] : high) - c;
   }

   private static float[] union(List<float[]> boxes) {
      float[] u = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

      for (float[] box : boxes) {
         for (int i = 0; i < 3; i++) {
            u[i] = Math.min(u[i], box[i]);
            u[3 + i] = Math.max(u[3 + i], box[3 + i]);
         }
      }

      return u;
   }

   private static float lerp(float delta, float start, float end) {
      return start + delta * (end - start);
   }

   private static double clamp(double value, double min, double max) {
      return value < min ? min : Math.min(value, max);
   }

   private static float clamp(float value, float min, float max) {
      return value < min ? min : Math.min(value, max);
   }

   private static int floor(float value) {
      int i = (int)value;
      return value < i ? i - 1 : i;
   }

   public interface Body {
      int id();

      float ticks(float var1);

      float mood(float var1);

      float[] look(float var1);

      boolean focused();

      float[] headLook(String var1, float var2);

      int keyed(String var1);
   }

   record Eye(String pupil, int out, float outSign, int width, int length, float[] half, float[] lo, float[] hi, float[] middle) {
   }

   private record Shape(Eyes.Spec spec, List<Eyes.Eye> eyes) {
   }

   public record Spec(List<String> pupils, float range, float travel, float[] narrow, float[] wide) {
      public static final Eyes.Spec EMPTY = new Eyes.Spec(List.of(), 30.0F, 1.0F, new float[]{1.0F, 1.0F}, new float[]{1.0F, 1.0F});

      public boolean isEmpty() {
         return this.pupils.isEmpty();
      }

      public static Eyes.Spec parse(JsonObject json) {
         if (json == null) {
            return EMPTY;
         } else {
            List<String> pupils = new ArrayList<>();
            if (json.has("pupils") && json.get("pupils").isJsonArray()) {
               for (JsonElement e : json.getAsJsonArray("pupils")) {
                  pupils.add(e.getAsString());
               }
            }

            return new Eyes.Spec(
               List.copyOf(pupils),
               number(json, "range", 30.0F),
               number(json, "travel", 1.0F),
               pair(json, "narrow", 0.3F, 1.0F),
               pair(json, "wide", 2.0F, 1.15F)
            );
         }
      }

      private static float number(JsonObject json, String key, float fallback) {
         return json.has(key) ? json.get(key).getAsFloat() : fallback;
      }

      private static float[] pair(JsonObject json, String key, float width, float length) {
         if (json.has(key) && json.get(key).isJsonArray()) {
            JsonArray a = json.getAsJsonArray(key);
            return new float[]{a.get(0).getAsFloat(), a.size() > 1 ? a.get(1).getAsFloat() : length};
         } else {
            return new float[]{width, length};
         }
      }
   }
}
