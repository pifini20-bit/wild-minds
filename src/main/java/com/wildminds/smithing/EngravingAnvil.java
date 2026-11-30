package com.wildminds.smithing;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

public final class EngravingAnvil extends HorizontalDirectionalBlock {
   private static final MapCodec<EngravingAnvil> CODEC = simpleCodec(EngravingAnvil::new);
   private static final Map<Direction,VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
      box(1,0,2,15,3,14), box(3,3,4,13,6,12), box(5,6,5,11,11,11),
      box(1,11,3,15,14,13), box(2,14,3,4,16,11), box(12,14,3,14,16,11)));
   public static final Identifier ID = Identifier.fromNamespaceAndPath("wildminds", "engraving_anvil");
   public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID, new EngravingAnvil(
      BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, ID)).strength(5, 100).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.ANVIL)));

   private EngravingAnvil(Properties properties) {
      super(properties);
      registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
   }
   static void init() {
      var item = Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(BLOCK, new Item.Properties()
         .setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix()));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.insertAfter(Items.ANVIL, item));
   }
   @Override protected MapCodec<EngravingAnvil> codec() { return CODEC; }
   @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING); }
   @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
   @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES.get(state.getValue(FACING)); }
}
