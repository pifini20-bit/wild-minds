package com.wildminds.liveengine.spawn;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.fauna.api.MoveMode;
import com.wildminds.liveengine.fauna.api.RelationType;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.api.SpeciesProfiles;

public final class SpawnSpecies {
   static final String OWN_KIND = "#fauna:same_species";
   private static final Map<EntityType<?>, String> IDS = new ConcurrentHashMap<>();

   private SpawnSpecies() {
   }

   @Nullable
   public static String idOf(EntityType<?> type, ServerLevel level) {
      String known = IDS.get(type);
      if (known != null) {
         return known.isEmpty() ? null : known;
      } else {
         Entity probe = type.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
         String id = probe instanceof FaunaBase creature ? creature.speciesId() : "";
         if (probe != null) {
            probe.discard();
         }

         IDS.put(type, id);
         return id.isEmpty() ? null : id;
      }
   }

   @Nullable
   public static SpeciesProfile profileOf(EntityType<?> type, ServerLevel level) {
      String id = idOf(type, level);
      return id == null ? null : SpeciesProfiles.get(id);
   }

   public static boolean livesInGroups(@Nullable SpeciesProfile profile) {
      if (profile == null) {
         return false;
      } else {
         for (SpeciesProfile.RelationRule rule : profile.relations()) {
            if ("#fauna:same_species".equals(rule.targets())) {
               return rule.type() == RelationType.PACK;
            }
         }

         return false;
      }
   }

   public static boolean flies(@Nullable SpeciesProfile profile) {
      return profile != null && profile.movement().cost().get(MoveMode.AIR) != null;
   }
}
