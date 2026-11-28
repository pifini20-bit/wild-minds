package pifini20bit.dominanceambitionbookofdragons.item;

import java.util.List;
import java.util.function.Supplier;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import pifini20bit.dominanceambitionbookofdragons.block.ModBlocks;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushKind;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.item.custom.BookOfDragonsItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.DragonDebugTameStick;
import pifini20bit.dominanceambitionbookofdragons.item.custom.DragonRoostMapItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.DragonWhistleItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.FireproofScalemailItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PaintballItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PlaceableFireproofScalesItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PlushItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.RattlestaffItem;

public class ModItems {
   public static final Registrar<Item> ITEMS = Services.registries().create(Registries.ITEM, "dominanceambitionbookofdragons");
   public static final RegEntry<Item> RATTLE_STAFF = ITEMS.register("rattlestaff", () -> new RattlestaffItem(new Properties().stacksTo(1)));
   public static final RegEntry<Item> DRAGON_WHISTLE = ITEMS.register("dragon_whistle", () -> new DragonWhistleItem(new Properties().stacksTo(1)));
   public static final RegEntry<Item> BOOK_OF_DRAGONS = ITEMS.register("book_of_dragons", () -> new BookOfDragonsItem(new Properties().stacksTo(1).fireResistant()));
   public static final RegEntry<Item> DEBUG_TAME_STICK = ITEMS.register("debug_tame_stick", () -> new DragonDebugTameStick(new Properties().stacksTo(1)));
   public static final RegEntry<Item> SHEEP_PLUSH = plush("sheep_plush", () -> (EntityType<PlushEntity>)ModEntities.SHEEP_PLUSH.get(), PlushKind.SHEEP);
   public static final RegEntry<Item> FURY_PLUSH = plush("fury_plush", () -> (EntityType<PlushEntity>)ModEntities.FURY_PLUSH.get(), PlushKind.FURY);
   public static final RegEntry<Item> FISH_PLUSH = plush("fish_plush", () -> (EntityType<PlushEntity>)ModEntities.FISH_PLUSH.get(), PlushKind.FISH);
   public static final RegEntry<Item> STEAK_PLUSH = plush("steak_plush", () -> (EntityType<PlushEntity>)ModEntities.STEAK_PLUSH.get(), PlushKind.STEAK);
   public static final RegEntry<Item> BALL_PLUSH = plush("ball_plush", () -> (EntityType<PlushEntity>)ModEntities.BALL_PLUSH.get(), PlushKind.BALL);
   public static final RegEntry<Item> TERROR_PLUSH = plush("terror_plush", () -> (EntityType<PlushEntity>)ModEntities.TERROR_PLUSH.get(), PlushKind.TERROR);
   public static final RegEntry<Item> NIGHTMARE_PLUSH = plush(
      "nightmare_plush", () -> (EntityType<PlushEntity>)ModEntities.NIGHTMARE_PLUSH.get(), PlushKind.NIGHTMARE
   );
   public static final RegEntry<Item> SPEEDSTINGER_PLUSH = plush(
      "speedstinger_plush", () -> (EntityType<PlushEntity>)ModEntities.SPEEDSTINGER_PLUSH.get(), PlushKind.STINGER
   );
   public static final RegEntry<Item> SKRILL_PLUSH = plush("skrill_plush", () -> (EntityType<PlushEntity>)ModEntities.SKRILL_PLUSH.get(), PlushKind.SKRILL);
   public static final RegEntry<Item> GHAST_PLUSH = ModEntities.GHAST_PLUSH == null
      ? null
      : plush("ghast_plush", () -> (EntityType<PlushEntity>)ModEntities.GHAST_PLUSH.get(), PlushKind.GHAST);
   public static final RegEntry<Item> PAINTBALL = ITEMS.register("paintball", () -> new PaintballItem(false, new Properties().stacksTo(16)));
   public static final RegEntry<Item> GLOW_PAINTBALL = ITEMS.register("glow_paintball", () -> new PaintballItem(true, new Properties().stacksTo(16)));
   public static final RegEntry<Item> ADVANCEMENT_ICON = ITEMS.register("advancement_icon", () -> new Item(new Properties().stacksTo(1)));
   public static final RegEntry<Item> CLIFF_ROOST_MAP = ITEMS.register(
      "cliff_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_cliff")),
         "Cliff Roost",
         7372944,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> STRIKE_ROOST_MAP = ITEMS.register(
      "strike_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_strike")),
         "Strike Roost",
         4734347,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> CAVE_ROOST_MAP = ITEMS.register(
      "cave_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_cave")),
         "Cave Roost",
         9127187,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> GLADE_ROOST_MAP = ITEMS.register(
      "glade_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_glade")),
         "Glade Roost",
         2263842,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> WETLAND_ROOST_MAP = ITEMS.register(
      "wetland_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_wetland")),
         "Wetland Roost",
         3050327,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> BARRENS_ROOST_MAP = ITEMS.register(
      "barrens_roost_map",
      () -> new DragonRoostMapItem(
         TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "roost_barrens")),
         "Barrens Roost",
         16729344,
         new Properties().stacksTo(1)
      )
   );
   public static final RegEntry<Item> NIGHTFURY_SCALES = scales(
      "nightfury_scales", () -> (Block)ModBlocks.PLACEABLE_NIGHTFURY_SCALES.get(), DragonType.NIGHTFURY, 2894892
   );
   public static final RegEntry<Item> DEADLYNADDER_SCALES = scales(
      "deadlynadder_scales", () -> (Block)ModBlocks.PLACEABLE_NADDER_SCALES.get(), DragonType.DEADLY_NADDER, 16766720
   );
   public static final RegEntry<Item> MONSTROUSNIGHTMARE_SCALES = scales(
      "monstrousnightmare_scales", () -> (Block)ModBlocks.PLACEABLE_NIGHTMARE_SCALES.get(), DragonType.MONSTROUS_NIGHTMARE, 16729344
   );
   public static final RegEntry<Item> GRONCKLE_SCALES = scales(
      "gronckle_scales", () -> (Block)ModBlocks.PLACEABLE_GRONCKLE_SCALES.get(), DragonType.GRONCKLE, 9127187
   );
   public static final RegEntry<Item> ZIPPLEBACK_SCALES = scales(
      "hideouszippleback_scales", () -> (Block)ModBlocks.PLACEABLE_ZIPPLEBACK_SCALES.get(), DragonType.HIDEOUS_ZIPPLEBACK, 3329330
   );
   public static final RegEntry<Item> SKRILL_SCALES = scales("skrill_scales", () -> (Block)ModBlocks.PLACEABLE_SKRILL_SCALES.get(), DragonType.SKRILL, 9662683);
   public static final RegEntry<Item> WHISPERINGDEATH_SCALES = scales(
      "whisperingdeath_scales", () -> (Block)ModBlocks.PLACEABLE_WHISPERINGDEATH_SCALES.get(), DragonType.WHISPERING_DEATH, 9127187
   );
   public static final RegEntry<Item> TERRIBLE_TERROR_SCALES = scales(
      "terrible_terror_scales", () -> (Block)ModBlocks.PLACEABLE_TERRIBLETERROR_SCALES.get(), DragonType.TERRIBLE_TERROR, 3050327
   );
   public static final RegEntry<Item> HOBGOBBLER_SCALES = scales(
      "hobgobbler_scales", () -> (Block)ModBlocks.PLACEABLE_HOBGOBBLER_SCALES.get(), DragonType.HOBGOBBLER, 7048739
   );
   public static final RegEntry<Item> SPEED_STINGER_SCALES = scales(
      "speed_stinger_scales", () -> (Block)ModBlocks.PLACEABLE_SPEEDSTINGER_SCALES.get(), DragonType.SPEED_STINGER, 16766720
   );
   public static final RegEntry<Item> FIREPROOF_SCALEMAIL = ITEMS.register(
      "fireproof_scalemail", () -> new FireproofScalemailItem(new Properties().stacksTo(16).fireResistant())
   );
   public static final RegEntry<Item> GRONCKLE_IRON = ITEMS.register("gronckle_iron", () -> new Item(new Properties().stacksTo(64)));
   public static final RegEntry<Item> NIGHTFURY_SPAWN_EGG = ITEMS.register(
      "nightfury_spawn_egg", () -> Services.items().spawnEgg(ModEntities.NIGHTFURY, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> DEADLYNADDER_SPAWN_EGG = ITEMS.register(
      "deadlynadder_spawn_egg", () -> Services.items().spawnEgg(ModEntities.DEADLYNADDER, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> MONSTROUSNIGHTMARE_SPAWN_EGG = ITEMS.register(
      "monstrousnightmare_spawn_egg", () -> Services.items().spawnEgg(ModEntities.MONSTROUSNIGHTMARE, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> GRONCKLE_SPAWN_EGG = ITEMS.register(
      "gronckle_spawn_egg", () -> Services.items().spawnEgg(ModEntities.GRONCKLE, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> HIDEOUS_ZIPPLEBACK_SPAWN_EGG = ITEMS.register(
      "hideous_zippleback_spawn_egg", () -> Services.items().spawnEgg(ModEntities.HIDEOUS_ZIPPLEBACK, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> SKRILL_SPAWN_EGG = ITEMS.register(
      "skrill_spawn_egg", () -> Services.items().spawnEgg(ModEntities.SKRILL, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> WHISPERING_DEATH_SPAWN_EGG = ITEMS.register(
      "whispering_death_spawn_egg", () -> Services.items().spawnEgg(ModEntities.WHISPERING_DEATH, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> TERRIBLE_TERROR_SPAWN_EGG = ITEMS.register(
      "terrible_terror_spawn_egg", () -> Services.items().spawnEgg(ModEntities.TERRIBLE_TERROR, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> HOBGOBBLER_SPAWN_EGG = ITEMS.register(
      "hobgobbler_spawn_egg", () -> Services.items().spawnEgg(ModEntities.HOBGOBBLER, 16777215, 16777215, new Properties())
   );
   public static final RegEntry<Item> SPEED_STINGER_SPAWN_EGG = ITEMS.register(
      "speed_stinger_spawn_egg", () -> Services.items().spawnEgg(ModEntities.SPEED_STINGER, 16777215, 16777215, new Properties())
   );
   public static final List<RegEntry<Item>> SPAWN_EGGS = List.of(
      NIGHTFURY_SPAWN_EGG,
      DEADLYNADDER_SPAWN_EGG,
      MONSTROUSNIGHTMARE_SPAWN_EGG,
      GRONCKLE_SPAWN_EGG,
      HIDEOUS_ZIPPLEBACK_SPAWN_EGG,
      SKRILL_SPAWN_EGG,
      WHISPERING_DEATH_SPAWN_EGG,
      TERRIBLE_TERROR_SPAWN_EGG,
      HOBGOBBLER_SPAWN_EGG,
      SPEED_STINGER_SPAWN_EGG
   );

   private static RegEntry<Item> plush(String id, Supplier<EntityType<PlushEntity>> toy, PlushKind kind) {
      return ITEMS.register(id, () -> new PlushItem(toy, kind, new Properties().stacksTo(16)));
   }

   public static RegEntry<Item> scales(String id, Supplier<Block> block, DragonType species, int colour) {
      return ITEMS.register(id, () -> new PlaceableFireproofScalesItem(block.get(), new Properties().stacksTo(64).fireResistant(), species, colour));
   }

   public static void register() {
   }
}
