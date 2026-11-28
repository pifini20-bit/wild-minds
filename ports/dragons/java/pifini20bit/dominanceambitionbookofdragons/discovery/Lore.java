package pifini20bit.dominanceambitionbookofdragons.discovery;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.RelationType;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.api.SpeciesProfiles;
import com.wildminds.liveengine.fauna.api.Ladder.StageDef;
import com.wildminds.liveengine.fauna.api.SpeciesProfile.RelationRule;
import com.wildminds.liveengine.fauna.know.Courtship;
import net.minecraft.resources.ResourceLocation;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class Lore {
   public static final String ASK = "ask:";
   public static final String FOOD = "food:";
   public static final String DISLIKE = "dislike:";
   public static final String GIFT = "gift:";
   public static final String PHASE = "phase:";
   public static final String SEEN = "seen:";
   public static final String PREY = "prey";
   public static final String FEAR = "fear";
   public static final String FOE = "foe";
   public static final float FULL = 0.75F;
   private static final Set<String> PLAIN_STEPS = Set.of("approach", "meal");
   private static final List<String> PHASES = List.of("tolerates", "accepted", "familiar");

   private Lore() {
   }

   public static String step(Check check) {
      String id = check.id();
      return id.substring(id.indexOf(58) + 1);
   }

   public static List<ResourceLocation> sorted(Set<ResourceLocation> ids) {
      List<ResourceLocation> out = new ArrayList<>(ids);
      out.sort(null);
      return out;
   }

   public static List<ResourceLocation> foods(SpeciesGameplayProfile g) {
      LinkedHashSet<ResourceLocation> out = new LinkedHashSet<>(sorted(g.favoriteFoods()));
      out.addAll(sorted(g.specialFoods()));
      return new ArrayList<>(out);
   }

   public static Set<String> all(String species) {
      List<String> steps = new ArrayList<>();
      SpeciesProfile p = SpeciesProfiles.get(species);
      if (p != null) {
         for (StageDef stage : stages(p)) {
            steps.add(step(stage.check()));
         }
      }

      SpeciesGameplayProfile g = SpeciesGameplayRegistry.getProfile(species);
      return all(
         steps,
         g == null ? List.of() : foods(g),
         g == null ? List.of() : sorted(g.dislikedFoods()),
         g == null ? List.of() : sorted(g.hoardItems()),
         p == null ? List.of() : seen(p)
      );
   }

   public static List<StageDef> stages(SpeciesProfile p) {
      List<StageDef> out = new ArrayList<>();
      boolean company = false;

      for (StageDef stage : p.taming().pool().stages()) {
         if (company(stage.check())) {
            if (company) {
               continue;
            }

            company = true;
         }

         out.add(stage);
      }

      return out;
   }

   public static String kept(String species, String fact) {
      SpeciesProfile p = SpeciesProfiles.get(species);
      if (p != null && fact.startsWith("ask:")) {
         String asked = fact.substring("ask:".length());
         StageDef first = null;
         boolean company = false;

         for (StageDef stage : p.taming().pool().stages()) {
            if (company(stage.check())) {
               if (first == null) {
                  first = stage;
               }

               company |= step(stage.check()).equals(asked);
            }
         }

         return company ? "ask:" + step(first.check()) : fact;
      } else {
         return fact;
      }
   }

   private static boolean company(Check check) {
      return Courtship.keepsCompany(Courtship.actOf(check));
   }

   static List<String> seen(SpeciesProfile p) {
      Set<String> kinds = new HashSet<>();

      for (RelationRule rule : p.relations()) {
         if (!rule.targets().equals("minecraft:player") && !rule.targets().equals("#fauna:same_species")) {
            String kind = kind(rule.type());
            if (kind != null) {
               kinds.add(kind);
            }
         }
      }

      List<String> out = new ArrayList<>();

      for (String kind : List.of("prey", "fear", "foe")) {
         if (kinds.contains(kind)) {
            out.add(kind);
         }
      }

      return out;
   }

   @Nullable
   public static String kind(RelationType type) {
      return switch (type) {
         case EATS -> "prey";
         case AFRAID -> "fear";
         case ATTACKS -> "foe";
         default -> null;
      };
   }

   static Set<String> all(List<String> steps, List<ResourceLocation> foods, List<ResourceLocation> dislikes, List<ResourceLocation> hoard) {
      return all(steps, foods, dislikes, hoard, List.of());
   }

   static Set<String> all(List<String> steps, List<ResourceLocation> foods, List<ResourceLocation> dislikes, List<ResourceLocation> hoard, List<String> seen) {
      Set<String> out = new LinkedHashSet<>();

      for (String step : steps) {
         out.add("ask:" + step);
      }

      for (ResourceLocation food : foods) {
         out.add("food:" + food);
      }

      for (ResourceLocation food : dislikes) {
         out.add("dislike:" + food);
      }

      for (ResourceLocation item : hoard) {
         out.add("gift:" + item);
      }

      if (!steps.isEmpty()) {
         for (String phase : PHASES) {
            out.add("phase:" + phase);
         }
      }

      for (String kind : seen) {
         out.add("seen:" + kind);
      }

      return out;
   }

   public static Set<String> plain() {
      Set<String> out = new LinkedHashSet<>();

      for (String step : PLAIN_STEPS) {
         out.add("ask:" + step);
      }

      return out;
   }

   private static boolean met(DragonDiscoveryData data, DragonType type) {
      return data.hasEncountered(type) || data.hasKilled(type) || data.hasTamed(type) || data.isBonded(type);
   }

   public static Set<String> known(DragonDiscoveryData data, DragonType type) {
      if (!met(data, type)) {
         return Set.of();
      } else {
         String species = type.getSerializedName();
         return known(all(species), plain(), data.facts(type));
      }
   }

   static Set<String> known(Set<String> all, Set<String> plain, Set<String> learned) {
      Set<String> out = new LinkedHashSet<>(plain);
      out.addAll(learned);
      out.retainAll(all);
      return out;
   }

   public static float progress(DragonDiscoveryData data, DragonType type) {
      return share(all(type.getSerializedName()).size(), known(data, type).size());
   }

   static float share(int all, int known) {
      return all == 0 ? 0.0F : (float)known / all;
   }

   static boolean full(float share) {
      return share >= 0.75F;
   }

   public static int tier(DragonDiscoveryData data, DragonType type) {
      if (!met(data, type)) {
         return 0;
      } else {
         return full(progress(data, type)) ? 2 : 1;
      }
   }
}
