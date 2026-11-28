package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.Supplier;
import org.joml.Vector3f;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.axial.AxialSpec;
import com.wildminds.liveengine.anim.core.axial.Drives;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.BoneFk;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class AxialBranches {
   private static final double WORLD_CONE_MAX = 150.0;

   private AxialBranches() {
   }

   public static void resolve(
      AxialBody st,
      Skeleton skeleton,
      AxialSpec axial,
      Function<String, List<String>> chains,
      List<String> prefixes,
      List<String> drivePrefixes,
      Function<Bone, Vector3f> farEnd,
      Supplier<AxialHost.Blocks> blocks
   ) {
      LinkedHashMap<String, Bone> written = new LinkedHashMap<>();
      Map<String, String> sectionOf = new HashMap<>();

      for (Entry<String, AxialSpec.Section> physics : axial.chains().entrySet()) {
         for (String bone : chains.apply(physics.getKey())) {
            sectionOf.put(bone, physics.getKey());
         }

         if (headLed(physics.getValue())) {
            for (String bone : chains.apply("head")) {
               sectionOf.put(bone, physics.getKey());
            }
         }
      }

      List<Drives.Row> rows = new ArrayList<>();
      List<String> bones = new ArrayList<>();
      List<String> sections = new ArrayList<>();
      List<Boolean> eased = new ArrayList<>();

      for (AxialSpec.DriveGroup group : axial.drives()) {
         for (String bone : group.bones()) {
            AxialSpec.DriveRow row = group.rowFor(bone);
            if (row != null) {
               rows.add(new Drives.Row(row.strength(), row.decay(), row.max(), group.lead()));
               bones.add(bone);
               String section = sectionOf.getOrDefault(bone, "spine");
               sections.add(section);
               eased.add(axial.section(section).drive() != null);
            }
         }
      }

      st.drives = new Drives(rows.toArray(new Drives.Row[0]));
      st.driveBones = bones.toArray(new String[0]);
      st.driveSection = sections.toArray(new String[0]);
      st.drivenTick = Integer.MIN_VALUE;
      st.gainBefore = new double[bones.size()];
      st.gainNow = new double[bones.size()];
      st.driveEased = new boolean[eased.size()];

      for (int i = 0; i < eased.size(); i++) {
         st.driveEased[i] = eased.get(i);
      }

      List<Bone> refs = new ArrayList<>();
      List<Integer> refRows = new ArrayList<>();

      for (String prefix : drivePrefixes) {
         for (int i = 0; i < bones.size(); i++) {
            Bone at = skeleton.getBoneOrNull(prefix + bones.get(i));
            if (at != null) {
               refs.add(at);
               refRows.add(i);
               written.put(at.getName(), at);
            }
         }
      }

      st.driveRefs = refs.toArray(new Bone[0]);
      st.driveRow = refRows.stream().mapToInt(Integer::intValue).toArray();
      crab(st, skeleton, chains, prefixes, written);
      List<AxialBranch> out = new ArrayList<>();
      List<String> spine = chains.apply("spine");
      AxialSpec.Section trunk = axial.section("spine");
      if (!spine.isEmpty() && (trunk.stiffness() != null || trunk.bend() != null || trunk.cone() != null)) {
         trunk(out, written, skeleton, trunk, spine.get(0), "front", farEnd, blocks);
         if (spine.size() > 1) {
            trunk(out, written, skeleton, trunk, spine.get(spine.size() - 1), "back", farEnd, blocks);
         }
      }

      for (Entry<String, AxialSpec.Section> entry : axial.chains().entrySet()) {
         String name = entry.getKey();
         boolean headLed = headLed(entry.getValue());
         List<String> names = new ArrayList<>(chains.apply(name));
         if (headLed) {
            names.addAll(chains.apply("head"));
         }

         if (!names.isEmpty() && (names.size() >= 2 || !headLed)) {
            for (String prefix : prefixes) {
               List<String> present = new ArrayList<>(names.size());
               List<Bone> found = new ArrayList<>(names.size());

               for (String bonex : names) {
                  Bone at = skeleton.getBoneOrNull(prefix + bonex);
                  if (at != null) {
                     present.add(bonex);
                     found.add(at);
                  }
               }

               if (!found.isEmpty() && (!headLed || found.size() >= 2 && present.get(present.size() - 1).equals(names.get(names.size() - 1)))) {
                  Bone[] chainBones = found.toArray(new Bone[0]);
                  Vector3f reach = chainBones.length == 1 ? farEnd.apply(chainBones[0]) : null;
                  if (chainBones.length != 1 || reach != null) {
                     List<Bone> ancestors = BoneFk.ancestorsTopDown(chainBones[chainBones.length - 1], skeleton);
                     AxialBranch branch = new AxialBranch(
                        prefix + name, false, List.copyOf(present), chainBones, ancestors, AxialGeometry.ancestorIndex(ancestors, chainBones), blocks.get()
                     );
                     branch.tipRest = reach;
                     branch.params = params(entry.getValue(), chainBones.length);
                     branch.radiusAuthored = entry.getValue().radius() != null;
                     branch.water = water(entry.getValue(), chainBones.length);
                     double[] air = entry.getValue().air();
                     branch.air = air != null && air.length == 2 ? new AxialChain.Air(air[0], air[1]) : null;
                     if (entry.getValue().lift() != null) {
                        branch.liftSpec = entry.getValue().lift();
                     }

                     for (Bone b : chainBones) {
                        written.putIfAbsent(b.getName(), b);
                     }

                     out.add(branch);
                  }
               }
            }
         }
      }

      st.branches = out.toArray(new AxialBranch[0]);
      st.memoBones = written.values().toArray(new Bone[0]);
      st.memo = new float[st.memoBones.length][];

      for (int ix = 0; ix < st.memo.length; ix++) {
         st.memo[ix] = new float[]{Float.NaN, Float.NaN, Float.NaN, 0.0F, 0.0F, 0.0F};
      }
   }

   private static void crab(AxialBody st, Skeleton skeleton, Function<String, List<String>> chains, List<String> prefixes, Map<String, Bone> written) {
      List<String> spine = chains.apply("spine");
      List<String> neck = chains.apply("neck");
      List<String> tail = chains.apply("tail");
      Map<String, double[]> line = new HashMap<>();
      boolean bows = spine.size() > 1;

      for (int i = 0; i < spine.size(); i++) {
         line.put(spine.get(i), new double[]{1.0, bows ? 2.0 * i / (spine.size() - 1) - 1.0 : 0.0, 0.0});
      }

      for (int k = 0; k < neck.size(); k++) {
         double ramp = (neck.size() - k) / (neck.size() + 1.0);
         line.put(neck.get(k), new double[]{ramp, bows ? -ramp : 0.0, 0.0});
      }

      for (String bone : chains.apply("head")) {
         line.put(bone, new double[]{0.0, 0.0, 0.0});
      }

      for (int k = 0; k < tail.size(); k++) {
         line.put(tail.get(k), new double[]{1.0, bows ? 1.0 : 0.0, (k + 1.0) / tail.size()});
      }

      Map<String, double[]> drawn = new HashMap<>();
      List<Bone> found = new ArrayList<>();
      if (!spine.isEmpty()) {
         for (String prefix : prefixes) {
            for (Entry<String, double[]> e : line.entrySet()) {
               Bone bone = skeleton.getBoneOrNull(prefix + e.getKey());
               if (bone != null && !drawn.containsKey(bone.getName())) {
                  drawn.put(bone.getName(), e.getValue());
                  found.add(bone);
               }
            }
         }
      }

      List<Bone> bones = new ArrayList<>();
      List<double[]> shares = new ArrayList<>();

      for (Bone bone : found) {
         double[] above = new double[]{0.0, 0.0, 0.0};

         for (Bone p = bone.getParent(); p != null; p = p.getParent()) {
            double[] at = drawn.get(p.getName());
            if (at != null) {
               above = at;
               break;
            }
         }

         double[] own = drawn.get(bone.getName());
         double[] share = new double[]{own[0] - above[0], own[1] - above[1], own[2] - above[2]};
         if (!(Math.abs(share[0]) + Math.abs(share[1]) + Math.abs(share[2]) < 1.0E-6)) {
            bones.add(bone);
            shares.add(share);
            written.putIfAbsent(bone.getName(), bone);
         }
      }

      st.crabBones = bones.toArray(new Bone[0]);
      st.crabShare = shares.toArray(new double[0][]);
   }

   private static void trunk(
      List<AxialBranch> out,
      Map<String, Bone> written,
      Skeleton skeleton,
      AxialSpec.Section s,
      String boneName,
      String end,
      Function<Bone, Vector3f> farEnd,
      Supplier<AxialHost.Blocks> blocks
   ) {
      Bone bone = skeleton.getBoneOrNull(boneName);
      if (bone != null) {
         Vector3f reach = farEnd.apply(bone);
         if (reach != null) {
            Bone[] bones = new Bone[]{bone};
            List<Bone> ancestors = BoneFk.ancestorsTopDown(bone, skeleton);
            AxialBranch branch = new AxialBranch(
               "spine_" + end, true, List.of(boneName), bones, ancestors, AxialGeometry.ancestorIndex(ancestors, bones), blocks.get()
            );
            branch.tipRest = reach;
            double stiffness = AxialSpec.Section.row(s.stiffness(), 0, 1, 1.0);
            double bend = AxialSpec.Section.row(s.bend(), 0, 1, 15.0);
            double cone = AxialSpec.Section.row(s.cone(), 0, 1, 2.0 * bend);
            double radius = AxialSpec.Section.row(s.radius(), 0, 1, 0.4);
            branch.params = new AxialChain.Params(
               s.damping() == null ? 0.25 : s.damping(),
               new double[]{stiffness, stiffness},
               new double[]{bend, bend},
               new double[]{cone, cone},
               new double[]{radius, radius},
               1.0,
               s.friction() == null ? 0.9 : s.friction(),
               0.0,
               0.0,
               0.0,
               false,
               0.0,
               null,
               new double[]{AxialSpec.Section.row(s.twistStiffness(), 0, 1, 1.0)},
               new double[]{AxialSpec.Section.row(s.twist(), 0, 1, 10.0)}
            );
            branch.water = water(AxialSpec.Section.EMPTY, 1);
            written.putIfAbsent(boneName, bone);
            out.add(branch);
         }
      }
   }

   static boolean headLed(AxialSpec.Section s) {
      return s.headLed() != null && s.headLed();
   }

   static AxialChain.Params params(AxialSpec.Section s, int bones) {
      int total = bones + 1;
      double[] stiffness = new double[total];
      double[] bend = new double[total];
      double[] cone = new double[total];
      double[] radius = new double[total];
      boolean twists = s.twistStiffness() != null || s.twist() != null;
      double[] twistK = twists ? new double[total] : null;
      double[] twist = twists ? new double[total] : null;
      double[] worldCone = s.worldReach() != null ? new double[total] : null;

      for (int j = 0; j < total; j++) {
         int bone = Math.max(0, Math.min(j - 1, bones - 1));
         stiffness[j] = AxialSpec.Section.row(s.stiffness() == null ? AxialSpec.STIFFNESS : s.stiffness(), bone, bones, 0.0);
         bend[j] = AxialSpec.Section.row(s.bend() == null ? AxialSpec.BEND : s.bend(), bone, bones, 0.0);
         cone[j] = Math.max(bend[j], s.cone() == null ? 2.0 * bend[j] : AxialSpec.Section.row(s.cone(), bone, bones, 0.0));
         radius[j] = AxialSpec.Section.row(s.radius() == null ? AxialSpec.RADIUS : s.radius(), Math.min(j, bones - 1), bones, 0.0);
         if (twists) {
            twistK[j] = AxialSpec.Section.row(s.twistStiffness(), bone, bones, 1.0);
            twist[j] = AxialSpec.Section.row(s.twist(), bone, bones, 180.0);
         }

         if (worldCone != null) {
            worldCone[j] = Math.min(150.0, cone[j] * AxialSpec.Section.row(s.worldReach(), bone, bones, 1.0));
         }
      }

      double[] flow = s.flow() == null ? AxialSpec.FLOW : s.flow();
      return new AxialChain.Params(
         s.damping() == null ? 0.25 : s.damping(),
         stiffness,
         bend,
         cone,
         radius,
         s.asleepStiffness() == null ? 0.2 : s.asleepStiffness(),
         s.friction() == null ? 0.9 : s.friction(),
         flow[0],
         flow.length > 1 ? flow[1] : 0.0,
         s.tip() == null ? 0.0 : s.tip(),
         headLed(s),
         s.weight() == null ? 1.0 : s.weight(),
         worldCone,
         twistK,
         twist
      );
   }

   static AxialChain.Water water(AxialSpec.Section s, int bones) {
      double[] follow = new double[bones + 1];

      for (int j = 0; j <= bones; j++) {
         follow[j] = AxialSpec.Section.row(s.waterFollow(), Math.max(0, Math.min(j - 1, bones - 1)), bones, 1.0);
      }

      double[] drag = s.waterDrag() == null ? AxialSpec.WATER_DRAG : s.waterDrag();
      return new AxialChain.Water(s.buoyancy() == null ? 1.05 : s.buoyancy(), drag[0], drag.length > 1 ? drag[1] : drag[0], follow);
   }
}
