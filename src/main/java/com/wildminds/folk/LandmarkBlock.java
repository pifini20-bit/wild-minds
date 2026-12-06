package com.wildminds.folk;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A landmark: a dark metal post with a glowing orb. Placed, it marks a place for the Wild Folk, named as it was at an anvil
 * (else by its kind). Use it to open its naming screen and choose a name and what kind of place it is (cafe, library,
 * park...); sneak and use it to hear what it is.
 */
public class LandmarkBlock extends Block {
   public static final MapCodec<LandmarkBlock> CODEC = simpleCodec(LandmarkBlock::new);
   public static final EnumProperty<Landmarks.Kind> KIND = EnumProperty.create("kind", Landmarks.Kind.class);
   private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);

   public LandmarkBlock(Properties properties) {
      super(properties);
      this.registerDefaultState(this.stateDefinition.any().setValue(KIND, Landmarks.Kind.HOME));
   }

   @Override
   protected MapCodec<? extends Block> codec() {
      return CODEC;
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(KIND);
   }

   @Override
   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return SHAPE;
   }

   @Override
   public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
      return this.defaultBlockState();
   }

   @Override
   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
      super.setPlacedBy(level, pos, state, by, stack);
      if (level instanceof ServerLevel server) {
         Landmarks.Kind kind = state.getValue(KIND);
         String name = stack.getCustomName() != null ? stack.getCustomName().getString() : "the " + kind.label();
         Landmarks.put(server, new Landmarks.Landmark(pos, name, kind));
         if (by instanceof Player p) {
            p.sendOverlayMessage(Component.translatable("block.wildminds.landmark.placed", name, kind.label()));
         }
      }
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!(level instanceof ServerLevel server)) {
         return InteractionResult.SUCCESS;
      }

      Landmarks.Landmark mark = Landmarks.at(server, pos);
      if (player.isShiftKeyDown() || !(player instanceof ServerPlayer sp)) {
         Landmarks.Kind kind = state.getValue(KIND);
         player.sendOverlayMessage(Component.translatable("block.wildminds.landmark.is", mark != null ? mark.name() : "the " + kind.label(), kind.label()));
      } else {
         Landmarks.open(sp, pos, state.getValue(KIND));
      }

      return InteractionResult.SUCCESS;
   }

   @Override
   protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
      super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
      if (!level.getBlockState(pos).is(this)) {
         Landmarks.remove(level, pos);
      }
   }
}
