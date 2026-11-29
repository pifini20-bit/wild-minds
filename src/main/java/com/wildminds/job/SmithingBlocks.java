package com.wildminds.job;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Smithing blocks for villager smiths. No ported smithing mods are included; vanilla anvils and furnaces
 * are handled by Forge's tags (BlockTags.ANVIL, etc.) in Steps.java.
 */
public final class SmithingBlocks {
   private static final Set<Identifier> HEAT = Set.of();
   private static final Set<Identifier> ANVILS = Set.of();

   /** A smeltery, melter, forge or furnace of the smithing mods (a lit one, where it can be unlit). */
   public static boolean heat(BlockState s) {
      if (!HEAT.contains(BuiltInRegistries.BLOCK.getKey(s.getBlock()))) {
         return false;
      }
      return !s.hasProperty(BlockStateProperties.LIT) || s.getValue(BlockStateProperties.LIT);
   }

   /** An anvil of the smithing mods. */
   public static boolean anvil(BlockState s) {
      return ANVILS.contains(BuiltInRegistries.BLOCK.getKey(s.getBlock()));
   }

   /** A ported mod's item ({@code namespace:path}); the ports register before Wild Minds' own content. */
   static Item item(String id) {
      return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
   }

   private SmithingBlocks() {
   }
}
