package com.wildminds.liveengine.compat;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;

/** Synced entity data kinds 26.2 no longer has (1.20.1's compound tag), registered with Fabric's entity data registry. */
public final class DataSerializers {
   public static final EntityDataSerializer<CompoundTag> COMPOUND_TAG = EntityDataSerializer.forValueType(ByteBufCodecs.COMPOUND_TAG);

   static {
      FabricEntityDataRegistry.register(Identifier.fromNamespaceAndPath("liveengine", "compound_tag"), COMPOUND_TAG);
   }

   private DataSerializers() {
   }
}
