package pifini20bit.dominanceambitionbookofdragons.block.entity;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import pifini20bit.dominanceambitionbookofdragons.block.ModBlocks;

public class ModBlockEntities {
   public static final Registrar<BlockEntityType<?>> BLOCK_ENTITIES = Services.registries().create(Registries.BLOCK_ENTITY_TYPE, "dominanceambitionbookofdragons");
   public static final RegEntry<BlockEntityType<RoostControllerBlockEntity>> ROOST_CONTROLLER_ENTITY = BLOCK_ENTITIES.register(
      "roost_controller_entity", () -> Builder.of(RoostControllerBlockEntity::new, new Block[]{(Block)ModBlocks.ROOST_CONTROLLER.get()}).build(null)
   );

   public static void register() {
   }
}
