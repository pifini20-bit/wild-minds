package com.wildminds.smithing;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Wild Minds' smithing, after Tinkers' Construct (work in progress): tools put together from parts of many materials,
 * each bringing its own stats and trait, with modifiers and levels; the metals melted, alloyed and cast in a smeltery.
 * Here: what is kept on parts and tools, and the items themselves.
 */
public final class Smithing {
   public static final String NS = "wildminds";

   /** A part's material. */
   public static final DataComponentType<String> MATERIAL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("material"),
      DataComponentType.<String>builder().persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
   /** A tool's makings. */
   public static final DataComponentType<ToolData> TOOL_DATA = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("tool"),
      DataComponentType.<ToolData>builder().persistent(ToolData.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(ToolData.CODEC)).build());

   private static final Map<Part, PartItem> PARTS = new EnumMap<>(Part.class);
   private static final Map<ToolType, ModularTool> TOOLS = new EnumMap<>(ToolType.class);
   private static final Map<Material, Item> INGOTS = new EnumMap<>(Material.class);

   private Smithing() {
   }

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath(NS, path);
   }

   private static <T extends Item> T item(String name, java.util.function.Function<Item.Properties, T> make, Item.Properties properties) {
      Identifier id = id(name);
      return Registry.register(BuiltInRegistries.ITEM, id, make.apply(properties.setId(ResourceKey.create(Registries.ITEM, id))));
   }

   /** As the mod starts: what is kept on parts and tools (the items come once their models and recipes are ready). */
   public static void init() {
      java.util.Objects.requireNonNull(TOOL_DATA);
   }

   /** The items, and the table of what melts (not yet called: their models and recipes are still to come). */
   static void items() {
      for (Material m : new Material[]{Material.ROSE_GOLD, Material.AMETHYST_BRONZE, Material.STEEL, Material.SLIMESTEEL}) {
         INGOTS.put(m, item(m.id + "_ingot", Item::new, new Item.Properties()));
      }

      for (Part p : Part.values()) {
         PARTS.put(p, item(p.id, props -> new PartItem(p, props), new Item.Properties()));
      }

      for (ToolType t : ToolType.values()) {
         TOOLS.put(t, item(t.id, props -> new ModularTool(t, props), new Item.Properties().stacksTo(1)));
      }

      Molten.init();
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

   /** Whether {@code s} is a smeltery's heat (a villager smith heats its iron there as at a furnace). */
   public static boolean heat(BlockState s) {
      return false;
   }
}
