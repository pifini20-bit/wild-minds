package com.wildminds.liveengine.render.gpu;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL42;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.util.PerfClock;

public final class FaunaShaders {
   private static final Logger LOGGER = Logs.get();
   @Nullable
   private static ShaderInstance skinned;
   @Nullable
   private static ShaderInstance skinnedCutout;
   @Nullable
   private static ShaderInstance membrane;
   @Nullable
   private static ShaderInstance membraneCutout;
   @Nullable
   private static ShaderInstance instanced;
   @Nullable
   private static ShaderInstance instancedCutout;
   @Nullable
   private static ShaderInstance overlay;
   @Nullable
   private static ShaderInstance cubes;
   @Nullable
   private static ShaderInstance cubesCutout;
   @Nullable
   private static ShaderInstance outline;
   @Nullable
   private static String failure;
   public static final List<String> PROGRAMS = List.of(
      "fauna_skinned",
      "fauna_skinned_cutout",
      "fauna_membrane",
      "fauna_membrane_cutout",
      "fauna_instanced",
      "fauna_instanced_cutout",
      "fauna_overlay",
      "fauna_cubes",
      "fauna_cubes_cutout",
      "fauna_outline",
      "fauna_skinned_feedback",
      "fauna_model_feedback",
      "fauna_particles"
   );
   private static final Map<String, String> FAILED = new LinkedHashMap<>();
   private static final Set<String> HELD_BACK = new LinkedHashSet<>();
   private static int packFrame = Integer.MIN_VALUE;
   private static boolean packNow;
   @Nullable
   private static Boolean barriers;
   private static Object irisApi;
   private static Method irisUsing;
   private static Method irisShadow;
   private static boolean irisLookupFailed;

   private FaunaShaders() {
   }

   public static void clientInit() {
      ClientEvents.SHADERS.register(FaunaShaders::register);
   }

   public static void register(ClientServices.ShaderSink event) {
      failure = null;
      FAILED.clear();
      skinned = null;
      skinnedCutout = null;
      membrane = null;
      membraneCutout = null;
      instanced = null;
      instancedCutout = null;
      overlay = null;
      cubes = null;
      cubesCutout = null;
      outline = null;
      DrawRefusals.reset();
      program(event, "fauna_skinned", SkinnedFormat.FORMAT, loaded -> skinned = loaded);
      program(event, "fauna_skinned_cutout", SkinnedFormat.FORMAT, loaded -> skinnedCutout = loaded);
      program(event, "fauna_membrane", LayeredEntityFormat.FORMAT, loaded -> membrane = loaded);
      program(event, "fauna_membrane_cutout", LayeredEntityFormat.FORMAT, loaded -> membraneCutout = loaded);
      program(event, "fauna_instanced", SkinnedFormat.FORMAT, loaded -> instanced = loaded);
      program(event, "fauna_instanced_cutout", SkinnedFormat.FORMAT, loaded -> instancedCutout = loaded);
      program(event, "fauna_overlay", SkinnedFormat.FORMAT, loaded -> overlay = loaded);
      program(event, "fauna_cubes", DefaultVertexFormat.POSITION, loaded -> cubes = loaded);
      program(event, "fauna_cubes_cutout", DefaultVertexFormat.POSITION, loaded -> cubesCutout = loaded);
      program(event, "fauna_outline", IrisEntityFormat.FORMAT, loaded -> outline = loaded);
      built("fauna_skinned_feedback", () -> SkinnedFeedback.compile(event.getResourceProvider()), SkinnedFeedback::drop);
      built("fauna_model_feedback", () -> ModelFeedback.compile(event.getResourceProvider()), ModelFeedback::drop);
      built("fauna_particles", () -> GpuParticles.compile(event.getResourceProvider()), GpuParticles::drop);
   }

