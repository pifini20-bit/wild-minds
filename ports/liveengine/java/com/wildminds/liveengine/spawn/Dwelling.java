package com.wildminds.liveengine.spawn;

import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.compat.Saved;
import com.wildminds.liveengine.compat.SavedBook;

public final class Dwelling extends SavedBook {
   static final String NAME = "liveengine_dwelling";
   private static final int SHIFT = 6;
   private final Long2FloatOpenHashMap presence = new Long2FloatOpenHashMap();
   private final Long2LongOpenHashMap stamped = new Long2LongOpenHashMap();

   public static Dwelling of(ServerLevel level) {
      return Saved.getOrCreate(level.getDataStorage(), "liveengine_dwelling", Dwelling::new, Dwelling::load);
   }

   public void stay(double x, double z, long now, int ticks) {
      long cell = cell(region(x), region(z));
      this.presence.put(cell, this.at(cell, now) + ticks);
      this.stamped.put(cell, now);
      this.setDirty();
   }

   public boolean lived(Vec3 point, double radius, long now, int ticks) {
      if (ticks > 0 && !this.presence.isEmpty()) {
         int size = 64;
         int reach = (int)Math.ceil(radius / size) + 1;
         int cx = region(point.x);
         int cz = region(point.z);
         double within = radius + size * 0.71;

         for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
               long cell = cell(cx + dx, cz + dz);
               if (this.presence.containsKey(cell)) {
                  double ox = (double)(cx + dx) * size + size * 0.5 - point.x;
                  double oz = (double)(cz + dz) * size + size * 0.5 - point.z;
                  if (!(ox * ox + oz * oz > within * within) && this.at(cell, now) >= ticks) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public void flush(long now) {
      ObjectIterator<Entry> entries = this.presence.long2FloatEntrySet().iterator();
      boolean dropped = false;

      while (entries.hasNext()) {
         Entry entry = (Entry)entries.next();
         if (!(this.at(entry.getLongKey(), now) >= 600.0F)) {
            this.stamped.remove(entry.getLongKey());
            entries.remove();
            dropped = true;
         }
      }

      if (dropped) {
         this.setDirty();
      }
   }

   public int regions() {
      return this.presence.size();
   }

   private float at(long cell, long now) {
      float was = this.presence.get(cell);
      if (was <= 0.0F) {
         return 0.0F;
      } else {
         long elapsed = Math.max(0L, now - this.stamped.get(cell));
         return (float)(was * Math.pow(0.5, elapsed / 168000.0));
      }
   }

   private static int region(double coordinate) {
      return (int)Math.floor(coordinate) >> 6;
   }

   private static long cell(int x, int z) {
      return (long)x << 32 | z & 4294967295L;
   }

   public static Dwelling load(CompoundTag tag) {
      Dwelling book = new Dwelling();
      ListTag rows = tag.getListOrEmpty("Regions");

      for (int i = 0; i < rows.size(); i++) {
         CompoundTag row = rows.getCompoundOrEmpty(i);
         book.presence.put(row.getLongOr("C", 0L), row.getFloatOr("P", 0.0F));
         book.stamped.put(row.getLongOr("C", 0L), row.getLongOr("T", 0L));
      }

      return book;
   }

   @Override
   protected void write(CompoundTag tag) {
      ListTag rows = new ListTag();
      ObjectIterator var3 = this.presence.long2FloatEntrySet().iterator();

      while (var3.hasNext()) {
         Entry entry = (Entry)var3.next();
         CompoundTag row = new CompoundTag();
         row.putLong("C", entry.getLongKey());
         row.putFloat("P", entry.getFloatValue());
         row.putLong("T", this.stamped.get(entry.getLongKey()));
         rows.add(row);
      }

      tag.put("Regions", rows);
   }
}
