package com.wildminds.liveengine.anim.core.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.source.RigSource;
import com.wildminds.liveengine.anim.core.molang.Molang;
import com.wildminds.liveengine.anim.core.molang.Node;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigHelper;
import com.wildminds.liveengine.anim.core.rig.RigSocket;

final class RigCompiler {
   private RigCompiler() {
   }

   static RigSource resolve(RigSource source, Function<String, RigSource> bases, CompileReport report) {
      if (source.base() != null && !source.base().isEmpty()) {
         RigSource base = bases.apply(source.base());
         if (base == null) {
            report.error("the base rig " + source.base() + " is not there");
            return source;
         } else {
            base = resolve(base, bases, report);
            Map<String, RigCompiler.Mutable> bones = new LinkedHashMap<>();

            for (RigSource.BoneSource b : base.bones()) {
               bones.put(b.name(), new RigCompiler.Mutable(b));
            }

            Set<String> removed = new HashSet<>();

            for (RigSource.Removal removal : source.removed()) {
               RigCompiler.Mutable gone = bones.get(removal.bone());
               if (gone == null) {
                  report.error("removes " + removal.bone() + ", not a bone of the base");
               } else if (removal.collapse()) {
                  collapse(bones, gone);
                  bones.remove(gone.name);
                  removed.add(gone.name);
               } else {
                  for (String name : subtree(bones, gone.name)) {
                     bones.remove(name);
                     removed.add(name);
                  }
               }
            }

            for (RigSource.BoneSource b : source.bones()) {
               RigCompiler.Mutable present = bones.get(b.name());
               if (removed.contains(b.name())) {
                  report.error("moves " + b.name() + ", a bone it removes");
               } else if (present != null) {
                  if (b.parent() != null && !b.parent().equals(present.parent)) {
                     report.warn("a species keeps " + b.name() + " under " + present.parent + ": a base bone keeps its parent");
                  }

                  present.pivot = (double[])b.pivot().clone();
                  present.rotation = (double[])b.rotation().clone();
               } else if (b.parent() != null && !bones.containsKey(b.parent())) {
                  report.error("the added bone " + b.name() + " hangs from " + b.parent() + ", which the rig does not have");
               } else {
                  bones.put(b.name(), new RigCompiler.Mutable(b));
               }
            }

            List<RigSource.HelperSource> helpers = new ArrayList<>();

            for (RigSource.HelperSource h : concat(base.helpers(), source.helpers())) {
               if (!bones.containsKey(h.bone())) {
                  report.error("a helper on " + h.bone() + ", a bone the species removes");
               } else {
                  helpers.add(h);
               }
            }

            Map<String, RigSource.SocketSource> byName = new LinkedHashMap<>();

            for (RigSource.SocketSource s : concat(base.sockets(), source.sockets())) {
               byName.put(s.name(), s);
            }

            List<RigSource.SocketSource> sockets = new ArrayList<>();

            for (RigSource.SocketSource s : byName.values()) {
               if (!bones.containsKey(s.bone())) {
                  report.error("the socket " + s.name() + " on " + s.bone() + ", a bone the species removes");
               } else {
                  sockets.add(s);
               }
            }

            Map<String, ClipSource> clips = new LinkedHashMap<>();
            Set<String> own = new HashSet<>();

            for (ClipSource c : source.clips()) {
               own.add(c.name());
            }

            for (ClipSource c : base.clips()) {
               if (!own.contains(c.name())) {
                  List<ClipSource.TrackSource> kept = new ArrayList<>();

                  for (ClipSource.TrackSource t : c.tracks()) {
                     if (removed.contains(t.bone())) {
                        report.dropped(c.name(), t.bone());
                     } else {
                        kept.add(t);
                     }
                  }

                  clips.put(c.name(), new ClipSource(c.name(), c.length(), c.loop(), List.copyOf(kept), c.sounds()));
               }
            }

            for (ClipSource cx : source.clips()) {
               clips.put(cx.name(), cx);
            }

            List<RigSource.BoneSource> out = new ArrayList<>();

            for (RigCompiler.Mutable m : bones.values()) {
               out.add(m.freeze());
            }

            return new RigSource(source.id(), null, out, List.of(), helpers, sockets, List.copyOf(clips.values()));
         }
      } else {
         return source;
      }
   }

