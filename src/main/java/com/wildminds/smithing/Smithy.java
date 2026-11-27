package com.wildminds.smithing;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The kinds of smithing block with work in them, and the block entity that does each one's work. */
public enum Smithy {
   CONTROLLER("smeltery_controller", Smeltery::new),
   TANK("seared_tank", SearedTank::new),
   DRAIN("seared_drain", SearedDrain::new),
   FAUCET("seared_faucet", Faucet::new),
   CASTING_TABLE("casting_table", Casting::new),
   CASTING_BASIN("casting_basin", Casting::new),
   PART_BUILDER("part_builder", PartBuilder::new),
   TOOL_STATION("tool_station", ToolStation::new),
   TOOL_FORGE("tool_forge", ToolStation::new),
   FORGE("smiths_forge", Forge::new),
   ANVIL("smithing_anvil", SmithingAnvil::new),
   STONE_ANVIL("stone_anvil", SmithingAnvil::new);

   public final String id;
   private final BiFunction<BlockPos, BlockState, SmithyEntity> make;
   BlockEntityType<SmithyEntity> type;

   Smithy(String id, BiFunction<BlockPos, BlockState, SmithyEntity> make) {
      this.id = id;
      this.make = make;
   }

   SmithyEntity make(BlockPos pos, BlockState state) {
      return this.make.apply(pos, state);
   }

   public BlockEntityType<SmithyEntity> type() {
      return this.type;
   }

   /** The kind of the block at {@code state}, if a smithy. */
   static Smithy of(BlockState state) {
      return state.getBlock() instanceof SmithyBlock b ? b.kind : null;
   }
}
