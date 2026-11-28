package com.wildminds.liveengine.roost;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class RoostLedger {
   private final Map<UUID, Long> occupants = new LinkedHashMap<>();
   @Nullable
   private UUID placedBy;
   @Nullable
   private BlockPos footprintMin;
   @Nullable
   private BlockPos footprintMax;
   @Nullable
   private UUID conqueror;
   private long conqueredAt;

   public List<UUID> occupants() {
      return List.copyOf(this.occupants.keySet());
   }

   public boolean holds(UUID id) {
      return this.occupants.containsKey(id);
   }

   public int count() {
      return this.occupants.size();
   }

   void add(UUID id, long now) {
      this.occupants.put(id, now);
   }

   boolean remove(UUID id) {
      return this.occupants.remove(id) != null;
   }

   void seen(UUID id, long now) {
      this.occupants.computeIfPresent(id, (k, v) -> now);
   }

   void stampUnseen(long now) {
      this.occupants.replaceAll((id, seen) -> seen <= 0L ? now : seen);
   }

   List<UUID> unseenSince(long before) {
      List<UUID> out = new ArrayList<>();
      this.occupants.forEach((id, seen) -> {
         if (seen < before) {
            out.add(id);
         }
      });
      return out;
   }

   @Nullable
   public UUID placedBy() {
      return this.placedBy;
   }

   void setPlacedBy(@Nullable UUID player) {
      this.placedBy = player;
   }

   @Nullable
   public UUID conqueror() {
      return this.conqueror;
   }

   public long conqueredAt() {
      return this.conqueredAt;
   }

   void setConquest(UUID winner, long at) {
      this.conqueror = winner;
      this.conqueredAt = at;
   }

   @Nullable
   public BlockPos footprintMin() {
      return this.footprintMin;
   }

   @Nullable
   public BlockPos footprintMax() {
      return this.footprintMax;
   }

   void setFootprint(@Nullable BlockPos min, @Nullable BlockPos max) {
      this.footprintMin = min;
      this.footprintMax = max;
   }

   public void save(CompoundTag tag) {
      ListTag list = new ListTag();
      this.occupants.forEach((id, seen) -> {
         CompoundTag entry = new CompoundTag();
         entry.store("Id", net.minecraft.core.UUIDUtil.CODEC, id);
         entry.putLong("Seen", seen);
         list.add(entry);
      });
      tag.put("Occupants", list);
      if (this.placedBy != null) {
         tag.store("PlacedBy", net.minecraft.core.UUIDUtil.CODEC, this.placedBy);
      }

      if (this.footprintMin != null && this.footprintMax != null) {
         tag.putLong("FootprintMin", this.footprintMin.asLong());
         tag.putLong("FootprintMax", this.footprintMax.asLong());
      }

      if (this.conqueror != null) {
         tag.store("Conqueror", net.minecraft.core.UUIDUtil.CODEC, this.conqueror);
         tag.putLong("ConqueredAt", this.conqueredAt);
      }
   }

   public void load(CompoundTag tag) {
      this.occupants.clear();

      for (Tag t : tag.getListOrEmpty("Occupants")) {
         CompoundTag entry = (CompoundTag)t;
         if (entry.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            this.occupants.put(entry.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), entry.getLongOr("Seen", 0L));
         }
      }

      this.placedBy = tag.read("PlacedBy", net.minecraft.core.UUIDUtil.CODEC).isPresent() ? tag.read("PlacedBy", net.minecraft.core.UUIDUtil.CODEC).orElse(null) : null;
      if (tag.contains("FootprintMin") && tag.contains("FootprintMax")) {
         this.footprintMin = BlockPos.of(tag.getLongOr("FootprintMin", 0L));
         this.footprintMax = BlockPos.of(tag.getLongOr("FootprintMax", 0L));
      } else {
         this.footprintMin = null;
         this.footprintMax = null;
      }

      this.conqueror = tag.read("Conqueror", net.minecraft.core.UUIDUtil.CODEC).isPresent() ? tag.read("Conqueror", net.minecraft.core.UUIDUtil.CODEC).orElse(null) : null;
      this.conqueredAt = tag.getLongOr("ConqueredAt", 0L);
   }
}
