package com.wildminds.liveengine.render;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.body.CompiledFiles;
import com.wildminds.liveengine.body.SpeciesAssets;

public final class CompiledBodies {
   private static final Map<Integer, String[]> SWAPS = new ConcurrentHashMap<>();
   private static volatile Function<String, CompiledBodies.Look> looks = key -> null;
   private static final Map<String, Optional<CompiledBodies.Body>> BODIES = new ConcurrentHashMap<>();
   private static final Map<Integer, ResourceLocation> SWAP_TEXTURES = new ConcurrentHashMap<>();

   private CompiledBodies() {
   }

   public static ResourceLocation rigFile(String key) {
      return SpeciesAssets.locate(CompiledFiles.rig(key));
   }

   public static ResourceLocation modelFile(String key) {
      return SpeciesAssets.locate(CompiledFiles.model(key));
   }

   public static CompiledBodies.Body of(String key) {
      return load(key, key);
   }

   public static void looks(Function<String, CompiledBodies.Look> chooser) {
      looks = chooser;
   }

   public static CompiledBodies.Body of(int entityId, String key) {
      String[] swap = SWAPS.get(entityId);
      if (swap != null) {
         CompiledBodies.Body swapped = load(swap[0], swap[1]);
         if (swapped != null) {
            return swapped;
         }
      }

      CompiledBodies.Look look = looks.apply(key);
      if (look != null) {
         CompiledBodies.Body chosen = load(look.rigKey(), look.modelKey());
         if (chosen != null) {
            return chosen;
         }
      }

      return of(key);
   }

   public static ResourceLocation texture(int entityId, String key) {
      ResourceLocation swapped = SWAP_TEXTURES.isEmpty() ? null : SWAP_TEXTURES.get(entityId);
      if (swapped == null && !SWAPS.containsKey(entityId)) {
         CompiledBodies.Look look = looks.apply(key);
         return look != null && look.texture() != null && load(look.rigKey(), look.modelKey()) != null ? look.texture() : null;
      } else {
         return swapped;
      }
   }

   public static CompiledBodies.Body load(String rigKey, String modelKey) {
      return BODIES.computeIfAbsent(
            rigKey + "|" + modelKey,
            k -> {
               ModelAssets.Compiled compiled = rig(rigKey);
               if (compiled == null) {
                  return Optional.empty();
               } else {
                  Model model = ModelAssets.model(modelFile(modelKey), compiled.rig());
                  if (model == null) {
                     model = BedrockBodies.model(modelKey, compiled.rig());
                  }

                  return model == null
                     ? Optional.empty()
                     : Optional.of(new CompiledBodies.Body(rigKey, modelKey, compiled, model, ModelAssets.drawn(model, compiled.rig())));
               }
            }
         )
         .orElse(null);
   }

   public static ModelAssets.Compiled rig(String key) {
      ModelAssets.Compiled compiled = ModelAssets.compiled(rigFile(key));
      return compiled != null ? compiled : BedrockBodies.rig(key);
   }

   public static void clear() {
      BODIES.clear();
      BedrockBodies.clear();
   }

   public static Model worn(CompiledBodies.Body body, String key) {
      return ModelAssets.model(modelFile(key), body.rig());
   }

   public static void swap(int entityId, String rigKey, String modelKey, String texture) {
      SWAPS.put(entityId, new String[]{rigKey, modelKey});
      if (texture == null) {
         SWAP_TEXTURES.remove(entityId);
      } else {
         SWAP_TEXTURES.put(entityId, SpeciesAssets.locate(texture));
      }
   }

   public static boolean unswap(int entityId) {
      SWAP_TEXTURES.remove(entityId);
      return SWAPS.remove(entityId) != null;
   }

   public static void forget(int entityId) {
      SWAPS.remove(entityId);
      SWAP_TEXTURES.remove(entityId);
   }

   public record Body(String rigKey, String modelKey, ModelAssets.Compiled compiled, Model model, Rig drawn) {
      public Rig rig() {
         return this.compiled.rig();
      }
   }

   public record Look(String rigKey, String modelKey, ResourceLocation texture) {
   }
}