   private static void program(ClientServices.ShaderSink event, String name, VertexFormat format, Consumer<ShaderInstance> sink) {
      if (HELD_BACK.contains(name)) {
         FAILED.put(name, "held back");
      } else {
         try {
            event.registerShader(ResourceLocation.fromNamespaceAndPath("liveengine", name), format, sink);
         } catch (Exception var5) {
            note(name, var5);
         }
      }
   }

   private static void built(String name, Runnable build, Runnable drop) {
      if (HELD_BACK.contains(name)) {
         FAILED.put(name, "held back");
         drop.run();
      } else {
         try {
            build.run();
         } catch (Exception var4) {
            note(name, var4);
         }
      }
   }

   private static void note(String name, Exception e) {
      String why = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      FAILED.put(name, why);
      if (failure == null) {
         failure = name + ": " + why;
      }

      LOGGER.error("The {} program would not load. {}", name, why);
   }

   public static Map<String, String> failedPrograms() {
      return Collections.unmodifiableMap(FAILED);
   }

   public static void holdBack(String name, boolean held) {
      if (held) {
         HELD_BACK.add(name);
      } else {
         HELD_BACK.remove(name);
      }
   }

   public static Set<String> heldBack() {
      return Collections.unmodifiableSet(HELD_BACK);
   }

   @Nullable
   public static ShaderInstance skinned() {
      return skinned;
   }

   @Nullable
   public static ShaderInstance skinnedCutout() {
      return skinnedCutout;
   }

   @Nullable
   public static ShaderInstance membrane() {
      return membrane;
   }

   @Nullable
   public static ShaderInstance membraneCutout() {
      return membraneCutout;
   }

   @Nullable
   public static ShaderInstance instanced() {
      return instanced;
   }

   @Nullable
   public static ShaderInstance instancedCutout() {
      return instancedCutout;
   }

   @Nullable
   public static ShaderInstance cubes() {
      return cubes;
   }

   @Nullable
   public static ShaderInstance cubesCutout() {
      return cubesCutout;
   }

   @Nullable
   public static ShaderInstance outline() {
      return outline;
   }

   @Nullable
   public static ShaderInstance overlay() {
      return overlay;
   }

   @Nullable
   public static String unavailableBecause() {
      if (skinned != null && skinnedCutout != null && membrane != null && membraneCutout != null && instanced != null && instancedCutout != null) {
         if (packActive()) {
            String feedback = SkinnedFeedback.unavailableBecause();
            if (feedback != null) {
               return "a shader pack is loaded and the feedback path cannot run: " + feedback;
            }
         }

         return null;
      } else {
         return failure == null ? "shader not registered yet" : "shader did not load: " + failure;
      }
   }

   public static boolean packActive() {
      int frame = PerfClock.frameId();
      if (frame != packFrame) {
         packFrame = frame;
         packNow = shaderPackLoaded();
      }

      return packNow;
   }

   public static boolean available() {
      return unavailableBecause() == null;
   }

   public static boolean hasFeedbackBarrier() {
      if (barriers == null) {
         barriers = GL.getCapabilities().glMemoryBarrier != 0L;
      }

      return barriers;
   }

   public static void feedbackBarrier() {
      if (hasFeedbackBarrier()) {
         GL42.glMemoryBarrier(2049);
      }
   }

   private static boolean shaderPackLoaded() {
      if (irisLookupFailed) {
         return false;
      } else {
         try {
            if (irisApi == null) {
               Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
               Object instance = apiClass.getMethod("getInstance").invoke(null);
               irisUsing = apiClass.getMethod("isShaderPackInUse");
               irisApi = instance;
            }

            return (Boolean)irisUsing.invoke(irisApi);
         } catch (Throwable var2) {
            irisLookupFailed = true;
            return false;
         }
      }
   }

   public static boolean shadowPass() {
      if (!shaderPackLoaded()) {
         return false;
      } else {
         try {
            if (irisShadow == null) {
               irisShadow = irisApi.getClass().getMethod("isRenderingShadowPass");
            }

            return (Boolean)irisShadow.invoke(irisApi);
         } catch (Throwable var1) {
            return false;
         }
      }
   }
}
