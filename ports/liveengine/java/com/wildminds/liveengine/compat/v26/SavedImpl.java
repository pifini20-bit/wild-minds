package com.wildminds.liveengine.compat.v26;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import com.wildminds.liveengine.compat.SavedBook;

/** 26.2 saved data has a type with a codec: the engine's books are read from, and written to, a compound tag. */
public final class SavedImpl {
   private SavedImpl() {
   }

   @SuppressWarnings("unchecked")
   public static <T extends SavedData> T getOrCreate(SavedDataStorage storage, String name, Supplier<T> create, Function<CompoundTag, T> load) {
      SavedDataType<T> type = new SavedDataType<>(Identifier.withDefaultNamespace(name), create,
         CompoundTag.CODEC.xmap(load, data -> ((SavedBook) data).save(new CompoundTag())), null);
      return storage.computeIfAbsent(type);
   }
}
