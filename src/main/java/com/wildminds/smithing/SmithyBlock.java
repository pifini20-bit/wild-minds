package com.wildminds.smithing;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Each of the smithing blocks with work in it (the smeltery's controller, tank, drain and faucet, the casting table and
 * basin, the part builder, the tool station, the smith's forge, the anvils): it faces whoever placed it, and passes what
 * is done to it to its block entity (SmithyEntity), which does the work. {@code lit} shows a fire burning; {@code level}
 * a tank's fill.
 */
public class SmithyBlock extends HorizontalDirectionalBlock implements EntityBlock {
   public static final BooleanProperty LIT = BlockStateProperties.LIT;
   public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);

   public final Smithy kind;
   private final MapCodec<SmithyBlock> codec;

   public SmithyBlock(Smithy kind, Properties properties) {
      super(properties);
      this.kind = kind;
      this.codec = simpleCodec(p -> new SmithyBlock(kind, p));
      BlockState s = this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false);
      if (kind == Smithy.TANK) {
         s = s.setValue(LEVEL, 0);
      }

      this.registerDefaultState(s);
   }

   @Override
   protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
      return this.codec;
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
      b.add(FACING, LIT);
      // (made before this block's kind is set: every smithy block could be a tank, as far as its states go)
      b.add(LEVEL);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      // (a faucet faces away from the drain it is put against)
      Direction facing = this.kind == Smithy.FAUCET && context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace()
         : context.getHorizontalDirection().getOpposite();
      return this.defaultBlockState().setValue(FACING, facing);
   }

   @Override
   protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch (this.kind) {
         case FAUCET -> faucet(state.getValue(FACING));
         case CASTING_TABLE -> Shapes.or(box(0, 10, 0, 16, 16, 16), box(0, 0, 0, 4, 10, 4), box(12, 0, 0, 16, 10, 4), box(0, 0, 12, 4, 10, 16),
            box(12, 0, 12, 16, 10, 16));
         case ANVIL, STONE_ANVIL -> Shapes.or(box(2, 0, 2, 14, 4, 14), box(4, 4, 4, 12, 9, 12), box(0, 9, 3, 16, 16, 13));
         case PART_BUILDER, TOOL_STATION -> Shapes.or(box(0, 12, 0, 16, 16, 16), box(2, 0, 2, 14, 12, 14));
         default -> Shapes.block();
      };
   }

   private static VoxelShape faucet(Direction facing) {
      return switch (facing) {
         case SOUTH -> box(4, 4, 0, 12, 10, 10);
         case WEST -> box(6, 4, 4, 16, 10, 12);
         case EAST -> box(0, 4, 4, 10, 10, 12);
         default -> box(4, 4, 6, 12, 10, 16);
      };
   }

   @Override
   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return this.kind.make(pos, state);
   }

   @Override
   public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      if (level.isClientSide()) {
         return null;
      }

      return (l, p, s, be) -> {
         if (be instanceof SmithyEntity e && l instanceof ServerLevel server) {
            e.tick(server);
         }
      };
   }

   @Override
   protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
      BlockHitResult hit) {
      if (!(level.getBlockEntity(pos) instanceof SmithyEntity e)) {
         return InteractionResult.TRY_WITH_EMPTY_HAND;
      }

      if (!(level instanceof ServerLevel server)) {
         return e.claims(stack, player) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
      }

      return e.use(server, player, hand, stack, hit) ? InteractionResult.SUCCESS_SERVER : InteractionResult.TRY_WITH_EMPTY_HAND;
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!(level.getBlockEntity(pos) instanceof SmithyEntity e) || !player.getMainHandItem().isEmpty()) {
         return InteractionResult.PASS;
      }

      if (!(level instanceof ServerLevel server)) {
         return InteractionResult.SUCCESS;
      }

      return e.use(server, player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
   }

   @Override
   protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moving) {
      super.neighborChanged(state, level, pos, block, orientation, moving);
      if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof SmithyEntity e) {
         e.powered(server, level.hasNeighborSignal(pos));
      }
   }
}
