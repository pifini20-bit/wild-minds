package com.wildminds.liveengine.anim.core.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.codec.ModelCodec;
import com.wildminds.liveengine.anim.core.model.codec.ModelTables;
import com.wildminds.liveengine.anim.core.model.source.ModelSource;
import com.wildminds.liveengine.anim.core.model.source.RigSource;
import com.wildminds.liveengine.anim.core.rig.Rig;

public final class FaunaCompiler {
   private FaunaCompiler() {
   }

   public static FaunaCompiler.RigResult compileRig(RigSource source, Function<String, RigSource> bases, long seed) {
      CompileReport report = new CompileReport();
      RigSource resolved = RigCompiler.resolve(source, bases, report);
      Rig rig = RigCompiler.build(resolved, report);
      List<ClipSource> clips = RigCompiler.bind(resolved.clips(), rig, report);
      if (!report.ok()) {
         return new FaunaCompiler.RigResult(null, null, report);
      } else {
         byte[] bytes = ModelCodec.current().writeRig(rig, clips, seed);
         return new FaunaCompiler.RigResult(bytes, ModelCodec.current().readRig(bytes), report);
      }
   }

   public static FaunaCompiler.ModelResult compileModel(ModelSource source, Rig rig, long seed, int mark) {
      CompileReport report = new CompileReport();
      if (rig.hash() == 0L) {
         report.error("the rig " + source.rig() + " is not a compiled rig");
      }

      ModelTables tables = ModelCompiler.tables(source, rig, seed, mark, report);
      if (!report.ok()) {
         return new FaunaCompiler.ModelResult(null, null, report);
      } else {
         byte[] bytes = ModelCodec.current().writeModel(tables, seed);
         return new FaunaCompiler.ModelResult(bytes, ModelCodec.current().readModel(bytes, rig), report);
      }
   }

   public static RigSource resolve(RigSource source, Function<String, RigSource> bases, CompileReport report) {
      return RigCompiler.resolve(source, bases, report);
   }

   public static ModelSource derive(ModelSource model, RigSource from, RigSource to, String id, CompileReport report) {
      Map<String, double[]> fromPivot = pivots(from);
      Map<String, double[]> toPivot = pivots(to);
      List<ModelSource.CubeSource> cubes = new ArrayList<>();
      int dropped = 0;

      for (ModelSource.CubeSource c : model.cubes()) {
         double[] a = fromPivot.get(c.bone());
         double[] b = toPivot.get(c.bone());
         if (a != null && b != null && follows(c, toPivot)) {
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double dz = b[2] - a[2];
            cubes.add(
               new ModelSource.CubeSource(
                  c.bone(),
                  shift(c.origin(), dx, dy, dz),
                  c.size(),
                  shift(c.pivot(), dx, dy, dz),
                  c.rotation(),
                  c.inflate(),
                  c.mirror(),
                  c.uv(),
                  c.material(),
                  c.corners(),
                  c.subdivision()
               )
            );
         } else {
            dropped++;
         }
      }

      if (dropped > 0) {
         report.warn(dropped + " cubes are on bones " + to.id() + " does not have: left out");
      }

      List<ModelSource.MembraneSource> membranes = new ArrayList<>();

      for (ModelSource.MembraneSource m : model.membranes()) {
         boolean whole = toPivot.containsKey(m.dorsalAnchor());

         for (String corner : m.corners()) {
            whole &= toPivot.containsKey(corner);
         }

         if (whole) {
            membranes.add(m);
         } else {
            report.warn("the membrane on " + m.corners()[0] + " spans a bone " + to.id() + " does not have: left out");
         }
      }

      return new ModelSource(id, to.id(), model.textureWidth(), model.textureHeight(), List.copyOf(cubes), List.copyOf(membranes), model.materials());
   }

   private static boolean follows(ModelSource.CubeSource c, Map<String, double[]> bones) {
      if (c.corners() == null) {
         return true;
      } else {
         for (ModelSource.CornerSource corner : c.corners()) {
            if (corner != null && corner.follow() != null && !bones.containsKey(corner.follow().bone())) {
               return false;
            }
         }

         return true;
      }
   }

   private static Map<String, double[]> pivots(RigSource rig) {
      Map<String, double[]> out = new HashMap<>();

      for (RigSource.BoneSource b : rig.bones()) {
         out.put(b.name(), b.pivot());
      }

      return out;
   }

   private static double[] shift(double[] v, double dx, double dy, double dz) {
      return new double[]{v[0] + dx, v[1] + dy, v[2] + dz};
   }

   public static int readMark(Model model, Rig rig) {
      return ModelCompiler.readMark(model, rig, model.seed());
   }

   public record ModelResult(byte[] bytes, Model model, CompileReport report) {
   }

   public record RigResult(byte[] bytes, RigFile.Compiled compiled, CompileReport report) {
   }
}
