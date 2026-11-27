package com.wildminds.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A tool's makings, kept on it: its parts' materials (the head first, then the handle, then the binding or guard), its
 * modifiers and their levels, its experience and level (each level a modifier slot more), whether it is broken (a
 * tool here never breaks away: worn out, it stops working until repaired), and how deep it was last used (for dwarven
 * tools).
 */
public record ToolData(List<String> materials, Map<String, Integer> modifiers, int xp, int level, boolean broken, int depth, Grade grade) {
   public static final Codec<ToolData> CODEC = RecordCodecBuilder.create(i -> i.group(
      Codec.STRING.listOf().fieldOf("materials").forGetter(ToolData::materials),
      Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("modifiers", Map.of()).forGetter(ToolData::modifiers),
      Codec.INT.optionalFieldOf("xp", 0).forGetter(ToolData::xp),
      Codec.INT.optionalFieldOf("level", 1).forGetter(ToolData::level),
      Codec.BOOL.optionalFieldOf("broken", false).forGetter(ToolData::broken),
      Codec.INT.optionalFieldOf("depth", 0).forGetter(ToolData::depth),
      Grade.CODEC.optionalFieldOf("grade", Grade.PLAIN).forGetter(ToolData::grade)
   ).apply(i, ToolData::new));

   public static final int MAX_LEVEL = 6;

   public Material material(int i) {
      Material m = i < this.materials.size() ? Material.of(this.materials.get(i)) : null;
      return m == null ? Material.WOOD : m;
   }

   public int modifier(Modifier m) {
      return this.modifiers.getOrDefault(m.id, 0);
   }

   /** The traits its parts bring (each once). */
   public List<Trait> traits() {
      List<Trait> out = new ArrayList<>();
      for (int i = 0; i < this.materials.size(); i++) {
         Trait t = this.material(i).trait;
         if (!out.contains(t)) {
            out.add(t);
         }
      }

      return out;
   }

   public boolean has(Trait t) {
      return this.traits().contains(t);
   }

   /** Upgrade slots: three, one more each for enhanced and fireproof parts, one a level past the first. */
   public int slots() {
      int n = 3 + (this.level - 1);
      if (this.has(Trait.ENHANCED)) {
         n++;
      }

      if (this.has(Trait.FIREPROOF)) {
         n++;
      }

      if (this.has(Trait.WRITABLE)) {
         n++;
      }

      return n;
   }

   /** Ability slots: one, and one more at level four. */
   public int abilitySlots() {
      return this.level >= 4 ? 2 : 1;
   }

   public int used() {
      return this.used(false);
   }

   int used(boolean abilities) {
      int n = 0;
      for (var e : this.modifiers.entrySet()) {
         Modifier m = Modifier.of(e.getKey());
         if (m != null && m.ability == abilities) {
            n += e.getValue();
         }
      }

      return n;
   }

   public int free() {
      return Math.max(0, this.slots() - this.used(false));
   }

   public int freeAbilities() {
      return Math.max(0, this.abilitySlots() - this.used(true));
   }

   /** Experience it needs for its next level. */
   public int next() {
      return 100 << Math.max(0, this.level - 1);
   }

   public ToolData withModifier(Modifier m) {
      Map<String, Integer> mods = new LinkedHashMap<>(this.modifiers);
      mods.merge(m.id, 1, Integer::sum);
      return new ToolData(this.materials, mods, this.xp, this.level, this.broken, this.depth, this.grade);
   }

   public ToolData withXp(int xp, int level) {
      return new ToolData(this.materials, this.modifiers, xp, level, this.broken, this.depth, this.grade);
   }

   public ToolData withBroken(boolean broken) {
      return new ToolData(this.materials, this.modifiers, this.xp, this.level, broken, this.depth, this.grade);
   }

   public ToolData withDepth(int depth) {
      return new ToolData(this.materials, this.modifiers, this.xp, this.level, this.broken, depth, this.grade);
   }
}
