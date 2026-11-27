package com.wildminds.job;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * A workstation of one of Wild Minds' own trades (Workstations): a block that faces whoever placed it, which a
 * villager without a trade takes up as its work. The bread oven smokes a little from its chimney; the honey extractor
 * drips.
 */
public class Workstation extends HorizontalDirectionalBlock {
   public static final MapCodec<Workstation> CODEC = simpleCodec(Workstation::new);

   public Workstation(Properties properties) {
      super(properties);
      this.registerDefaultState(this.stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
   }

   @Override
   protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
      return CODEC;
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(FACING);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   /** Quarter turns from north, as the block's model is turned for {@code facing}. */
   static int turns(net.minecraft.core.Direction facing) {
      return switch (facing) {
         case EAST -> 1;
         case SOUTH -> 2;
         case WEST -> 3;
         default -> 0;
      };
   }

   @Override
   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
      if (this == Workstations.BREAD_OVEN && random.nextInt(3) == 0) {
         // from its chimney, at its back corner (the model's corner, turned as the block faces)
         double dx = 0.25;
         double dz = 0.25;
         for (int i = 0; i < turns(state.getValue(FACING)); i++) {
            double t = dx;
            dx = -dz;
            dz = t;
         }

         level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5 + dx, pos.getY() + 1.35, pos.getZ() + 0.5 + dz, 0.0, 0.04, 0.0);
      } else if (this == Workstations.HONEY_EXTRACTOR && random.nextInt(6) == 0) {
         level.addParticle(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.1,
            pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.0, 0.0);
      } else if (this == Workstations.ORE_SLUICE && random.nextInt(4) == 0) {
         level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.92,
            pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.0, 0.0);
      }
   }
}
