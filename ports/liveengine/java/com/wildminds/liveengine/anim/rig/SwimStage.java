package com.wildminds.liveengine.anim.rig;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Track;
import com.wildminds.liveengine.anim.core.limb.Ease;
import com.wildminds.liveengine.anim.core.limb.LimbDef;
import com.wildminds.liveengine.anim.core.math.GameMath;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.RigWrite;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class SwimStage {
   private static final double FADE_TICKS = 8.0;
   private static final double SMOOTH_TICKS = 6.0;
   private static final double MAX_STEP_TICKS = 4.0;
   private static final double SURFACE_DEPTH = 1.5;
   private static final double FLOAT_TICKS = 5.0;
   private static final int FLOAT_REACH = 4;
   private static final double NUDGE_MOVE = 1.0;
   private static final double NUDGE_TURN = 0.02;
   private static final double FULL_TURN = 2.0;
   private static final String STANCE = "swim_stance";
   private static final String STANCE_UNDER = "swim_stance_under";
   private static final BoneAxis[] ROT = new BoneAxis[]{BoneAxis.ROT_X, BoneAxis.ROT_Y, BoneAxis.ROT_Z};

   private SwimStage() {
   }

   public static void solve(SwimStage.Body body, SwimStage.Stroke s, SwimSpec swim, SwimStage.Frame frame) {
      double now = body.tick() + frame.partialTick();
      double dt = Double.isNaN(s.time) ? 0.0 : GameMath.clamp(now - s.time, 0.0, 4.0);
      s.time = now;
      s.weight = approach(s.weight, body.aquatic() ? 1.0 : 0.0, dt / 8.0);
      if (s.weight <= 0.0) {
         giveBack(frame, swim, s);
      } else {
         double ease = Ease.lag(dt, 6.0);
         s.speed = s.speed + (body.speedShare() - s.speed) * ease;
         s.turn = s.turn + (body.turn() - s.turn) * ease;
         double under = body.under();
         s.surface = s.surface + (1.0 - smoothstep(0.0, 1.5, under) - s.surface) * ease;
         double share = Math.max(0.0, s.speed);
         double rateShare = Math.min(1.0, share);
         s.phase = (s.phase + 360.0 * GameMath.lerp(rateShare, swim.rate()[0], swim.rate()[1]) * dt / 20.0) % 360.0;
         double amplitude = GameMath.lerp(Math.min(share, 1.5), swim.amplitude()[0], swim.amplitude()[1]);
         SwimSpec.Legs legs = swim.legs();
         double splay = 1.0 - smoothstep(0.0, legs.paddle(), share);
         double legWaves = amplitude * (1.0 - smoothstep(legs.tuck()[0], legs.tuck()[1], share));
         SwimSpec.Wings wings = swim.wings();
         double open = wings.open() * (1.0 - smoothstep(0.0, wings.fold(), share));
         double inside = wings.turn() * Math.min(1.0, Math.abs(s.turn) / 2.0);
         double leftOpen = GameMath.clamp(open + (s.turn < 0.0 ? inside : 0.0), 0.0, 1.0);
         double rightOpen = GameMath.clamp(open + (s.turn > 0.0 ? inside : 0.0), 0.0, 1.0);
         stances(body, s);
         SwimStage.Laid laid = laid(frame, body, swim, s);
         SwimStage.Regime r = new SwimStage.Regime(amplitude, legWaves, splay, leftOpen, rightOpen);
         Set<String> posed = new HashSet<>();

         for (String bone : laid.top().keySet()) {
            if (posed.add(bone)) {
               pose(frame, swim, laid, s, r, bone);
            }
         }

         for (String bonex : laid.deep().keySet()) {
            if (posed.add(bonex)) {
               pose(frame, swim, laid, s, r, bonex);
            }
         }

         for (String bonexx : s.top.keySet()) {
            if (posed.add(bonexx)) {
               pose(frame, swim, laid, s, r, bonexx);
            }
         }

         for (String bonexxx : s.deep.keySet()) {
            if (posed.add(bonexxx)) {
               pose(frame, swim, laid, s, r, bonexxx);
            }
         }

         if (!swim.floats().isEmpty()) {
            floats(frame, body, swim.floats(), s, dt, leftOpen, rightOpen);
         }
      }
   }

   private static SwimStage.Laid laid(SwimStage.Frame frame, SwimStage.Body body, SwimSpec swim, SwimStage.Stroke s) {
      if (s.laid != null && s.laidModel == frame.skeleton() && s.laidSpec == frame.spec() && s.laidTop == s.topClip && s.laidDeep == s.deepClip) {
         return s.laid;
      } else {
         Set<String> moved = new HashSet<>(s.top.keySet());
         moved.addAll(s.deep.keySet());
         Map<String, String> limbs = new LinkedHashMap<>();

         for (LimbDef limb : body.limbs()) {
            limbs.put(limb.name(), limb.root());
         }

         Map<String, String> parent = parents(frame.skeleton());
         Map<String, double[]> pivot = new HashMap<>();

         for (String name : parent.keySet()) {
            Bone b = frame.skeleton().getBoneOrNull(name);
            if (b != null) {
               pivot.put(name, new double[]{b.getPivotX(), b.getPivotY(), b.getPivotZ()});
            }
         }

         SwimRoles.Shape shape = new SwimRoles.Shape(parent, moved, frame.chains(), frame.prefixes(), limbs, swim.roleRoots(), swim.still(), pivot);
         Map<String, SwimRoles.Place> places = SwimRoles.places(shape);
         Map<String, SwimSpec.Track> top = new LinkedHashMap<>(SwimRoles.tracks(swim.roles(), shape, places, swim.scale()));
         Map<String, SwimSpec.Track> deep = new LinkedHashMap<>(SwimRoles.tracks(swim.underRoles(), shape, places, swim.scale()));
         top.putAll(named(frame, swim.bones()));
         deep.putAll(named(frame, swim.under()));
         top = new LinkedHashMap<>(SwimRoles.scaled(top, swim.boneScale(), frame.prefixes()));
         deep = new LinkedHashMap<>(SwimRoles.scaled(deep, swim.boneScale(), frame.prefixes()));
         Set<String> legs = new HashSet<>();
         Set<String> left = new HashSet<>();
         Set<String> right = new HashSet<>();

         for (Entry<String, SwimRoles.Place> e : places.entrySet()) {
            SwimRoles.Place p = e.getValue();
            if (p.role().equals("front_legs") || p.role().equals("hind_legs")) {
               legs.add(e.getKey());
            }

            if (p.role().equals("wings")) {
               (p.side() < 0 ? right : left).add(e.getKey());
            }
         }

         if (!swim.legs().bones().isEmpty()) {
            legs = prefixed(frame, swim.legs().bones());
         }

         if (!swim.wings().left().isEmpty() || !swim.wings().right().isEmpty()) {
            left = prefixed(frame, swim.wings().left());
            right = prefixed(frame, swim.wings().right());
         }

         s.laid = new SwimStage.Laid(Map.copyOf(top), Map.copyOf(deep), Set.copyOf(legs), Set.copyOf(left), Set.copyOf(right));
         s.laidModel = frame.skeleton();
         s.laidSpec = frame.spec();
         s.laidTop = s.topClip;
         s.laidDeep = s.deepClip;
         return s.laid;
      }
   }

   private static Map<String, SwimSpec.Track> named(SwimStage.Frame frame, Map<String, SwimSpec.Track> bones) {
      Map<String, SwimSpec.Track> out = new LinkedHashMap<>();

      for (Entry<String, SwimSpec.Track> e : bones.entrySet()) {
         for (String prefix : frame.prefixes()) {
            if (frame.skeleton().getBoneOrNull(prefix + e.getKey()) != null) {
               out.putIfAbsent(prefix + e.getKey(), e.getValue());
            }
         }
      }

      return out;
   }

   private static Set<String> prefixed(SwimStage.Frame frame, Set<String> names) {
      Set<String> out = new HashSet<>();

      for (String name : names) {
         for (String prefix : frame.prefixes()) {
            if (frame.skeleton().getBoneOrNull(prefix + name) != null) {
               out.add(prefix + name);
            }
         }
      }

      return out;
   }

   private static Map<String, String> parents(Skeleton model) {
      Map<String, String> out = new LinkedHashMap<>();
      ArrayDeque<Bone> todo = new ArrayDeque<>();

      for (Bone top : model.getTopLevelBones()) {
         out.put(top.getName(), null);
         todo.push(top);
      }

      while (!todo.isEmpty()) {
         Bone b = todo.pop();

         for (Bone child : b.getChildBones()) {
            out.put(child.getName(), b.getName());
            todo.push(child);
         }
      }

      return out;
   }

   private static void pose(SwimStage.Frame frame, SwimSpec swim, SwimStage.Laid laid, SwimStage.Stroke s, SwimStage.Regime r, String bone) {
      Bone az = frame.skeleton().getBoneOrNull(bone);
      if (az != null) {
         SwimSpec.Legs legs = swim.legs();
         SwimSpec.Track top = laid.top().get(bone);
         SwimSpec.Track deep = laid.deep().get(bone);
         double[] held = s.top.get(bone);
         double[] heldDeep = s.deep.get(bone);
         double waves = laid.legs().contains(bone) ? r.legWaves() : r.amplitude();
         double toward = laid.left().contains(bone) ? r.leftOpen() : (laid.right().contains(bone) ? r.rightOpen() : 0.0);
         double[] spread = r.splay() > 0.0 ? legs.splay().get(bone) : null;
         Bone rest = az;
         double[] target = new double[]{Double.NaN, Double.NaN, Double.NaN};
         double[] weight = new double[3];

         for (int i = 0; i < 3; i++) {
            SwimSpec.Wave a = axis(top, i, true);
            SwimSpec.Wave b = axis(deep, i, true);
            if (b == null && keyed(heldDeep, i)) {
               b = a;
            }

            boolean atTop = keyed(held, i) || a != null;
            boolean atDepth = keyed(heldDeep, i) || b != null;
            if (atTop || atDepth) {
               double sign = i < 2 ? -1.0 : 1.0;
               weight[i] = s.weight;
               double turn;
               if (atTop) {
                  double degrees = a == null ? 0.0 : a.at(s.phase, waves);
                  if (spread != null) {
                     degrees += spread[i] * r.splay();
                  }

                  turn = held(held, i) + Math.toRadians(degrees) * sign;
                  if (atDepth) {
                     double below = held(heldDeep, i) + Math.toRadians(b == null ? 0.0 : b.at(s.phase, waves)) * sign;
                     turn = GameMath.lerp(s.surface, below, turn);
                  }
               } else {
                  turn = held(heldDeep, i) + Math.toRadians(b == null ? 0.0 : b.at(s.phase, waves)) * sign;
                  weight[i] *= 1.0 - s.surface;
               }

               target[i] = restRot(rest, i) + turn;
            }
         }

         if (toward > 0.0) {
            open(target, rest, toward);
         }

         for (int i = 0; i < 3; i++) {
            if (!Double.isNaN(target[i])) {
               s.blend.blend(frame.write(), bone, i, target[i], weight[i]);
            }
         }

         for (int ix = 0; ix < 3; ix++) {
            SwimSpec.Wave ax = axis(top, ix, false);
            SwimSpec.Wave bx = axis(deep, ix, false);
            if (bx == null && keyed(heldDeep, 3 + ix)) {
               bx = ax;
            }

            boolean atTop = keyed(held, 3 + ix) || ax != null;
            boolean atDepth = keyed(heldDeep, 3 + ix) || bx != null;
            if (atTop || atDepth) {
               double up = held(held, 3 + ix) + (ax == null ? 0.0 : ax.at(s.phase, waves));
               double down = held(heldDeep, 3 + ix) + (bx == null ? 0.0 : bx.at(s.phase, waves));
               double posWeight = atTop ? s.weight : s.weight * (1.0 - s.surface);
               s.blend.blend(frame.write(), bone, 3 + ix, atTop ? GameMath.lerp(s.surface, down, up) : down, posWeight);
            }
         }
      }
   }

   private static boolean keyed(double[] held, int c) {
      return held != null && !Double.isNaN(held[c]);
   }

   private static double held(double[] held, int c) {
      return keyed(held, c) ? held[c] : 0.0;
   }

   private static void stances(SwimStage.Body body, SwimStage.Stroke s) {
      if (body.clips()) {
         Clip top = body.clip("swim_stance");
         Clip deep = body.clip("swim_stance_under");
         if (top != s.topClip) {
            s.topClip = top;
            s.top = stance(top);
         }

         if (deep != s.deepClip) {
            s.deepClip = deep;
            s.deep = stance(deep);
         }
      }
   }

   private static Map<String, double[]> stance(Clip clip) {
      if (clip == null) {
         return Map.of();
      } else {
         Map<String, double[]> out = new LinkedHashMap<>();

         for (Track track : clip.tracks()) {
            double[] v = new double[6];
            Arrays.fill(v, Double.NaN);

            for (int i = 0; i < 3; i++) {
               if (track.rotates()) {
                  v[i] = track.channel(0 + i).value(0.0, null);
               }

               if (track.moves()) {
                  v[3 + i] = track.channel(3 + i).value(0.0, null);
               }
            }

            if (track.rotates() || track.moves()) {
               out.put(track.bone(), v);
            }
         }

         return out;
      }
   }

   private static void floats(
      SwimStage.Frame frame, SwimStage.Body body, List<SwimSpec.Floater> floaters, SwimStage.Stroke s, double dt, double leftOpen, double rightOpen
   ) {
      if (s.floats.length != floaters.size()) {
         s.floats = new double[floaters.size()];
         s.left = new float[floaters.size()];
         Arrays.fill(s.left, Float.NaN);
      }

      double ease = Ease.lag(dt, 5.0);
      double pixel = pixelBlocks(frame);

      for (int f = 0; f < floaters.size(); f++) {
         SwimSpec.Floater fl = floaters.get(f);
         Bone bone = frame.skeleton().getBoneOrNull(fl.bone());
         Bone point = frame.skeleton().getBoneOrNull(fl.point());
         if (bone != null && point != null) {
            BoneAxis channel = fl.move() ? BoneAxis.POS_Y : ROT[fl.axis()];
            double c = s.floats[f];
            float read = frame.write().read(fl.bone(), channel);
            float base = !Float.isNaN(s.left[f]) && read == s.left[f] ? (float)(read - c) : read;
            write(frame, fl.bone(), channel, base + c);
            double weight = s.weight * s.surface * ("left".equals(fl.wing()) ? leftOpen : ("right".equals(fl.wing()) ? rightOpen : 1.0));
            double want = 0.0;
            if (weight > 0.0) {
               Vec3 at = joint(frame, point, null, null, 0.0);
               double line = body.surface(at.x, at.y, at.z, 4);
               if (!Double.isNaN(line)) {
                  double nudge = fl.move() ? 1.0 : 0.02;
                  double slope = (joint(frame, point, bone, channel, nudge).y - at.y) / nudge;
                  if (Math.abs(slope) > 1.0E-6) {
                     double error = line - fl.depth() * pixel - at.y;
                     double limit = fl.move() ? fl.max() : Math.toRadians(fl.max());
                     want = GameMath.clamp(c + error / slope, -limit, limit) * weight;
                  }
               }
            }

            double next = c + (want - c) * ease;
            write(frame, fl.bone(), channel, base + next);
            s.floats[f] = next;
            s.left[f] = (float)(base + next);
         }
      }
   }

   private static void write(SwimStage.Frame frame, String bone, BoneAxis axis, double value) {
      frame.write().add(bone, axis, (float)(value - frame.write().read(bone, axis)));
   }

   private static Vec3 joint(SwimStage.Frame frame, Bone point, Bone nudged, BoneAxis axis, double by) {
      List<Bone> chain = BoneFk.ancestorsTopDown(point, frame.skeleton());
      Matrix4f accum = new Matrix4f();

      for (Bone b : chain) {
         if (b.getName().equals(point.getName())) {
            break;
         }

         if (nudged != null && b.getName().equals(nudged.getName())) {
            float rx = b.getRotX();
            float ry = b.getRotY();
            float rz = b.getRotZ();
            float px = b.getPosX();
            float py = b.getPosY();
            float pz = b.getPosZ();
            switch (axis) {
               case ROT_X:
                  rx += (float)by;
                  break;
               case ROT_Y:
                  ry += (float)by;
                  break;
               case ROT_Z:
                  rz += (float)by;
                  break;
               case POS_Y:
                  py += (float)by;
            }

            BoneFk.mulLocal(accum, b, rx, ry, rz, px, py, pz, accum);
         } else {
            BoneFk.mulLocal(accum, b);
         }
      }

      Vector3f local = BoneFk.offsetPoint(point);
      if (nudged != null && nudged.getName().equals(point.getName()) && axis == BoneAxis.POS_Y) {
         local.y += (float)(by / 16.0);
      }

      Vector3f w = frame.modelToWorld().transformPosition(accum.transformPosition(local));
      return new Vec3(w.x + frame.drawn().x, w.y + frame.drawn().y, w.z + frame.drawn().z);
   }

   private static double pixelBlocks(SwimStage.Frame frame) {
      Vector3f up = frame.modelToWorld().transformDirection(new Vector3f(0.0F, 1.0F, 0.0F));
      List<String> root = frame.root();
      double scale = !root.isEmpty() && frame.write().has(root.get(0)) ? Math.abs(frame.write().read(root.get(0), BoneAxis.SCALE_Y)) : 1.0;
      return up.length() * scale / 16.0;
   }

   private static void open(double[] t, Bone rest, double toward) {
      if (!Double.isNaN(t[0]) && !Double.isNaN(t[1]) && !Double.isNaN(t[2])) {
         Quaternionf q = new Quaternionf().rotationZYX((float)t[2], (float)t[1], (float)t[0]);
         q.slerp(new Quaternionf().rotationZYX(rest.restZ(), rest.restY(), rest.restX()), (float)toward);
         float[] e = BoneFk.eulerZYX(q);
         double[][] forms = new double[][]{{e[0], e[1], e[2]}, {e[0] + Math.PI, Math.PI - e[1], e[2] + Math.PI}};
         double best = Double.MAX_VALUE;
         double[] keep = null;

         for (double[] form : forms) {
            double far = 0.0;

            for (int i = 0; i < 3; i++) {
               form[i] = t[i] + GameMath.wrapDegrees(Math.toDegrees(form[i] - t[i])) * (float) (Math.PI / 180.0);
               far += Math.abs(form[i] - t[i]);
            }

            if (far < best) {
               best = far;
               keep = form;
            }
         }

         System.arraycopy(keep, 0, t, 0, 3);
      } else {
         for (int i = 0; i < 3; i++) {
            if (!Double.isNaN(t[i])) {
               t[i] = GameMath.lerp(toward, t[i], restRot(rest, i));
            }
         }
      }
   }

   private static SwimSpec.Wave axis(SwimSpec.Track track, int i, boolean rotation) {
      if (track == null) {
         return null;
      } else {
         SwimSpec.Wave[] axes = rotation ? track.rot() : track.pos();
         return axes == null ? null : axes[i];
      }
   }

   private static void giveBack(SwimStage.Frame frame, SwimSpec swim, SwimStage.Stroke s) {
      List<SwimSpec.Floater> floaters = swim.floats();

      for (int f = 0; f < s.floats.length && f < floaters.size(); f++) {
         SwimSpec.Floater fl = floaters.get(f);
         if (!Float.isNaN(s.left[f]) && s.floats[f] != 0.0 && frame.write().has(fl.bone())) {
            BoneAxis channel = fl.move() ? BoneAxis.POS_Y : ROT[fl.axis()];
            if (frame.write().read(fl.bone(), channel) == s.left[f]) {
               frame.write().add(fl.bone(), channel, (float)(-s.floats[f]));
            }
         }
      }

      Arrays.fill(s.floats, 0.0);
      Arrays.fill(s.left, Float.NaN);
      s.blend.giveBack(frame.write());
   }

   private static double restRot(Bone rest, int axis) {
      return switch (axis) {
         case 0 -> rest.restX();
         case 1 -> rest.restY();
         default -> rest.restZ();
      };
   }

   private static double approach(double value, double target, double step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }

   static double smoothstep(double from, double to, double x) {
      if (to <= from) {
         return x >= to ? 1.0 : 0.0;
      } else {
         double t = GameMath.clamp((x - from) / (to - from), 0.0, 1.0);
         return t * t * (3.0 - 2.0 * t);
      }
   }

   public interface Body {
      int tick();

      boolean aquatic();

      double speedShare();

      float turn();

      double under();

      boolean clips();

      Clip clip(String var1);

      List<LimbDef> limbs();

      double surface(double var1, double var3, double var5, int var7);
   }

   public record Frame(
      Skeleton skeleton,
      RigWrite write,
      Map<String, List<String>> chains,
      List<String> prefixes,
      List<String> root,
      Matrix4f modelToWorld,
      Vec3 drawn,
      Object spec,
      float partialTick
   ) {
   }

   private record Laid(Map<String, SwimSpec.Track> top, Map<String, SwimSpec.Track> deep, Set<String> legs, Set<String> left, Set<String> right) {
   }

   private record Regime(double amplitude, double legWaves, double splay, double leftOpen, double rightOpen) {
   }

   public static final class Stroke {
      double phase;
      double time = Double.NaN;
      double weight;
      double speed;
      double turn;
      double surface = 1.0;
      double[] floats = new double[0];
      float[] left = new float[0];
      final BlendMemory blend = new BlendMemory();
      Clip topClip;
      Clip deepClip;
      Map<String, double[]> top = Map.of();
      Map<String, double[]> deep = Map.of();
      SwimStage.Laid laid;
      Skeleton laidModel;
      Object laidSpec;
      Clip laidTop;
      Clip laidDeep;
   }
}
