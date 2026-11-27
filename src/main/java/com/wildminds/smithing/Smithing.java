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
   public static Block SEARED_STONE;
   public static Block SEARED_COBBLE;
   public static Block SEARED_GLASS;
   /** Lava as it shows in a tank's window. */
   public static Block LAVA_LOOK;
   public static Item GROUT;
   public static Item SEARED_BRICK;
   public static Item BILLET;
   public static Item BLANK_PATTERN;
   public static net.minecraft.world.inventory.MenuType<PartBuilderMenu> PART_BUILDER_MENU;
   public static net.minecraft.world.inventory.MenuType<ToolStationMenu> TOOL_STATION_MENU;
   public static net.minecraft.world.inventory.MenuType<ToolStationMenu> TOOL_FORGE_MENU;
   public static net.minecraft.world.inventory.MenuType<SmelteryMenu> SMELTERY_MENU;
   public static Item WOODEN_TONGS;
   public static Item IRON_TONGS;
   private static final Map<Smithy, SmithyBlock> BLOCKS = new EnumMap<>(Smithy.class);
   private static final Map<Part, PartItem> PARTS = new EnumMap<>(Part.class);
   private static final Map<ToolType, ModularTool> TOOLS = new EnumMap<>(ToolType.class);
   private static final Map<Material, Item> INGOTS = new EnumMap<>(Material.class);
   private static final Map<String, CastItem> CASTS = new LinkedHashMap<>();
   private static final Map<String, CastItem> SAND_CASTS = new LinkedHashMap<>();
   private static final Map<String, CastItem> RED_SAND_CASTS = new LinkedHashMap<>();
   private static final Map<Material, Item> NUGGETS = new EnumMap<>(Material.class);
   private static final Map<Material, Block> STORAGE = new EnumMap<>(Material.class);
   private static final List<Block> DECOR = new java.util.ArrayList<>();
   public static Item BLANK_SAND_CAST;
   public static Item BLANK_RED_SAND_CAST;
   private static final List<Item> HAMMERS = new java.util.ArrayList<>();
   private static final Map<Molten, MoltenFluid> STILL = new EnumMap<>(Molten.class);
   private static final Map<Molten, MoltenFluid> FLOWING = new EnumMap<>(Molten.class);
   private static final Map<Molten, Block> LIQUIDS = new EnumMap<>(Molten.class);
   private static final Map<Molten, Item> BUCKETS = new EnumMap<>(Molten.class);
   private static final Map<Molten, Block> LOOKS = new EnumMap<>(Molten.class);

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

   private static <M extends net.minecraft.world.inventory.AbstractContainerMenu> net.minecraft.world.inventory.MenuType<M> menu(String name,
      net.minecraft.world.inventory.MenuType.MenuSupplier<M> make) {
      return Registry.register(BuiltInRegistries.MENU, id(name), new net.minecraft.world.inventory.MenuType<>(make,
         net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
   }

   public static void init() {
      // the smeltery and casting
      SEARED_BRICKS = block("seared_bricks", Block::new, seared());
      SEARED_STONE = block("seared_stone", Block::new, seared());
      SEARED_COBBLE = block("seared_cobble", Block::new, seared());
      SEARED_GLASS = block("seared_glass", net.minecraft.world.level.block.TransparentBlock::new, seared().noOcclusion().sound(SoundType.GLASS)
         .isViewBlocking((st, l, ps) -> false).isSuffocating((st, l, ps) -> false));
      Identifier lavaLook = id("lava_look");
      LAVA_LOOK = Registry.register(BuiltInRegistries.BLOCK, lavaLook, new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion()
         .lightLevel(st -> 15).noLootTable().setId(ResourceKey.create(Registries.BLOCK, lavaLook))));
      for (Smithy k : Smithy.values()) {
         BlockBehaviour.Properties p = switch (k) {
            case TOOL_FORGE -> seared().strength(5.0F, 9.0F).sound(SoundType.METAL).noOcclusion();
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
      for (Material m : new Material[]{Material.ROSE_GOLD, Material.AMETHYST_BRONZE, Material.STEEL, Material.SLIMESTEEL, Material.PIG_IRON,
         Material.HEPATIZON}) {
         INGOTS.put(m, item(m.id + "_ingot", Item::new, new Item.Properties()));
      }

      List<String> shapes = new java.util.ArrayList<>(List.of("ingot", "nugget"));
      for (Part p : Part.values()) {
         shapes.add(p.id);
      }

      for (String shape : shapes) {
         CASTS.put(shape, item(shape + "_cast", p -> new CastItem(shape, CastItem.Kind.GOLD, p), new Item.Properties()));
         SAND_CASTS.put(shape, item("sand_" + shape + "_cast", p -> new CastItem(shape, CastItem.Kind.SAND, p), new Item.Properties().stacksTo(16)));
         RED_SAND_CASTS.put(shape, item("red_sand_" + shape + "_cast", p -> new CastItem(shape, CastItem.Kind.RED_SAND, p),
            new Item.Properties().stacksTo(16)));
      }

      BLANK_SAND_CAST = item("blank_sand_cast", Item::new, new Item.Properties());
      BLANK_RED_SAND_CAST = item("blank_red_sand_cast", Item::new, new Item.Properties());
      // the alloys' nuggets and blocks
      for (Material m : new Material[]{Material.ROSE_GOLD, Material.AMETHYST_BRONZE, Material.STEEL, Material.SLIMESTEEL, Material.PIG_IRON,
         Material.HEPATIZON}) {
         NUGGETS.put(m, item(m.id + "_nugget", Item::new, new Item.Properties()));
         STORAGE.put(m, block(m.id + "_block", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5.0F, 6.0F)
            .requiresCorrectToolForDrops().sound(SoundType.METAL)));
      }

      // the smeltery's finer stonework, as in Tinkers' Construct
      for (String d : List.of("seared_paver", "seared_tiles", "seared_fancy_bricks", "seared_triangle_bricks")) {
         DECOR.add(block(d, Block::new, seared()));
      }

      for (Block base : List.of(SEARED_BRICKS, SEARED_STONE, SEARED_COBBLE, DECOR.get(0))) {
         String name = BuiltInRegistries.BLOCK.getKey(base).getPath();
         DECOR.add(block(name + "_stairs", p -> new net.minecraft.world.level.block.StairBlock(base.defaultBlockState(), p), seared()));
         DECOR.add(block(name + "_slab", net.minecraft.world.level.block.SlabBlock::new, seared()));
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
      BLANK_PATTERN = item("blank_pattern", Item::new, new Item.Properties());
      PART_BUILDER_MENU = menu("part_builder", PartBuilderMenu::new);
      TOOL_STATION_MENU = menu("tool_station", ToolStationMenu::station);
      TOOL_FORGE_MENU = menu("tool_forge", ToolStationMenu::forge);
      SMELTERY_MENU = menu("smeltery", SmelteryMenu::new);

      // the molten metals: fluids, their blocks and buckets, and how they look pooled (a glowing block for display)
      for (Molten m : Molten.values()) {
         MoltenFluid still = Registry.register(BuiltInRegistries.FLUID, id("molten_" + m.id), new MoltenFluid.Source(m));
         MoltenFluid flowing = Registry.register(BuiltInRegistries.FLUID, id("flowing_molten_" + m.id), new MoltenFluid.Flowing(m));
         STILL.put(m, still);
         FLOWING.put(m, flowing);
         Identifier lid = id("molten_" + m.id);
         LIQUIDS.put(m, Registry.register(BuiltInRegistries.BLOCK, lid, new net.minecraft.world.level.block.LiquidBlock(still,
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).replaceable().noCollision().strength(100.0F).lightLevel(s -> 12)
               .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).noLootTable().liquid()
               .sound(SoundType.EMPTY).setId(ResourceKey.create(Registries.BLOCK, lid)))));
         BUCKETS.put(m, item("molten_" + m.id + "_bucket", p -> new net.minecraft.world.item.BucketItem(still, p),
            new Item.Properties().craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1)));
         Identifier look = id("molten_" + m.id + "_look");
         LOOKS.put(m, Registry.register(BuiltInRegistries.BLOCK, look, new Block(BlockBehaviour.Properties.of().noCollision().noOcclusion()
            .lightLevel(s -> 15).noLootTable().setId(ResourceKey.create(Registries.BLOCK, look)))));
      }

      Molten.init();
      Forging.init();
      // (what melts by its tags is found afresh as the tags are read again)
      net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> Molten.tagsChanged());
      Traits.init();
      Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("smithing"), FabricCreativeModeTab.builder()
         .title(Component.translatable("itemGroup.wildminds.smithing"))
         .icon(() -> new ItemStack(BLOCKS.get(Smithy.CONTROLLER)))
         .displayItems(Smithing::tab)
         .build());
   }

   private static void tab(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output out) {
      out.accept(SEARED_BRICKS);
      out.accept(SEARED_STONE);
      out.accept(SEARED_COBBLE);
      out.accept(SEARED_GLASS);
      for (Smithy k : Smithy.values()) {
         out.accept(BLOCKS.get(k));
      }

      DECOR.forEach(out::accept);
      STORAGE.values().forEach(out::accept);
      out.accept(BLANK_PATTERN);
      out.accept(BLANK_SAND_CAST);
      out.accept(BLANK_RED_SAND_CAST);
      out.accept(GROUT);
      out.accept(SEARED_BRICK);
      out.accept(WOODEN_TONGS);
      out.accept(IRON_TONGS);
      HAMMERS.forEach(out::accept);
      INGOTS.values().forEach(out::accept);
      NUGGETS.values().forEach(out::accept);
      CASTS.values().forEach(out::accept);
      SAND_CASTS.values().forEach(out::accept);
      RED_SAND_CASTS.values().forEach(out::accept);
      for (var e : BUCKETS.entrySet()) {
         if (e.getKey().material == null || e.getKey().material.available()) {
            out.accept(e.getValue());
         }
      }

      // every part in every material to be had, and every tool with its heads of each (handles of wood, bindings of the same)
      for (Part p : Part.values()) {
         for (Material m : Material.values()) {
            if (m.available()) {
               out.accept(PartItem.of(p, m));
            }
         }
      }

      for (ToolType t : ToolType.values()) {
         for (Material m : Material.values()) {
            if (!m.available()) {
               continue;
            }

            List<Material> mats = new java.util.ArrayList<>();
            for (Part p : t.parts) {
               mats.add(p.role == Part.Role.HANDLE ? Material.WOOD : p.role == Part.Role.MAILLE ? Material.IRON : m);
            }

            out.accept(Tools.make(t, mats, params.holders()));
         }
      }
   }

   public static MoltenFluid still(Molten m) {
      return STILL.get(m);
   }

   public static MoltenFluid flowing(Molten m) {
      return FLOWING.get(m);
   }

   public static Block liquid(Molten m) {
      return LIQUIDS.get(m);
   }

   public static Item bucket(Molten m) {
      return BUCKETS.get(m);
   }

   /** How {@code m} looks pooled, poured or cast: its glowing, flowing surface. */
   public static BlockState look(Molten m) {
      Block b = LOOKS.get(m);
      return b == null ? m.look.defaultBlockState() : b.defaultBlockState();
   }

   /** The molten metal a bucket holds, if any. */
   public static @Nullable Molten inBucket(ItemStack s) {
      for (var e : BUCKETS.entrySet()) {
         if (s.is(e.getValue())) {
            return e.getKey();
         }
      }

      return null;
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

   public static Item nugget(Material m) {
      return NUGGETS.get(m);
   }

   public static Item storage(Material m) {
      Block b = STORAGE.get(m);
      return b == null ? null : b.asItem();
   }

   /** Every item Wild Minds' smithing adds (for counting, and for the tests). */
   public static List<Item> items() {
      List<Item> out = new java.util.ArrayList<>();
      for (var id : BuiltInRegistries.ITEM.keySet()) {
         if (id.getNamespace().equals(NS)) {
            out.add(BuiltInRegistries.ITEM.getValue(id));
         }
      }

      return out;
   }

   public static CastItem cast(String shape, CastItem.Kind kind) {
      return switch (kind) {
         case GOLD -> CASTS.get(shape);
         case SAND -> SAND_CASTS.get(shape);
         case RED_SAND -> RED_SAND_CASTS.get(shape);
      };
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
