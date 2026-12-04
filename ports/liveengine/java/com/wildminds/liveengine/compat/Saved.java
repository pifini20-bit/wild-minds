package com.wildminds.liveengine.compat;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.SavedDataStorage;
import com.wildminds.liveengine.compat.v26.SavedImpl;

public final class Saved {
   private Saved() {
   }

   /** What 1.20's SavedData.save(CompoundTag) was: 26.2 saved data is written through a codec, which calls this. */
   public interface Writable {
      CompoundTag save(CompoundTag tag);
   }

   public static <T extends SavedData & Writable> T getOrCreate(SavedDataStorage storage, String name, Supplier<T> create, Function<CompoundTag, T> load) {
      return SavedImpl.getOrCreate(storage, name, create, load);
   }
}
