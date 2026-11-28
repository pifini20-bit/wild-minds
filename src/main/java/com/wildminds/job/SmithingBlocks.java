package com.wildminds.job;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The ported smithing mods' blocks villager smiths work at (Tinkers' Construct's smeltery and anvils, Overgeared's
 * anvils and furnaces, Immersive Smithing's forge and anvil), by id so jobs need none of the ports' classes.
 */
public final class SmithingBlocks {
   private static final Set<Identifier> HEAT = ids("tconstruct:seared_heater", "tconstruct:seared_melter", "tconstruct:smeltery_controller",
      "tconstruct:foundry_controller", "tconstruct:scorched_alloyer", "overgeared:alloy_furnace", "overgeared:casting_furnace",
      "overgeared:nether_alloy_furnace", "immersive_smithing:smiths_forge");
   private static final Set<Identifier> ANVILS = ids("tconstruct:tinkers_anvil", "tconstruct:scorched_anvil", "overgeared:stone_smithing_anvil",
      "overgeared:iron_smithing_anvil", "overgeared:tier_a_smithing_anvil", "overgeared:tier_b_smithing_anvil", "immersive_smithing:smiths_anvil");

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

   private static Set<Identifier> ids(String... ids) {
      return java.util.Arrays.stream(ids).map(Identifier::parse).collect(java.util.stream.Collectors.toUnmodifiableSet());
   }

   private SmithingBlocks() {
   }
}
