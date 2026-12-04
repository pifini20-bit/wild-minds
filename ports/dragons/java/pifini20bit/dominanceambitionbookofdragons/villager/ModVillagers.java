package pifini20bit.dominanceambitionbookofdragons.villager;

import com.google.common.collect.ImmutableSet;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import pifini20bit.dominanceambitionbookofdragons.block.ModBlocks;

public class ModVillagers {
   public static final Registrar<PoiType> POI_TYPES = Services.registries().create(Registries.POINT_OF_INTEREST_TYPE, "dominanceambitionbookofdragons");
   public static final Registrar<VillagerProfession> VILLAGER_PROFESSIONS = Services.registries()
      .create(Registries.VILLAGER_PROFESSION, "dominanceambitionbookofdragons");
   public static final RegEntry<PoiType> VIKING_POI = POI_TYPES.register(
      "viking_poi", () -> new PoiType(ImmutableSet.copyOf(((Block)ModBlocks.VIKING_ANVIL.get()).getStateDefinition().getPossibleStates()), 1, 1)
   );
   public static final RegEntry<PoiType> ROOST_POI = POI_TYPES.register(
      "roost", () -> new PoiType(ImmutableSet.copyOf(((Block)ModBlocks.ROOST_CONTROLLER.get()).getStateDefinition().getPossibleStates()), 0, 1)
   );
   public static final RegEntry<VillagerProfession> HOOLIGAN = VILLAGER_PROFESSIONS.register(
      "hooligan",
      () -> new VillagerProfession(
         net.minecraft.network.chat.Component.translatable("entity.minecraft.villager.dominanceambitionbookofdragons.hooligan"),
         holder -> holder.value() == VIKING_POI.get(),
         holder -> holder.value() == VIKING_POI.get(),
         ImmutableSet.of(),
         ImmutableSet.of(),
         SoundEvents.VILLAGER_WORK_WEAPONSMITH,
         hooliganTrades()
      )
   );

   /**
    * 1.20.1's VillagerTradesEvent listings (ModForgeEvents.addCustomTrades) are data on 26.2: a trade set for each level
    * (data/dominanceambitionbookofdragons/trade_set/hooligan), two of whose trades are offered, as 1.20.1's
    * Villager.updateTrades offered two of a level's listings.
    */
   private static it.unimi.dsi.fastutil.ints.Int2ObjectMap<net.minecraft.resources.ResourceKey<net.minecraft.world.item.trading.TradeSet>> hooliganTrades() {
      it.unimi.dsi.fastutil.ints.Int2ObjectMap<net.minecraft.resources.ResourceKey<net.minecraft.world.item.trading.TradeSet>> trades =
         new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
      for (int level = 1; level <= 5; level++) {
         trades.put(level, net.minecraft.resources.ResourceKey.create(Registries.TRADE_SET,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "hooligan/level_" + level)));
      }
      return trades;
   }

   public static void register() {
   }
}
