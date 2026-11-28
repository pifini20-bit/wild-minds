package com.wildminds.liveengine.spawn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.function.LongPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.compat.Saved;
import com.wildminds.liveengine.compat.SavedBook;

public final class Population extends SavedBook {
   static final String NAME = "liveengine_population";
   private final Map<UUID, Population.Row> rows = new LinkedHashMap<>();

   public static Population of(ServerLevel level) {
      return Saved.getOrCreate(level.getDataStorage(), "liveengine_population", Population::new, Population::load);
   }

   public void seen(UUID id, Census.Entry entry, boolean lasting, long now) {
      Census.Entry kept = new Census.Entry(entry.host(), entry.type(), true, entry.roosted(), entry.position(), 0L, entry.variant());
      this.rows.put(id, new Population.Row(kept, lasting, now));
      this.setDirty();
   }

   public void forget(UUID id) {
      if (this.rows.remove(id) != null) {
         this.setDirty();
      }
   }

   public List<Census.Entry> absent(Collection<UUID> loaded, LongPredicate creaturesLoaded, long now, Function<String, SpawnSettings.Despawn> despawn) {
      List<Census.Entry> out = new ArrayList<>();
      boolean dropped = this.rows.entrySet().removeIf(e -> {
         if (loaded.contains(e.getKey())) {
            return false;
         } else {
            Population.Row row = e.getValue();
            Vec3 at = row.entry().position();
            if (creaturesLoaded.test(ChunkPos.asLong((int)Math.floor(at.x()) >> 4, (int)Math.floor(at.z()) >> 4))) {
               return true;
            } else if (!row.lasting() && DespawnRule.likelyGone(now - row.seen(), despawn.apply(row.entry().host()))) {
               return true;
            } else {
               out.add(row.entry());
               return false;
            }
         }
      });
      if (dropped) {
         this.setDirty();
      }

      return out;
   }

   public int size() {
      return this.rows.size();
   }

   public static Population load(CompoundTag tag) {
      Population population = new Population();
      ListTag list = tag.getListOrEmpty("Rows");

      for (int i = 0; i < list.size(); i++) {
         CompoundTag r = list.getCompoundOrEmpty(i);
         if (r.read("Id", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
            Census.Entry entry = new Census.Entry(
               r.getStringOr("H", ""),
               r.getStringOr("T", ""),
               true,
               r.getBooleanOr("R", false),
               new Vec3(r.getDoubleOr("X", 0.0D), r.getDoubleOr("Y", 0.0D), r.getDoubleOr("Z", 0.0D)),
               0L,
               r.contains("V") ? r.getStringOr("V", "") : null
            );
            population.rows.put(r.read("Id", net.minecraft.core.UUIDUtil.CODEC).orElse(null), new Population.Row(entry, r.getBooleanOr("L", false), r.getLongOr("S", 0L)));
         }
      }

      return population;
   }

   @Override
   protected void write(CompoundTag tag) {
      ListTag list = new ListTag();

      for (Entry<UUID, Population.Row> e : this.rows.entrySet()) {
         Census.Entry entry = e.getValue().entry();
         CompoundTag r = new CompoundTag();
         r.store("Id", net.minecraft.core.UUIDUtil.CODEC, e.getKey());
         r.putString("H", entry.host());
         r.putString("T", entry.type());
         r.putBoolean("R", entry.roosted());
         r.putDouble("X", entry.position().x);
         r.putDouble("Y", entry.position().y);
         r.putDouble("Z", entry.position().z);
         if (entry.variant() != null) {
            r.putString("V", entry.variant());
         }

         r.putBoolean("L", e.getValue().lasting());
         r.putLong("S", e.getValue().seen());
         list.add(r);
      }

      tag.put("Rows", list);
   }

   public record Row(Census.Entry entry, boolean lasting, long seen) {
   }
}