   private static <T> List<T> concat(List<T> a, List<T> b) {
      List<T> out = new ArrayList<>(a);
      out.addAll(b);
      return out;
   }

   private static List<String> subtree(Map<String, RigCompiler.Mutable> bones, String root) {
      List<String> out = new ArrayList<>();
      out.add(root);

      for (int i = 0; i < out.size(); i++) {
         for (RigCompiler.Mutable m : bones.values()) {
            if (out.get(i).equals(m.parent)) {
               out.add(m.name);
            }
         }
      }

      return out;
   }

   private static void collapse(Map<String, RigCompiler.Mutable> bones, RigCompiler.Mutable gone) {
      Vector3f pc = drawnPivot(gone.pivot);
      Matrix3f rc = drawnTurn(gone.rotation);
      List<RigCompiler.Mutable> children = new ArrayList<>();

      for (RigCompiler.Mutable m : bones.values()) {
         if (gone.name.equals(m.parent)) {
            children.add(m);
         }
      }

      for (RigCompiler.Mutable child : children) {
         Vector3f pk = drawnPivot(child.pivot);
         Vector3f moved = rc.transform(new Vector3f(pk).sub(pc)).add(pc);
         Vector3f shift = new Vector3f(moved).sub(pk);
         Matrix3f turn = new Matrix3f(rc).mul(drawnTurn(child.rotation));
         Vector3f euler = turn.getEulerAnglesZYX(new Vector3f());
         child.rotation = new double[]{-Math.toDegrees(euler.x), -Math.toDegrees(euler.y), Math.toDegrees(euler.z)};

         for (String name : subtree(bones, child.name)) {
            RigCompiler.Mutable mx = bones.get(name);
            mx.pivot = new double[]{mx.pivot[0] - shift.x, mx.pivot[1] + shift.y, mx.pivot[2] + shift.z};
         }

         child.parent = gone.parent;
      }
   }

   private static Vector3f drawnPivot(double[] pivot) {
      return new Vector3f((float)(-pivot[0]), (float)pivot[1], (float)pivot[2]);
   }

   private static Matrix3f drawnTurn(double[] rotation) {
      return new Matrix3f().rotationZYX((float)Math.toRadians(rotation[2]), (float)Math.toRadians(-rotation[1]), (float)Math.toRadians(-rotation[0]));
   }

