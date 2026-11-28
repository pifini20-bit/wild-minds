package com.wildminds.liveengine.chassis.component;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import com.wildminds.liveengine.chassis.FaunaBase;

public interface IFaunaComponent {
   void onAttach(FaunaBase var1);

   default void serverTick() {
   }

   default void clientTick() {
   }

   default void save(CompoundTag tag) {
   }

   default void load(CompoundTag tag) {
   }

   default void onSyncedDataUpdated(EntityDataAccessor<?> key) {
   }
}
