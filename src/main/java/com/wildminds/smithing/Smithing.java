package com.wildminds.smithing;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/**
 * Wild Minds' smithing: tools put together from parts of many materials, each with its own stats and trait, with
 * modifiers and levels (after Tinkers' Construct); the metals melted, alloyed and cast in a smeltery; and metal forged
 * by hand, heated at a smith's forge, struck on an anvil, quenched and polished, as well as the smith's hand allows
 * (after Immersive Smithing and Overgeared). Here: everything it is made of, put in the game.
 */
public final class Smithing {
   public static final String NS = "wildminds";

   /** A part's material; a tool's makings; a hot piece in tongs; how well a part was made. */
   public static final DataComponentType<String> MATERIAL = component("material",
      DataComponentType.<String>builder().persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
   public static final DataComponentType<ToolData> TOOL_DATA = component("tool",
      DataComponentType.<ToolData>builder().persistent(ToolData.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(ToolData.CODEC)));
   public static final DataComponentType<Workpiece> WORKPIECE = component("workpiece",
      DataComponentType.<Workpiece>builder().persistent(Workpiece.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Workpiece.CODEC)));
   public static final DataComponentType<Grade> GRADE = component("grade",
      DataComponentType.<Grade>builder().persistent(Grade.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Grade.CODEC)));

   public static Block SEARED_BRICKS;
   public static Item GROUT;
   public static Item SEARED_BRICK;
   public static Item BILLET;
   public static Item WOODEN_TONGS;
   public static Item IRON_TONGS;
   private static final Map<Smithy, SmithyBlock> BLOCKS = new EnumMap<>(Smithy.class);
   private static final Map<Part, PartItem> PARTS = new EnumMap<>(Part.class);
   private static final Map<ToolType, ModularTool> TOOLS = new EnumMap<>(ToolType.class);
   private static final Map<Material, Item> INGOTS = new EnumMap<>(Material.class);
   private static final Map<String, CastItem> CASTS = new LinkedHashMap<>();
   private static final List<Item> HAMMERS = new java.util.ArrayList<>();

   private Smithing() {
   }

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(NS, path);
   }

   private static <T> DataComponentType<T> component(String name, DataComponentType.Builder<T> b) {
      return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id(name), b.build());
   }

   private static <T extends Item> T item(String name, java.util.function.Function<Item.Properties, T> make, Item.Properties properties) {
      Identifier id = id(name);
      return Registry.register(BuiltInRegistries.ITEM, id, make.apply(properties.setId(ResourceKey.create(Registries.ITEM, id))));
   }

   private static <B extends Block> B block(String name, java.util.function.Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
      Identifier id = id(name);
      B b = Registry.register(BuiltInRegistries.BLOCK, id, make.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
      item(name, p -> new BlockItem(b, p), new Item.Properties().useBlockDescriptionPrefix());
      return b;
   }

   private static BlockBehaviour.Properties seared() {
      return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM).strength(3.0F, 9.0F)
         .requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_BRICKS);
   }

   public static void init() {
      // the smeltery and casting
      SEARED_BRICKS = block("seared_bricks", Block::new, seared());
      for (Smithy k : Smithy.values()) {
         BlockBehaviour.Properties p = switch (k) {
            case PART_BUILDER, TOOL_STATION -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.5F)
               .sound(SoundType.WOOD);
            case ANVIL -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 1200.0F).requiresCorrectToolForDrops()
               .sound(SoundType.ANVIL).noOcclusion();
            case STONE_ANVIL -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).requiresCorrectToolForDrops()
               .sound(SoundType.STONE).noOcclusion();
            case FORGE -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.STONE)
               .lightLevel(s -> s.getValue(SmithyBlock.LIT) ? 13 : 0);
            case CONTROLLER -> seared().lightLevel(s -> s.getValue(SmithyBlock.LIT) ? 12 : 0);
            case FAUCET, CASTING_TABLE, CASTING_BASIN -> seared().noOcclusion();
            default -> seared();
         };
         SmithyBlock b = block(k.id, props -> new SmithyBlock(k, props), p);
         BLOCKS.put(k, b);
         @SuppressWarnings("unchecked")
         var type = (net.minecraft.world.level.block.entity.BlockEntityType<SmithyEntity>)(Object)Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id(k.id), FabricBlockEntityTypeBuilder.create(k::make, b).build());
         k.type = type;
      }

      GROUT = item("grout", Item::new, new Item.Properties());
      SEARED_BRICK = item("seared_brick", Item::new, new Item.Properties());
      for (Material m : new Material[]{Material.ROSE_GOLD, Material.AMETHYST_BRONZE, Material.STEEL, Material.SLIMESTEEL}) {
         INGOTS.put(m, item(m.id + "_ingot", Item::new, new Item.Properties()));
      }

      for (String shape : List.of("ingot", "nugget")) {
         CASTS.put(shape, item(shape + "_cast", p -> new CastItem(shape, p), new Item.Properties()));
      }

      for (Part p : Part.values()) {
         CASTS.put(p.id, item(p.id + "_cast", props -> new CastItem(p.id, props), new Item.Properties()));
      }

      // parts and tools
      for (Part p : Part.values()) {
         PARTS.put(p, item(p.id, props -> new PartItem(p, props), new Item.Properties()));
      }

      for (ToolType t : ToolType.values()) {
         TOOLS.put(t, item(t.id, props -> new ModularTool(t, props), new Item.Properties().stacksTo(1)));
      }

      // forging by hand
      WOODEN_TONGS = item("wooden_tongs", Tongs::new, new Item.Properties().durability(96));
      IRON_TONGS = item("iron_tongs", Tongs::new, new Item.Properties().durability(512));
      HAMMERS.add(item("stone_smithing_hammer", p -> new SmithingHammer(1, p), new Item.Properties().durability(160)));
      HAMMERS.add(item("iron_smithing_hammer", p -> new SmithingHammer(2, p), new Item.Properties().durability(480)));
      HAMMERS.add(item("steel_smithing_hammer", p -> new SmithingHammer(3, p), new Item.Properties().durability(1200).rarity(Rarity.UNCOMMON)));
      BILLET = item("billet", Item::new, new Item.Properties());

      Molten.init();
      Forging.init();
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Traits::tick);
      Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("smithing"), FabricCreativeModeTab.builder()
         .title(Component.translatable("itemGroup.wildminds.smithing"))
         .icon(() -> new ItemStack(BLOCKS.get(Smithy.CONTROLLER)))
         .displayItems(Smithing::tab)
         .build());
   }

   private static void tab(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output out) {
      out.accept(SEARED_BRICKS);
      for (Smithy k : Smithy.values()) {
         out.accept(BLOCKS.get(k));
      }

      out.accept(GROUT);
      out.accept(SEARED_BRICK);
      out.accept(WOODEN_TONGS);
      out.accept(IRON_TONGS);
      HAMMERS.forEach(out::accept);
      INGOTS.values().forEach(out::accept);
      CASTS.values().forEach(out::accept);
      for (Part p : Part.values()) {
         for (Material m : Material.values()) {
            out.accept(PartItem.of(p, m));
         }
      }

      // a tool of each kind, of each head material (with a wooden handle and a binding of the same)
      for (ToolType t : ToolType.values()) {
         for (Material m : Material.values()) {
            out.accept(Tools.make(t, List.of(m, Material.WOOD, m), params.holders()));
         }
      }
   }

   public static Item ingot(@Nullable Material m) {
      return INGOTS.get(m);
   }

   public static PartItem part(Part p) {
      return PARTS.get(p);
   }

   public static @Nullable Part part(ItemStack s) {
      return s.getItem() instanceof PartItem p ? p.part : null;
   }

   public static ModularTool tool(ToolType t) {
      return TOOLS.get(t);
   }

   public static SmithyBlock block(Smithy k) {
      return BLOCKS.get(k);
   }

   public static CastItem cast(String shape) {
      return CASTS.get(shape);
   }

   /** Whether {@code s} is heat for a villager smith: a burning smith's forge or smeltery. */
   public static boolean heat(BlockState s) {
      return Forge.heat(s) || Smeltery.heat(s);
   }

   /** Whether {@code s} is an anvil of Wild Minds' (villager smiths hammer at them too). */
   public static boolean anvil(BlockState s) {
      return SmithingAnvil.anvil(s);
   }
}
