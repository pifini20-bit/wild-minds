package com.wildminds.job;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.List;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PoiHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

/**
 * Wild Minds' own trades, each with its workstation: the baker (bread oven), the carpenter (joinery bench), the
 * beekeeper (honey extractor), the miner (ore sluice) and the lumberjack (chopping block). The miner and the lumberjack
 * bring the village its iron and its wood (Supplies). Each workstation is a job site villagers take up as the
 * game's own are (its point of interest is one of the acquirable job sites); each trade has its own outfit, work sound,
 * and trades at five levels (data/wildminds/trade_set).
 */
public final class Workstations {
   public static final String NS = "wildminds";
   public static final Block BREAD_OVEN = block("bread_oven", BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
      .instrument(NoteBlockInstrument.BASEDRUM).strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s -> 6));
   public static final Block JOINERY_BENCH = block("joinery_bench", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
      .instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD));
   public static final Block HONEY_EXTRACTOR = block("honey_extractor", BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
      .instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD));
   public static final Block ORE_SLUICE = block("ore_sluice", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
      .instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD).noOcclusion());
   public static final Block CHOPPING_BLOCK = block("chopping_block", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
      .instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD));

   /** The champion's: a rack of arms (Wild Folk only, as travellers bring the trade). */
   public static final Block WEAPON_RACK = block("weapon_rack", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
      .instrument(NoteBlockInstrument.BASS).strength(2.5F).sound(SoundType.WOOD).noOcclusion());

   /** The musician's: a stand for the music (Wild Folk only). */
   public static final Block MUSIC_STAND = block("music_stand", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
      .instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).noOcclusion());

   public static final ResourceKey<VillagerProfession> MUSICIAN = key("musician");
   public static final ResourceKey<VillagerProfession> BAKER = key("baker");
   public static final ResourceKey<VillagerProfession> CHAMPION = key("champion");
   public static final ResourceKey<VillagerProfession> CARPENTER = key("carpenter");
   public static final ResourceKey<VillagerProfession> BEEKEEPER = key("beekeeper");
   public static final ResourceKey<VillagerProfession> MINER = key("miner");
   public static final ResourceKey<VillagerProfession> LUMBERJACK = key("lumberjack");

   private Workstations() {
   }

   public static void init() {
      job(BAKER, BREAD_OVEN, SoundEvents.FURNACE_FIRE_CRACKLE, ImmutableSet.of(Items.WHEAT));
      job(CARPENTER, JOINERY_BENCH, SoundEvents.AXE_STRIP, ImmutableSet.of());
      job(BEEKEEPER, HONEY_EXTRACTOR, SoundEvents.BEEHIVE_WORK, ImmutableSet.of());
      job(MINER, ORE_SLUICE, SoundEvents.GRAVEL_HIT, ImmutableSet.of());
      job(LUMBERJACK, CHOPPING_BLOCK, SoundEvents.WOOD_HIT, ImmutableSet.of());
      job(CHAMPION, WEAPON_RACK, SoundEvents.GRINDSTONE_USE, ImmutableSet.of());
      job(MUSICIAN, MUSIC_STAND, SoundEvents.NOTE_BLOCK_HARP.value(), ImmutableSet.of());
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(out ->
         out.insertAfter(Items.LECTERN, BREAD_OVEN, JOINERY_BENCH, HONEY_EXTRACTOR, ORE_SLUICE, CHOPPING_BLOCK, WEAPON_RACK, MUSIC_STAND));
   }

   /** The workstations, in order. */
   public static List<Block> all() {
      return List.of(BREAD_OVEN, JOINERY_BENCH, HONEY_EXTRACTOR, ORE_SLUICE, CHOPPING_BLOCK);
   }

   private static Block block(String name, BlockBehaviour.Properties properties) {
      Identifier id = Identifier.fromNamespaceAndPath(NS, name);
      Block block = Registry.register(BuiltInRegistries.BLOCK, id, new Workstation(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
      Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))
         .useBlockDescriptionPrefix()));
      return block;
   }

   private static ResourceKey<VillagerProfession> key(String name) {
      return ResourceKey.create(Registries.VILLAGER_PROFESSION, Identifier.fromNamespaceAndPath(NS, name));
   }

   /** A trade: its workstation's point of interest (named as the trade, as the game's are), and the trade itself. */
   private static void job(ResourceKey<VillagerProfession> key, Block site, SoundEvent sound, ImmutableSet<Item> wants) {
      Identifier id = key.identifier();
      PoiHelper.register(id, 1, 1, site);
      ResourceKey<PoiType> poi = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, id);
      Int2ObjectMap<ResourceKey<TradeSet>> trades = new Int2ObjectOpenHashMap<>();
      for (int level = 1; level <= 5; level++) {
         trades.put(level, ResourceKey.create(Registries.TRADE_SET, Identifier.fromNamespaceAndPath(NS, id.getPath() + "/level_" + level)));
      }

      Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, key, new VillagerProfession(
         Component.translatable("entity." + id.getNamespace() + ".villager." + id.getPath()),
         h -> h.is(poi), h -> h.is(poi), wants, ImmutableSet.of(), sound, trades));
   }
}
