package pifini20bit.dominanceambitionbookofdragons.block.entity;

import com.wildminds.liveengine.roost.RoostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import pifini20bit.dominanceambitionbookofdragons.block.roost.HabitatModule;
import pifini20bit.dominanceambitionbookofdragons.block.roost.ScaleDecorationModule;
import pifini20bit.dominanceambitionbookofdragons.block.roost.StructureFootprintModule;

public class RoostControllerBlockEntity extends RoostBlockEntity {
   public RoostControllerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.ROOST_CONTROLLER_ENTITY.get(), pos, state);
      this.addModule(new HabitatModule());
      this.addModule(new StructureFootprintModule());
      this.addModule(new ScaleDecorationModule());
   }

   public String archetype() {
      return ((HabitatModule)this.module(HabitatModule.class)).archetype();
   }

   protected void upgrade(CompoundTag tag) {
      upgradeOldSave(tag);
   }

   static void upgradeOldSave(CompoundTag tag) {
      CompoundTag modules = tag.getCompoundOrEmpty("Modules");
      if (tag.contains("Archetype")) {
         CompoundTag habitat = modules.getCompoundOrEmpty("habitat");
         habitat.putString("Archetype", tag.getStringOr("Archetype", ""));
         modules.put("habitat", habitat);
      }

      if (tag.contains("BoundsScanDone")) {
         CompoundTag footprint = modules.getCompoundOrEmpty("footprint");
         footprint.putBoolean("Scanned", tag.getBooleanOr("BoundsScanDone", false));
         modules.put("footprint", footprint);
      }

      tag.put("Modules", modules);
      if (!tag.contains("Occupants") && tag.read("OccupantUUID", net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
         CompoundTag occupant = new CompoundTag();
         occupant.store("Id", net.minecraft.core.UUIDUtil.CODEC, tag.read("OccupantUUID", net.minecraft.core.UUIDUtil.CODEC).orElse(null));
         ListTag occupants = new ListTag();
         occupants.add(occupant);
         tag.put("Occupants", occupants);
      }

      if (!tag.contains("FootprintMin") && tag.contains("BoundsMinX")) {
         tag.putLong("FootprintMin", new BlockPos(tag.getIntOr("BoundsMinX", 0), tag.getIntOr("BoundsMinY", 0), tag.getIntOr("BoundsMinZ", 0)).asLong());
         tag.putLong("FootprintMax", new BlockPos(tag.getIntOr("BoundsMaxX", 0), tag.getIntOr("BoundsMaxY", 0), tag.getIntOr("BoundsMaxZ", 0)).asLong());
      }
   }
}
