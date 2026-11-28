package com.wildminds.liveengine.render;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import com.wildminds.liveengine.anim.core.clip.ClipReader;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.ModelFile;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigCube;
import com.wildminds.liveengine.anim.core.rig.RigQuad;
import com.wildminds.liveengine.platform.Logs;

public final class ModelAssets {
   private static final Logger LOGGER = Logs.get();
   private static final Map<ResourceLocation, Optional<ModelAssets.Compiled>> COMPILED = new ConcurrentHashMap<>();
   private static final Map<String, Optional<Model>> MODELS = new ConcurrentHashMap<>();
   private static final Map<Model, Rig> DRAWN = Collections.synchronizedMap(new IdentityHashMap<>());
   private static final Map<Rig, Model> MODEL_OF = Collections.synchronizedMap(new IdentityHashMap<>());

   private ModelAssets() {
   }

   public static ModelAssets.Compiled compiled(ResourceLocation location) {
      return location == null ? null : COMPILED.computeIfAbsent(location, ModelAssets::readCompiled).orElse(null);
   }

   public static Model model(ResourceLocation location, Rig rig) {
      return location != null && rig != null
         ? MODELS.computeIfAbsent(location + "@" + Long.toHexString(rig.hash()), k -> readModel(location, rig)).orElse(null)
         : null;
   }

   public static boolean exists(ResourceLocation location) {
      return location != null && Minecraft.getInstance().getResourceManager().getResource(location).isPresent();
   }

   public static Rig drawn(Model model, Rig rig) {
      synchronized (DRAWN) {
         Rig made = DRAWN.get(model);
         if (made == null) {
            made = bake(model, rig);
            DRAWN.put(model, made);
            MODEL_OF.put(made, model);
         }

         return made;
      }
   }

   public static Model modelOf(Rig rig) {
      return rig == null ? null : MODEL_OF.get(rig);
   }

   public static void carries(Rig composed, Model model) {
      if (composed != null && model != null) {
         MODEL_OF.put(composed, model);
      }
   }

   public static void clear() {
      COMPILED.clear();
      MODELS.clear();
      DRAWN.clear();
      MODEL_OF.clear();
   }

   private static Rig bake(Model model, Rig rig) {
      List<List<RigCube>> cubes = new ArrayList<>();

      for (int b = 0; b < rig.size(); b++) {
         cubes.add(new ArrayList<>());
      }

      for (int c = 0; c < model.cubes(); c++) {
         if (model.range(c) != 3) {
            int bone = model.boneOf(c);
            if (bone >= 0 && bone < rig.size()) {
               cubes.get(bone).add(cube(model, c));
            }
         }
      }

      List<RigBone> bones = new ArrayList<>(rig.size());

      for (RigBone b : rig.bones()) {
         bones.add(
            new RigBone(
               b.index(),
               b.name(),
               b.parent(),
               b.pivotX(),
               b.pivotY(),
               b.pivotZ(),
               b.restX(),
               b.restY(),
               b.restZ(),
               List.copyOf(cubes.get(b.index())),
               b.children(),
               b.helper()
            )
         );
      }

      return Rig.of(model.id(), model.textureWidth(), model.textureHeight(), bones, List.of(), rig.helpers(), rig.sockets(), rig.hash());
   }

   private static RigCube cube(Model model, int c) {
      RigQuad[] quads = new RigQuad[6];
      float[] corners = new float[Integer.bitCount(model.faceMask(c)) * 12];
      int at = 0;

      for (int f = 0; f < 6; f++) {
         if ((model.faceMask(c) & 1 << f) != 0) {
            float[] positions = new float[12];
            float[] uvs = new float[8];

            for (int k = 0; k < 4; k++) {
               int corner = model.faceCorner(c, f, k);
               positions[k * 3] = model.pointX(corner);
               positions[k * 3 + 1] = model.pointY(corner);
               positions[k * 3 + 2] = model.pointZ(corner);
               uvs[k * 2] = model.u(c, f, k);
               uvs[k * 2 + 1] = model.v(c, f, k);
            }

            System.arraycopy(positions, 0, corners, at, 12);
            at += 12;
            quads[f] = new RigQuad(positions, uvs, model.normal(c, f, 0), model.normal(c, f, 1), model.normal(c, f, 2));
         }
      }

      int flags = model.flags(c);
      float sx = (flags & 4) != 0 ? 0.0F : 1.0F;
      float sy = (flags & 8) != 0 ? 0.0F : 1.0F;
      float sz = (flags & 16) != 0 ? 0.0F : 1.0F;
      return new RigCube(0.0F, 0.0F, 0.0F, sx, sy, sz, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, null, corners, quads);
   }

   private static byte[] bytes(ResourceLocation location) throws IOException {
      Optional<Resource> found = Minecraft.getInstance().getResourceManager().getResource(location);
      if (found.isEmpty()) {
         return null;
      } else {
         byte[] var3;
         try (InputStream in = found.get().open()) {
            var3 = in.readAllBytes();
         }

         return var3;
      }
   }

   private static Optional<ModelAssets.Compiled> readCompiled(ResourceLocation location) {
      try {
         byte[] bytes = bytes(location);
         if (bytes == null) {
            return Optional.empty();
         } else {
            RigFile.Compiled read = RigFile.read(bytes);
            ClipReader.ClipFile clips = read.clipFile();

            for (String problem : clips.problems()) {
               LOGGER.warn("{}: {}", location, problem);
            }

            return Optional.of(new ModelAssets.Compiled(read.rig(), clips));
         }
      } catch (Exception var6) {
         LOGGER.error("Unable to read the compiled rig {}: {}", location, var6.getMessage());
         return Optional.empty();
      }
   }

   private static Optional<Model> readModel(ResourceLocation location, Rig rig) {
      try {
         byte[] bytes = bytes(location);
         return bytes == null ? Optional.empty() : Optional.of(ModelFile.read(bytes, rig));
      } catch (Exception var3) {
         LOGGER.error("Unable to read the compiled model {}: {}", location, var3.getMessage());
         return Optional.empty();
      }
   }

   public record Compiled(Rig rig, ClipReader.ClipFile clips) {
   }
}
