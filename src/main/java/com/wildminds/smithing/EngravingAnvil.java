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
   public static final net.minecraft.core.particles.SimpleParticleType WISP = effect("engraving_idle");
   public static final net.minecraft.core.particles.SimpleParticleType SEAL = effect("engraving_seal");
   public static final net.minecraft.core.particles.SimpleParticleType FRACTURE = effect("engraving_fracture");

   private static net.minecraft.core.particles.SimpleParticleType effect(String path) {
      return Registry.register(BuiltInRegistries.PARTICLE_TYPE,Identifier.fromNamespaceAndPath("wildminds",path),
         net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple());
   }

   static void init() {
      var item = Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(BLOCK, new Item.Properties()
         .setId(ResourceKey.create(Registries.ITEM, ID)).useBlockDescriptionPrefix()));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out -> out.insertAfter(Items.ANVIL, item));
   }
   @Override public void animateTick(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
      if (random.nextInt(3)==0) level.addParticle(WISP,pos.getX()+.5,pos.getY()+.94,pos.getZ()+.5,0,0,0);
   }

   @Override protected MapCodec<EngravingAnvil> codec() { return CODEC; }
   @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(FACING); }
   @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()); }
   @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return SHAPES.get(state.getValue(FACING)); }
}