   static Rig build(RigSource rig, CompileReport report) {
      Map<String, RigSource.BoneSource> written = new LinkedHashMap<>();

      for (RigSource.BoneSource b : rig.bones()) {
         if (written.containsKey(b.name())) {
            report.error("bone " + b.name() + " is named twice");
         } else {
            written.put(b.name(), b);
         }
      }

      Map<String, List<String>> children = new HashMap<>();
      List<String> roots = new ArrayList<>();

      for (RigSource.BoneSource bx : written.values()) {
         if (bx.parent() == null || bx.parent().isBlank()) {
            roots.add(bx.name());
         } else if (!written.containsKey(bx.parent())) {
            report.warn("bone " + bx.name() + " names a missing parent " + bx.parent() + "; it is a root");
            roots.add(bx.name());
         } else {
            children.computeIfAbsent(bx.parent(), p -> new ArrayList<>()).add(bx.name());
         }
      }

      List<String> order = new ArrayList<>();
      List<Integer> parents = new ArrayList<>();

      for (String root : roots) {
         walk(root, -1, children, order, parents);
      }

      Set<String> reached = new HashSet<>(order);

      for (String name : written.keySet()) {
         if (!reached.contains(name)) {
            report.error("bone " + name + " hangs in a loop of parents");
         }
      }

      Map<String, Integer> index = new HashMap<>();

      for (int i = 0; i < order.size(); i++) {
         index.put(order.get(i), i);
      }

      List<RigBone> bones = new ArrayList<>(order.size());

      for (int i = 0; i < order.size(); i++) {
         RigSource.BoneSource bxx = written.get(order.get(i));
         int[] kids = children.getOrDefault(bxx.name(), List.of()).stream().mapToInt(index::get).toArray();
         double[] pivot = bxx.pivot();
         double[] rotation = bxx.rotation();
         bones.add(
            new RigBone(
               i,
               bxx.name(),
               parents.get(i),
               (float)(-pivot[0]),
               (float)pivot[1],
               (float)pivot[2],
               (float)Math.toRadians(-rotation[0]),
               (float)Math.toRadians(-rotation[1]),
               (float)Math.toRadians(rotation[2]),
               List.of(),
               kids,
               bxx.handle()
            )
         );
      }

      List<RigHelper> helpers = new ArrayList<>();

      for (RigSource.HelperSource h : rig.helpers()) {
         Integer bone = index.get(h.bone());
         if (bone == null) {
            report.error("a helper on " + h.bone() + ", not a bone of the rig");
         } else {
            if (bones.get(bone).parent() < 0) {
               report.warn("a helper on the root bone " + h.bone() + " turns from nothing");
            }

            if (h.kind() != 0) {
               report.error("a helper of kind " + h.kind() + " on " + h.bone());
            }

            helpers.add(new RigHelper(bone, h.kind(), h.factor()));
         }
      }

      List<RigSocket> sockets = new ArrayList<>();

      for (RigSource.SocketSource s : rig.sockets()) {
         Integer bone = index.get(s.bone());
         if (bone == null) {
            report.error("the socket " + s.name() + " on " + s.bone() + ", not a bone of the rig");
         } else {
            Quaternionf q = new Quaternionf()
               .rotationZYX((float)Math.toRadians(s.rotation()[2]), (float)Math.toRadians(-s.rotation()[1]), (float)Math.toRadians(-s.rotation()[0]));
            sockets.add(
               new RigSocket(
                  s.name(), Names.hash(s.name()), bone, (float)(-s.position()[0]), (float)s.position()[1], (float)s.position()[2], q.x, q.y, q.z, q.w
               )
            );
         }
      }

      report.count("bones", bones.size());
      report.count("helpers", helpers.size());
      report.count("sockets", sockets.size());
      return Rig.of(rig.id(), 0, 0, bones, List.of(), helpers, sockets, 0L);
   }

   private static void walk(String name, int parent, Map<String, List<String>> children, List<String> order, List<Integer> parents) {
      int self = order.size();
      order.add(name);
      parents.add(parent);

      for (String child : children.getOrDefault(name, List.of())) {
         walk(child, self, children, order, parents);
      }
   }

   static List<ClipSource> bind(List<ClipSource> clips, Rig rig, CompileReport report) {
      List<ClipSource> out = new ArrayList<>();
      int tracks = 0;

      for (ClipSource clip : clips) {
         List<ClipSource.TrackSource> kept = new ArrayList<>();

         for (ClipSource.TrackSource track : clip.tracks()) {
            if (rig.indexOf(track.bone()) < 0) {
               report.warn("clip " + clip.name() + " keys " + track.bone() + ", not a bone of the rig: the track is left out");
            } else {
               check(clip, track.rotation(), report);
               check(clip, track.position(), report);
               check(clip, track.scale(), report);
               kept.add(track);
            }
         }

         tracks += kept.size();
         out.add(new ClipSource(clip.name(), clip.length(), clip.loop(), List.copyOf(kept), clip.sounds()));
      }

      report.count("clips", out.size());
      report.count("tracks", tracks);
      return out;
   }

   private static void check(ClipSource clip, List<ClipSource.Key> keys, CompileReport report) {
      for (ClipSource.Key key : keys) {
         for (Node node : new Node[]{key.x(), key.y(), key.z()}) {
            if (!(node instanceof Node.Num)) {
               try {
                  Molang.compile(node);
               } catch (RuntimeException var10) {
                  report.error("clip " + clip.name() + ": an expression that does not bind: " + var10.getMessage());
               }
            }
         }
      }
   }

   private static final class Mutable {
      final String name;
      String parent;
      double[] pivot;
      double[] rotation;
      final boolean handle;

      Mutable(RigSource.BoneSource b) {
         this.name = b.name();
         this.parent = b.parent();
         this.pivot = (double[])b.pivot().clone();
         this.rotation = (double[])b.rotation().clone();
         this.handle = b.handle();
      }

      RigSource.BoneSource freeze() {
         return new RigSource.BoneSource(this.name, this.parent, this.pivot, this.rotation, this.handle);
      }
   }
}
