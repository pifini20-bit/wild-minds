package pifini20bit.dominanceambitionbookofdragons.block.custom;

import javax.annotation.Nullable;
import com.wildminds.liveengine.roost.RoostBlock;
import com.wildminds.liveengine.roost.RoostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import pifini20bit.dominanceambitionbookofdragons.block.entity.ModBlockEntities;
import pifini20bit.dominanceambitionbookofdragons.block.entity.RoostControllerBlockEntity;

public class RoostControllerBlock extends RoostBlock {
   private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);

   public static final com.mojang.serialization.MapCodec<RoostControllerBlock> CODEC = simpleCodec(RoostControllerBlock::new);

   public RoostControllerBlock(Properties properties) {
      super(properties);
   }

   @Override
   protected com.mojang.serialization.MapCodec<? extends RoostControllerBlock> codec() {
      return CODEC;
   }

   protected BlockEntityType<? extends RoostBlockEntity> roostType() {
      return (BlockEntityType<? extends RoostBlockEntity>)ModBlockEntities.ROOST_CONTROLLER_ENTITY.get();
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPE;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new RoostControllerBlockEntity(pos, state);
   }
}
