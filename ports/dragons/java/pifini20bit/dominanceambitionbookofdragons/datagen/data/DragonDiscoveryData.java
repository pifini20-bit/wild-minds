package pifini20bit.dominanceambitionbookofdragons.datagen.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.Map.Entry;
import com.wildminds.liveengine.variant.CreatureVariant;
import com.wildminds.liveengine.variant.CreatureVariants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryLevel;
import pifini20bit.dominanceambitionbookofdragons.discovery.PortraitVariant;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class DragonDiscoveryData {
   private final Map<DragonType, Boolean> hasEncountered = new EnumMap<>(DragonType.class);
   private final Map<DragonType, Boolean> hasKilled = new EnumMap<>(DragonType.class);
   private final Map<DragonType, Boolean> hasTamed = new EnumMap<>(DragonType.class);
   private final Map<DragonType, Boolean> isBonded = new EnumMap<>(DragonType.class);
   private final Map<DragonType, List<String>> notes = new EnumMap<>(DragonType.class);
   private final Map<DragonType, Set<String>> facts = new EnumMap<>(DragonType.class);
   private final Map<UUID, List<String>> dragonNotes = new HashMap<>();
   private final Map<String, List<String>> relationNotes = new HashMap<>();
   private final Set<UUID> pinned = new LinkedHashSet<>();
   private final Set<String> seenVariants = new TreeSet<>();
   private final Map<String, List<String>> variantNotes = new HashMap<>();
   private final Map<DragonType, Set<String>> read = new EnumMap<>(DragonType.class);
   public static final int MAX_NOTE_PAGES = 100;
   public static final int MAX_NOTE_CHARS = 1024;
   public static final int MAX_PINNED = 6;

   public DragonDiscoveryData() {
      for (DragonType type : DragonType.values()) {
         this.hasEncountered.put(type, false);
         this.hasKilled.put(type, false);
         this.hasTamed.put(type, false);
         this.isBonded.put(type, false);
      }
   }

   public boolean hasEncountered(DragonType type) {
      return this.hasEncountered.getOrDefault(type, false);
   }

   public boolean hasKilled(DragonType type) {
      return this.hasKilled.getOrDefault(type, false);
   }

   public boolean hasTamed(DragonType type) {
      return this.hasTamed.getOrDefault(type, false);
   }

   public boolean isBonded(DragonType type) {
      return this.isBonded.getOrDefault(type, false);
   }

   public DiscoveryLevel getDiscoveryLevel(DragonType type) {
      boolean encountered = this.hasEncountered(type);
      boolean killed = this.hasKilled(type);
      boolean tamed = this.hasTamed(type);
      boolean bonded = this.isBonded(type);
      DiscoveryLevel flagLevel = DiscoveryLevel.fromFlags(killed, tamed, bonded);
      if (flagLevel != DiscoveryLevel.UNDISCOVERED) {
         return flagLevel;
      } else {
         return encountered ? DiscoveryLevel.ENCOUNTERED : DiscoveryLevel.UNDISCOVERED;
      }
   }

   public PortraitVariant getDisplayPortrait(DragonType type) {
      return PortraitVariant.getDisplayVariant(this.hasTamed(type));
   }

   public void setEncountered(DragonType type, boolean value) {
      this.hasEncountered.put(type, value);
   }

   public void setKilled(DragonType type, boolean value) {
      this.hasKilled.put(type, value);
   }

   public void setTamed(DragonType type, boolean value) {
      this.hasTamed.put(type, value);
   }

   public void setBonded(DragonType type, boolean value) {
      this.isBonded.put(type, value);
   }

   public void markEncountered(DragonType type) {
      this.setEncountered(type, true);
   }

   public void markKilled(DragonType type) {
      this.setEncountered(type, true);
      this.setKilled(type, true);
   }

   public void markTamed(DragonType type) {
      this.setEncountered(type, true);
      this.setTamed(type, true);
   }

   public void markBonded(DragonType type) {
      if (this.hasTamed(type)) {
         this.setBonded(type, true);
      }
   }

   public Set<String> facts(DragonType type) {
      Set<String> known = this.facts.get(type);
      return known == null ? Set.of() : Collections.unmodifiableSet(known);
   }

   public boolean learn(DragonType type, String fact) {
      return this.facts.computeIfAbsent(type, k -> new TreeSet<>()).add(fact);
   }

   public List<String> notes(DragonType type) {
      return this.notes.getOrDefault(type, List.of());
   }

   public void setNotes(DragonType type, List<String> pages) {
      List<String> clean = cleanNotes(pages);
      if (clean.isEmpty()) {
         this.notes.remove(type);
      } else {
         this.notes.put(type, clean);
      }
   }

   public List<String> relationNotes(UUID dragon, UUID creature) {
      return this.relationNotes.getOrDefault(dragon + "/" + creature, List.of());
   }

   public void setRelationNotes(UUID dragon, UUID creature, List<String> pages) {
      List<String> clean = cleanNotes(pages);
      String key = dragon + "/" + creature;
      if (clean.isEmpty()) {
         this.relationNotes.remove(key);
      } else {
         this.relationNotes.put(key, clean);
      }
   }

   public List<UUID> pinned() {
      return List.copyOf(this.pinned);
   }

   public boolean isPinned(UUID dragon) {
      return this.pinned.contains(dragon);
   }

   public boolean setPinned(UUID dragon, boolean pin) {
      if (pin && !this.pinned.contains(dragon)) {
         if (this.pinned.size() >= 6) {
            return false;
         } else {
            this.pinned.add(dragon);
            return true;
         }
      } else {
         if (!pin) {
            this.pinned.remove(dragon);
         }

         return true;
      }
   }

   public List<String> dragonNotes(UUID dragon) {
      return this.dragonNotes.getOrDefault(dragon, List.of());
   }

   public void setDragonNotes(UUID dragon, List<String> pages) {
      List<String> clean = cleanNotes(pages);
      if (clean.isEmpty()) {
         this.dragonNotes.remove(dragon);
      } else {
         this.dragonNotes.put(dragon, clean);
      }
   }

   public boolean hasSeenVariant(String variant) {
      return this.seenVariants.contains(variant);
   }

   public boolean markVariantSeen(String variant) {
      return this.seenVariants.add(variant);
   }

   public Set<String> seenVariants() {
      return Collections.unmodifiableSet(this.seenVariants);
   }

   public Set<String> shown(DragonType type) {
      Set<String> out = new TreeSet<>(this.facts(type));
      if (this.hasEncountered(type) || this.hasKilled(type)) {
         out.add("#met");
      }

      if (this.hasTamed(type)) {
         out.add("#tamed");
      }

      if (this.isBonded(type)) {
         out.add("#bonded");
      }

      for (String id : this.seenVariants) {
         Identifier location = Identifier.tryParse(id);
         CreatureVariant variant = location == null ? null : CreatureVariants.get(location);
         if (variant != null && variant.type() == type.getEntityType()) {
            out.add("#variant:" + id);
         }
      }

      return out;
   }

   public boolean unread(DragonType type) {
      return !this.read.getOrDefault(type, Set.of()).containsAll(this.shown(type));
   }

   public void markRead(DragonType type) {
      this.read.put(type, this.shown(type));
   }

   public List<String> variantNotes(String variant) {
      return this.variantNotes.getOrDefault(variant, List.of());
   }

   public void setVariantNotes(String variant, List<String> pages) {
      List<String> clean = cleanNotes(pages);
      if (clean.isEmpty()) {
         this.variantNotes.remove(variant);
      } else {
         this.variantNotes.put(variant, clean);
      }
   }

   public static List<String> cleanNotes(List<String> pages) {
      List<String> out = new ArrayList<>();

      for (String page : pages) {
         if (out.size() == 100) {
            break;
         }

         StringBuilder s = new StringBuilder();

         for (int i = 0; i < page.length() && s.length() < 1024; i++) {
            char c = page.charAt(i);
            if (c == '\n' || c >= ' ' && c != 127 && c != 167) {
               s.append(c);
            }
         }

         out.add(s.toString());
      }

      while (!out.isEmpty() && out.get(out.size() - 1).isEmpty()) {
         out.remove(out.size() - 1);
      }

      return List.copyOf(out);
   }

   public void saveToNBT(CompoundTag tag) {
      for (DragonType type : DragonType.values()) {
         String prefix = type.name().toLowerCase();
         if (this.hasEncountered.get(type)) {
            tag.putBoolean(prefix + "_encountered", true);
         }

         if (this.hasKilled.get(type)) {
            tag.putBoolean(prefix + "_killed", true);
         }

         if (this.hasTamed.get(type)) {
            tag.putBoolean(prefix + "_tamed", true);
         }

         if (this.isBonded.get(type)) {
            tag.putBoolean(prefix + "_bonded", true);
         }
      }

      CompoundTag all = new CompoundTag();

      for (Entry<DragonType, List<String>> e : this.notes.entrySet()) {
         ListTag pages = new ListTag();

         for (String page : e.getValue()) {
            pages.add(StringTag.valueOf(page));
         }

         all.put(e.getKey().name().toLowerCase(), pages);
      }

      if (!all.isEmpty()) {
         tag.put("notes", all);
      }

      CompoundTag learned = new CompoundTag();

      for (Entry<DragonType, Set<String>> e : this.facts.entrySet()) {
         ListTag list = new ListTag();

         for (String fact : e.getValue()) {
            list.add(StringTag.valueOf(fact));
         }

         if (!list.isEmpty()) {
            learned.put(e.getKey().name().toLowerCase(), list);
         }
      }

      if (!learned.isEmpty()) {
         tag.put("facts", learned);
      }

      CompoundTag dragons = new CompoundTag();

      for (Entry<UUID, List<String>> e : this.dragonNotes.entrySet()) {
         ListTag pages = new ListTag();

         for (String page : e.getValue()) {
            pages.add(StringTag.valueOf(page));
         }

         dragons.put(e.getKey().toString(), pages);
      }

      if (!dragons.isEmpty()) {
         tag.put("dragon_notes", dragons);
      }

      CompoundTag relations = new CompoundTag();

      for (Entry<String, List<String>> e : this.relationNotes.entrySet()) {
         ListTag pages = new ListTag();

         for (String page : e.getValue()) {
            pages.add(StringTag.valueOf(page));
         }

         relations.put(e.getKey(), pages);
      }

      if (!relations.isEmpty()) {
         tag.put("relation_notes", relations);
      }

      if (!this.pinned.isEmpty()) {
         ListTag pins = new ListTag();

         for (UUID id : this.pinned) {
            pins.add(StringTag.valueOf(id.toString()));
         }

         tag.put("pinned", pins);
      }

      if (!this.seenVariants.isEmpty()) {
         ListTag seen = new ListTag();

         for (String variant : this.seenVariants) {
            seen.add(StringTag.valueOf(variant));
         }

         tag.put("seen_variants", seen);
      }

      CompoundTag variants = new CompoundTag();

      for (Entry<String, List<String>> e : this.variantNotes.entrySet()) {
         ListTag pages = new ListTag();

         for (String page : e.getValue()) {
            pages.add(StringTag.valueOf(page));
         }

         variants.put(e.getKey(), pages);
      }

      if (!variants.isEmpty()) {
         tag.put("variant_notes", variants);
      }

      CompoundTag pages = new CompoundTag();

      for (Entry<DragonType, Set<String>> e : this.read.entrySet()) {
         if (!e.getValue().isEmpty()) {
            ListTag list = new ListTag();

            for (String key : e.getValue()) {
               list.add(StringTag.valueOf(key));
            }

            pages.put(e.getKey().name().toLowerCase(), list);
         }
      }

      tag.put("book_read", pages);
   }

   public void loadFromNBT(CompoundTag tag) {
      for (DragonType type : DragonType.values()) {
         String prefix = type.name().toLowerCase();
         this.hasEncountered.put(type, tag.getBooleanOr(prefix + "_encountered", false));
         this.hasKilled.put(type, tag.getBooleanOr(prefix + "_killed", false));
         this.hasTamed.put(type, tag.getBooleanOr(prefix + "_tamed", false));
         this.isBonded.put(type, tag.getBooleanOr(prefix + "_bonded", false));
      }

      this.notes.clear();
      if (tag.contains("notes")) {
         CompoundTag all = tag.getCompoundOrEmpty("notes");

         for (DragonType type : DragonType.values()) {
            String key = type.name().toLowerCase();
            if (all.contains(key)) {
               ListTag list = all.getListOrEmpty(key);
               List<String> pages = new ArrayList<>();

               for (int i = 0; i < list.size(); i++) {
                  pages.add(list.getStringOr(i, ""));
               }

               this.setNotes(type, pages);
            }
         }
      }

      this.facts.clear();
      if (tag.contains("facts")) {
         CompoundTag learned = tag.getCompoundOrEmpty("facts");

         for (DragonType typex : DragonType.values()) {
            String key = typex.name().toLowerCase();
            if (learned.contains(key)) {
               ListTag list = learned.getListOrEmpty(key);

               for (int i = 0; i < list.size(); i++) {
                  this.learn(typex, list.getStringOr(i, ""));
               }
            }
         }
      }

      this.dragonNotes.clear();
      if (tag.contains("dragon_notes")) {
         CompoundTag dragons = tag.getCompoundOrEmpty("dragon_notes");
         Iterator var24 = dragons.keySet().iterator();

         label164:
         while (true) {
            String key;
            UUID id;
            while (true) {
               if (!var24.hasNext()) {
                  break label164;
               }

               key = (String)var24.next();

               try {
                  id = UUID.fromString(key);
                  break;
               } catch (IllegalArgumentException var12) {
               }
            }

            ListTag list = dragons.getListOrEmpty(key);
            List<String> pages = new ArrayList<>();

            for (int i = 0; i < list.size(); i++) {
               pages.add(list.getStringOr(i, ""));
            }

            this.setDragonNotes(id, pages);
         }
      }

      this.relationNotes.clear();
      if (tag.contains("relation_notes")) {
         CompoundTag relations = tag.getCompoundOrEmpty("relation_notes");

         for (String keyx : relations.keySet()) {
            ListTag list = relations.getListOrEmpty(keyx);
            List<String> pages = new ArrayList<>();

            for (int i = 0; i < list.size(); i++) {
               pages.add(list.getStringOr(i, ""));
            }

            List<String> clean = cleanNotes(pages);
            if (!clean.isEmpty()) {
               this.relationNotes.put(keyx, clean);
            }
         }
      }

      this.pinned.clear();
      if (tag.contains("pinned")) {
         ListTag pins = tag.getListOrEmpty("pinned");

         for (int i = 0; i < pins.size() && this.pinned.size() < 6; i++) {
            try {
               this.pinned.add(UUID.fromString(pins.getStringOr(i, "")));
            } catch (IllegalArgumentException var11) {
            }
         }
      }

      this.seenVariants.clear();
      if (tag.contains("seen_variants")) {
         ListTag seen = tag.getListOrEmpty("seen_variants");

         for (int i = 0; i < seen.size(); i++) {
            this.seenVariants.add(seen.getStringOr(i, ""));
         }
      }

      this.variantNotes.clear();
      if (tag.contains("variant_notes")) {
         CompoundTag variants = tag.getCompoundOrEmpty("variant_notes");

         for (String keyx : variants.keySet()) {
            ListTag list = variants.getListOrEmpty(keyx);
            List<String> pages = new ArrayList<>();

            for (int i = 0; i < list.size(); i++) {
               pages.add(list.getStringOr(i, ""));
            }

            this.setVariantNotes(keyx, pages);
         }
      }

      this.read.clear();
      if (tag.contains("book_read")) {
         CompoundTag pages = tag.getCompoundOrEmpty("book_read");

         for (DragonType typexx : DragonType.values()) {
            String keyx = typexx.name().toLowerCase();
            if (pages.contains(keyx)) {
               ListTag list = pages.getListOrEmpty(keyx);
               Set<String> keys = new TreeSet<>();

               for (int i = 0; i < list.size(); i++) {
                  keys.add(list.getStringOr(i, ""));
               }

               this.read.put(typexx, keys);
            }
         }
      } else {
         for (DragonType typexxx : DragonType.values()) {
            this.markRead(typexxx);
         }
      }
   }

   public void copyFrom(DragonDiscoveryData other) {
      for (DragonType type : DragonType.values()) {
         this.hasEncountered.put(type, other.hasEncountered.get(type));
         this.hasKilled.put(type, other.hasKilled.get(type));
         this.hasTamed.put(type, other.hasTamed.get(type));
         this.isBonded.put(type, other.isBonded.get(type));
      }

      this.notes.clear();
      this.notes.putAll(other.notes);
      this.facts.clear();

      for (Entry<DragonType, Set<String>> e : other.facts.entrySet()) {
         this.facts.put(e.getKey(), new TreeSet<>(e.getValue()));
      }

      this.dragonNotes.clear();
      this.dragonNotes.putAll(other.dragonNotes);
      this.relationNotes.clear();
      this.relationNotes.putAll(other.relationNotes);
      this.pinned.clear();
      this.pinned.addAll(other.pinned);
      this.seenVariants.clear();
      this.seenVariants.addAll(other.seenVariants);
      this.variantNotes.clear();
      this.variantNotes.putAll(other.variantNotes);
      this.read.clear();

      for (Entry<DragonType, Set<String>> e : other.read.entrySet()) {
         this.read.put(e.getKey(), new TreeSet<>(e.getValue()));
      }
   }
}
