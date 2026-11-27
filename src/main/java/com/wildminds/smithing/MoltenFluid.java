package com.wildminds.smithing;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/**
 * A molten metal as a fluid, as in Tinkers' Construct: it can be carried in a bucket and poured out, where it flows
 * slowly, like lava, and burns whatever wades in it.
 */
public abstract class MoltenFluid extends FlowingFluid {
   final Molten molten;

   MoltenFluid(Molten molten) {
      this.molten = molten;
   }

   @Override
   public Fluid getFlowing() {
      return Smithing.flowing(this.molten);
   }

   @Override
   public Fluid getSource() {
      return Smithing.still(this.molten);
   }

   @Override
   public Item getBucket() {
      return Smithing.bucket(this.molten);
   }

   @Override
   public boolean isSame(Fluid f) {
      return f == this.getSource() || f == this.getFlowing();
   }

   @Override
   protected boolean canConvertToSource(ServerLevel level) {
      return false;
   }

   @Override
   protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
      level.levelEvent(1501, pos, 0);
   }

   @Override
   protected int getSlopeFindDistance(LevelReader level) {
      return 2;
   }

   @Override
   protected int getDropOff(LevelReader level) {
      return 2;
   }

   @Override
   public int getTickDelay(LevelReader level) {
      return 30;
   }

   @Override
   protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction dir) {
      return false;
   }

   @Override
   protected float getExplosionResistance() {
      return 100.0F;
   }

   @Override
   protected BlockState createLegacyBlock(FluidState state) {
      return Smithing.liquid(this.molten).defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
   }

   @Override
   protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects) {
      if (!entity.fireImmune() && this.molten.temperature >= 600) {
         entity.igniteForSeconds(8.0F);
      }
   }

   @Override
   public Optional<SoundEvent> getPickupSound() {
      return Optional.of(SoundEvents.BUCKET_FILL_LAVA);
   }

   public static class Source extends MoltenFluid {
      public Source(Molten m) {
         super(m);
      }

      @Override
      public int getAmount(FluidState state) {
         return 8;
      }

      @Override
      public boolean isSource(FluidState state) {
         return true;
      }
   }

   public static class Flowing extends MoltenFluid {
      public Flowing(Molten m) {
         super(m);
         this.registerDefaultState(this.getStateDefinition().any().setValue(LEVEL, 7));
      }

      @Override
      protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> b) {
         super.createFluidStateDefinition(b);
         b.add(LEVEL);
      }

      @Override
      public int getAmount(FluidState state) {
         return state.getValue(LEVEL);
      }

      @Override
      public boolean isSource(FluidState state) {
         return false;
      }
   }
}
