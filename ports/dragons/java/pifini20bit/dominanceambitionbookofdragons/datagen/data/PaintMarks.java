package pifini20bit.dominanceambitionbookofdragons.datagen.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;

public final class PaintMarks {
   public static final int PER_PLAYER = 32;
   private static final String TAKEN_OFF = "taken_off";
   private final Map<UUID, PaintMarks.Mark> marks = new LinkedHashMap<>();
   private final Runnable changed;

   PaintMarks(Runnable changed) {
      this.changed = changed;
   }

   public void painted(UUID dragon, String species, int rgb, boolean glow, long now, long until, UUID painter, double x, double y, double z, String dimension) {
      PaintMarks.Mark mark = this.marks.computeIfAbsent(dragon, PaintMarks.Mark::new);
      mark.species = species;
      mark.rgb = rgb;
      mark.glow = glow;
      mark.paintedAt = now;
      mark.until = until;
      mark.ended = "";
      mark.endedAt = 0L;
      mark.gone = 0L;
      place(mark, x, y, z, dimension);
      mark.painters.remove(painter);
      mark.painters.add(painter);
      this.trim(painter);
      this.changed.run();
   }

   public void moved(UUID dragon, double x, double y, double z, String dimension) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      if (mark != null && mark.on()) {
         place(mark, x, y, z, dimension);
         this.changed.run();
      }
   }

   public void ended(UUID dragon, String why, long now, long keepTicks) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      if (mark != null && mark.on()) {
         if (keepTicks <= 0L) {
            this.marks.remove(dragon);
            this.changed.run();
         } else {
            mark.ended = why;
            mark.endedAt = now;
            mark.gone = now + keepTicks;
            this.changed.run();
         }
      }
   }

   public void forget(UUID dragon, UUID player) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      if (mark != null && mark.painters.remove(player)) {
         if (mark.painters.isEmpty()) {
            this.marks.remove(dragon);
         }

         this.changed.run();
      }
   }

   public void letGo(UUID dragon, UUID player) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      if (mark != null && mark.painters.remove(player)) {
         if (mark.painters.isEmpty()) {
            if (mark.on()) {
               mark.ended = "taken_off";
               mark.gone = mark.until;
            } else {
               this.marks.remove(dragon);
            }
         }

         this.changed.run();
      }
   }

   public boolean takenOff(UUID dragon) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      return mark != null && "taken_off".equals(mark.ended);
   }

   public void tookOff(UUID dragon) {
      if (this.takenOff(dragon)) {
         this.marks.remove(dragon);
         this.changed.run();
      }
   }

   @Nullable
   public PaintMarks.Mark mark(UUID dragon) {
      return this.marks.get(dragon);
   }

   public List<UUID> painters(UUID dragon) {
      PaintMarks.Mark mark = this.marks.get(dragon);
      return mark == null ? List.of() : List.copyOf(mark.painters);
   }

   public List<PaintMarks.Mark> of(UUID player, long now) {
      if (this.marks.values().removeIf(markx -> !markx.on() && now >= markx.gone)) {
         this.changed.run();
      }

      List<PaintMarks.Mark> out = new ArrayList<>();

      for (PaintMarks.Mark mark : this.marks.values()) {
         if (mark.painters.contains(player)) {
            out.add(mark);
         }
      }

      return out;
   }

   private static void place(PaintMarks.Mark mark, double x, double y, double z, String dimension) {
      mark.x = x;
      mark.y = y;
      mark.z = z;
      mark.dimension = dimension;
   }

   private void trim(UUID painter) {
      List<PaintMarks.Mark> followed = new ArrayList<>();

      for (PaintMarks.Mark mark : this.marks.values()) {
         if (mark.painters.contains(painter)) {
            followed.add(mark);
         }
      }

      if (followed.size() > 32) {
         followed.sort(Comparator.comparingLong(markx -> markx.paintedAt));

         for (int i = 0; i < followed.size() - 32; i++) {
            PaintMarks.Mark old = followed.get(i);
            old.painters.remove(painter);
            if (old.painters.isEmpty()) {
               this.marks.remove(old.dragon);
            }
         }
      }
   }

   ListTag save() {
      ListTag list = new ListTag();

      for (PaintMarks.Mark mark : this.marks.values()) {
         CompoundTag tag = new CompoundTag();
         tag.store("Dragon", net.minecraft.core.UUIDUtil.CODEC, mark.dragon);
         tag.putString("Species", mark.species);
         tag.putInt("Rgb", mark.rgb);
         tag.putBoolean("Glow", mark.glow);
         tag.putLong("PaintedAt", mark.paintedAt);
         tag.putLong("Until", mark.until);
         tag.putDouble("X", mark.x);
         tag.putDouble("Y", mark.y);
         tag.putDouble("Z", mark.z);
         tag.putString("Dimension", mark.dimension);
         tag.putString("Ended", mark.ended);
         tag.putLong("EndedAt", mark.endedAt);
         tag.putLong("Gone", mark.gone);
         ListTag painters = new ListTag();

         for (UUID painter : mark.painters) {
            painters.add(new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(painter)));
         }

         tag.put("Painters", painters);
         list.add(tag);
      }

      return list;
   }

   void load(ListTag list) {
      this.marks.clear();

      for (int i = 0; i < list.size(); i++) {
         CompoundTag tag = list.getCompoundOrEmpty(i);
         PaintMarks.Mark mark = new PaintMarks.Mark(tag.read("Dragon", net.minecraft.core.UUIDUtil.CODEC).orElse(null));
         mark.species = tag.getStringOr("Species", "");
         mark.rgb = tag.getIntOr("Rgb", 0);
         mark.glow = tag.getBooleanOr("Glow", false);
         mark.paintedAt = tag.getLongOr("PaintedAt", 0L);
         mark.until = tag.getLongOr("Until", 0L);
         mark.x = tag.getDoubleOr("X", 0.0D);
         mark.y = tag.getDoubleOr("Y", 0.0D);
         mark.z = tag.getDoubleOr("Z", 0.0D);
         mark.dimension = tag.getStringOr("Dimension", "");
         mark.ended = tag.getStringOr("Ended", "");
         mark.endedAt = tag.getLongOr("EndedAt", 0L);
         mark.gone = tag.getLongOr("Gone", 0L);
         ListTag painters = tag.getListOrEmpty("Painters");

         for (int p = 0; p < painters.size(); p++) {
            mark.painters.add(net.minecraft.core.UUIDUtil.uuidFromIntArray(((net.minecraft.nbt.IntArrayTag) (painters.get(p))).getAsIntArray()));
         }

         if (!mark.painters.isEmpty() || "taken_off".equals(mark.ended)) {
            this.marks.put(mark.dragon, mark);
         }
      }
   }

   public static final class Mark {
      public final UUID dragon;
      public String species = "";
      public int rgb;
      public boolean glow;
      public long paintedAt;
      public long until;
      public double x;
      public double y;
      public double z;
      public String dimension = "";
      public String ended = "";
      public long endedAt;
      public long gone;
      public final List<UUID> painters = new ArrayList<>();

      Mark(UUID dragon) {
         this.dragon = dragon;
      }

      public boolean on() {
         return this.ended.isEmpty();
      }
   }
}
