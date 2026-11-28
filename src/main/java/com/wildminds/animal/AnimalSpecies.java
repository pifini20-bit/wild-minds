package com.wildminds.animal;

import com.wildminds.liveengine.Drives;
import com.wildminds.liveengine.Species;
import com.wildminds.liveengine.Trait;
import java.util.HashMap;
import java.util.Map;

/**
 * What each vanilla animal is like (its kind's temper bands, how far it sees, how close its herd keeps and strangers may
 * come, how far it runs): a cow is placid and keeps a loose herd; sheep crowd close and frighten easily; chickens are
 * nervous and short-sighted; horses see far and run far; wolves are bold pack hunters; foxes and cats keep to themselves.
 * Those that cannot fight do not try (their enmity is left out).
 */
public final class AnimalSpecies {
   private static final Map<String, Species> KINDS = new HashMap<>();

   static {
      herbivore("minecraft:cow", 0.15F, 0.2F, 0.7F, 0.2F, 0.6F).sight(24).flock(10).space(4).safe(14);
      herbivore("minecraft:mooshroom", 0.15F, 0.3F, 0.8F, 0.1F, 0.5F).sight(24).flock(10).space(4).safe(14);
      herbivore("minecraft:sheep", 0.1F, 0.0F, 0.5F, 0.4F, 0.9F).band(Trait.SYMPATHY, 0.7F, 1.0F).sight(24).flock(7).space(4).safe(14);
      herbivore("minecraft:pig", 0.2F, 0.2F, 0.8F, 0.1F, 0.6F).band(Trait.SYMPATHY, 0.3F, 0.8F).sight(20).flock(12).space(3).safe(12);
      herbivore("minecraft:chicken", 0.2F, 0.0F, 0.4F, 0.5F, 1.0F).sight(16).flock(6).space(3).safe(10);
      herbivore("minecraft:horse", 0.3F, 0.2F, 0.8F, 0.3F, 0.9F).band(Trait.ENERGY, 0.4F, 1.0F).sight(32).flock(14).space(5).safe(22);
      herbivore("minecraft:donkey", 0.3F, 0.4F, 0.9F, 0.2F, 0.6F).sight(28).flock(12).space(4).safe(18);
      herbivore("minecraft:mule", 0.3F, 0.4F, 0.9F, 0.2F, 0.6F).sight(28).flock(12).space(4).safe(18);
      fighter("minecraft:llama", 0.1F, 0.8F, 0.4F, 1.0F).sight(24).flock(10).space(4).safe(16);
      fighter("minecraft:trader_llama", 0.1F, 0.8F, 0.4F, 1.0F).sight(24).flock(10).space(4).safe(16);
      herbivore("minecraft:rabbit", 0.05F, 0.0F, 0.3F, 0.6F, 1.0F).sight(16).flock(8).space(5).safe(12);
      fighter("minecraft:wolf", 0.3F, 0.9F, 0.5F, 1.0F).band(Trait.SYMPATHY, 0.5F, 1.0F).sight(32).flock(14).space(5).safe(16)
         .weight(Drives.SPACE, 0.5F);
      herbivore("minecraft:fox", 0.3F, 0.1F, 0.5F, 0.5F, 1.0F).band(Trait.SYMPATHY, 0.0F, 0.5F).sight(24).flock(6).space(8).safe(16)
         .weight(Drives.PACK, 0.3F);
      fighter("minecraft:polar_bear", 0.4F, 1.0F, 0.7F, 1.0F).sight(24).flock(10).space(8).safe(16).weight(Drives.PACK, 0.5F);
      fighter("minecraft:panda", 0.0F, 0.4F, 0.3F, 0.9F).band(Trait.ENERGY, 0.0F, 0.4F).sight(20).flock(10).space(4).safe(12);
      herbivore("minecraft:cat", 0.2F, 0.0F, 0.4F, 0.5F, 1.0F).band(Trait.SYMPATHY, 0.0F, 0.4F).sight(20).flock(4).space(5).safe(12)
         .weight(Drives.PACK, 0.2F);
      herbivore("minecraft:ocelot", 0.2F, 0.0F, 0.3F, 0.6F, 1.0F).band(Trait.SYMPATHY, 0.0F, 0.4F).sight(24).flock(4).space(8).safe(16)
         .weight(Drives.PACK, 0.2F);
      herbivore("minecraft:turtle", 0.1F, 0.3F, 0.8F, 0.0F, 0.4F).band(Trait.ENERGY, 0.0F, 0.3F).sight(16).flock(8).space(3).safe(8);
   }

   static {
      // grazers and drinkers
      for (String id : new String[]{"minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:pig", "minecraft:chicken", "minecraft:horse",
         "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama", "minecraft:rabbit"}) {
         KINDS.get(id).weight(Drives.GRAZE, 1.0F);
      }

      for (String id : new String[]{"minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:pig", "minecraft:horse", "minecraft:donkey",
         "minecraft:mule", "minecraft:llama", "minecraft:trader_llama", "minecraft:wolf", "minecraft:fox", "minecraft:polar_bear"}) {
         KINDS.get(id).weight(Drives.DRINK, 1.0F);
      }

      // who hunts whom
      KINDS.get("minecraft:sheep").hunted("minecraft:wolf", 1.0F);
      KINDS.get("minecraft:rabbit").hunted("minecraft:wolf", 1.0F).hunted("minecraft:fox", 1.0F).hunted("minecraft:cat", 0.6F)
         .hunted("minecraft:ocelot", 0.6F);
      KINDS.get("minecraft:chicken").hunted("minecraft:fox", 1.0F).hunted("minecraft:cat", 0.7F).hunted("minecraft:ocelot", 0.8F);
      KINDS.get("minecraft:fox").hunted("minecraft:wolf", 0.8F).hunted("minecraft:polar_bear", 0.6F);
      for (String id : new String[]{"minecraft:cow", "minecraft:mooshroom", "minecraft:pig", "minecraft:horse", "minecraft:donkey", "minecraft:mule"}) {
         KINDS.get(id).hunted("minecraft:wolf", 0.35F);
      }

      KINDS.get("minecraft:turtle").hunted("minecraft:fox", 0.3F).hunted("minecraft:wolf", 0.3F);
   }

   private AnimalSpecies() {
   }

   /** A kind that cannot fight: its enmity is left out. */
   private static Species herbivore(String id, float aggression, float braveLo, float braveHi, float nervousLo, float nervousHi) {
      Species s = new Species(id).band(Trait.AGGRESSION, 0.0F, aggression).band(Trait.BRAVERY, braveLo, braveHi)
         .band(Trait.NERVOUSNESS, nervousLo, nervousHi).weight(Drives.ENMITY, 0.0F);
      KINDS.put(id, s);
      return s;
   }

   /** A kind that fights back. */
   private static Species fighter(String id, float aggressionLo, float aggressionHi, float braveLo, float braveHi) {
      Species s = new Species(id).band(Trait.AGGRESSION, aggressionLo, aggressionHi).band(Trait.BRAVERY, braveLo, braveHi)
         .band(Trait.NERVOUSNESS, 0.0F, 0.6F);
      KINDS.put(id, s);
      return s;
   }

   /** Its kind's profile; one of middling everything for a mob added in the settings that is not known here. */
   public static Species of(String id) {
      return KINDS.computeIfAbsent(id, k -> new Species(k).sight(24).flock(10).space(4).safe(14));
   }
}
