package com.otectus.immersivesmithing.registry;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.blockentity.SmithsAnvilBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsForgeBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsGrindstoneBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsTroughBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import com.otectus.immersivesmithing.port.DeferredRegister;
import com.otectus.immersivesmithing.port.ForgeRegistries;
import com.otectus.immersivesmithing.port.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ImmersiveSmithing.MOD_ID);

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<SmithsForgeBlockEntity>> SMITHS_FORGE = BLOCK_ENTITIES.register("smiths_forge",
            () -> FabricBlockEntityTypeBuilder.create(SmithsForgeBlockEntity::new, ModBlocks.SMITHS_FORGE.get()).build());

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<SmithsAnvilBlockEntity>> SMITHS_ANVIL = BLOCK_ENTITIES.register("smiths_anvil",
            () -> FabricBlockEntityTypeBuilder.create(SmithsAnvilBlockEntity::new, ModBlocks.SMITHS_ANVIL.get()).build());

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<SmithsTroughBlockEntity>> SMITHS_TROUGH = BLOCK_ENTITIES.register("smiths_trough",
            () -> FabricBlockEntityTypeBuilder.create(SmithsTroughBlockEntity::new, ModBlocks.SMITHS_TROUGH.get()).build());

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<SmithsGrindstoneBlockEntity>> SMITHS_GRINDSTONE = BLOCK_ENTITIES.register("smiths_grindstone",
            () -> FabricBlockEntityTypeBuilder.create(SmithsGrindstoneBlockEntity::new, ModBlocks.SMITHS_GRINDSTONE.get()).build());

    private ModBlockEntities() {}
}
