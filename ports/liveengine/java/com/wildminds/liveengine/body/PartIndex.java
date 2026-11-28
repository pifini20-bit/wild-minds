package com.wildminds.liveengine.body;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import com.wildminds.liveengine.platform.part.PartBody;

public final class PartIndex {
   private final List<PartIndex.Holder> holders = new ArrayList<>();

   public void add(PartIndex.Holder holder) {
      if (!this.holders.contains(holder)) {
         this.holders.add(holder);
      }
   }

   public void remove(PartIndex.Holder holder) {
      this.holders.remove(holder);
   }

   public int size() {
      return this.holders.size();
   }

   public int partCount() {
      int count = 0;

      for (int i = 0; i < this.holders.size(); i++) {
         count += this.holders.get(i).parts().length;
      }

      return count;
   }

   public <P extends Entity> Collection<P> near(AABB box, Collection<P> all) {
      if (all.size() != this.partCount()) {
         return all;
      } else {
         PartIndex.Holder only = null;
         List<P> out = null;

         for (int i = 0; i < this.holders.size(); i++) {
            PartIndex.Holder holder = this.holders.get(i);
            if (holder.partsUnion().intersects(box)) {
               if (only == null) {
                  only = holder;
               } else {
                  if (out == null) {
                     out = new ArrayList<>();

                     for (PartBody<?> part : only.parts()) {
                        out.add((P)part);
                     }
                  }

                  for (PartBody<?> part : holder.parts()) {
                     out.add((P)part);
                  }
               }
            }
         }

         if (out != null) {
            return out;
         } else {
            return only == null ? List.of() : Arrays.asList((P[])only.parts());
         }
      }
   }

   /** The parts of every body whose parts' union meets {@code box}. */
   public List<PartBody<?>> partsNear(AABB box) {
      List<PartBody<?>> out = new ArrayList<>();
      for (int i = 0; i < this.holders.size(); i++) {
         PartIndex.Holder holder = this.holders.get(i);
         if (holder.partsUnion().intersects(box)) {
            out.addAll(Arrays.asList(holder.parts()));
         }
      }
      return out;
   }

   public static AABB unionOf(PartBody<?>[] parts) {
      AABB union = parts[0].getBoundingBox();

      for (int i = 1; i < parts.length; i++) {
         union = union.minmax(parts[i].getBoundingBox());
      }

      return union;
   }

   public interface Holder {
      PartBody<?>[] parts();

      AABB partsUnion();
   }
}
