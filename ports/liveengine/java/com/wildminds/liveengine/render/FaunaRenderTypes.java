package com.wildminds.liveengine.render;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * The engine's render types on 26.2: vanilla's entity types (its own unsorted translucent type and the per-species
 * texture-array types drew with the engine's shaders, which are not ported; see render/gpu).
 */
public final class FaunaRenderTypes {
   private static volatile FaunaRenderTypes.Sort sort = FaunaRenderTypes.Sort.UNSORTED;
   private static final Map<RenderType, String> SPECIES_OF = Collections.synchronizedMap(new HashMap<>());
   private static final Map<RenderType, FaunaRenderTypes.Kind> SPECIES_KIND = Collections.synchronizedMap(new HashMap<>());
   private static final Set<RenderType> BODY_TYPES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
   private static final Map<RenderType, FaunaRenderTypes.Kind> KINDS = Collections.synchronizedMap(new WeakHashMap<>());

   private FaunaRenderTypes() {
   }

   public static FaunaRenderTypes.Sort sort() {
      return sort;
   }

   public static void setSort(FaunaRenderTypes.Sort value) {
      sort = value == null ? FaunaRenderTypes.Sort.UNSORTED : value;
   }

   public static RenderType translucent(Identifier texture) {
      RenderType type = RenderTypes.entityTranslucent(texture);
      BODY_TYPES.add(type);
      return type;
   }


   public static String speciesOf(RenderType type) {
      return type == null ? null : SPECIES_OF.get(type);
   }

   public static boolean isSpecies(RenderType type) {
      return type != null && SPECIES_OF.containsKey(type);
   }

   public static boolean isBody(RenderType type) {
      return type != null && BODY_TYPES.contains(type);
   }

   public static void noteChosen(RenderType type, FaunaRenderTypes.Kind kind) {
      if (type != null) {
         KINDS.put(type, kind);
      }
   }

   public static FaunaRenderTypes.Kind kindOf(RenderType type) {
      if (type == null) {
         return FaunaRenderTypes.Kind.OTHER;
      } else {
         FaunaRenderTypes.Kind species = SPECIES_KIND.get(type);
         if (species != null) {
            return species;
         } else {
            FaunaRenderTypes.Kind kind = KINDS.get(type);
            return kind == null ? FaunaRenderTypes.Kind.OTHER : kind;
         }
      }
   }

   public static enum Kind {
      BODY,
      HURT,
      OTHER;
   }

   public static enum Sort {
      VANILLA,
      UNSORTED;
   }
}
