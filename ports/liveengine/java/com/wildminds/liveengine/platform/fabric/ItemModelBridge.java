package com.wildminds.liveengine.platform.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.event.ClientEvents;

/**
 * 1.20.1's item properties (ItemProperties.register) and item colours (RegisterColorHandlersEvent.Item), which the engine
 * collects with ClientEvents.ITEM_PROPERTIES and ITEM_COLORS, for 26.2's item models, which read both from data: an
 * item definition names liveengine:item_property (a range_dispatch property: the function registered for the item and
 * name, clamped to 0..1 as 1.20.1's ClampedItemPropertyFunction was) and liveengine:item_color (a tint: the ItemColor
 * registered for the item, called with the tint index). The Dragons port's item definitions are written this way by
 * tools/port/dragons/item_models.py.
 */
final class ItemModelBridge {
   private static final Map<Item, Map<Identifier, ClientServices.ClampedItemPropertyFunction>> PROPERTIES = new IdentityHashMap<>();
   private static final Map<Item, ClientServices.ItemColor> COLORS = new IdentityHashMap<>();

   private ItemModelBridge() {
   }

   /** The model types, before the game reads any item model. */
   static void registerTypes() {
      RangeSelectItemModelProperties.ID_MAPPER.put(Identifier.fromNamespaceAndPath("liveengine", "item_property"), Property.MAP_CODEC);
      ItemTintSources.ID_MAPPER.put(Identifier.fromNamespaceAndPath("liveengine", "item_color"), Tint.MAP_CODEC);
   }

   /** The mods' properties and colours, once every item is registered (Forge's client setup). */
   static void collect() {
      ClientServices.ItemPropertySink properties = (item, name, function) ->
         PROPERTIES.computeIfAbsent(item, i -> new HashMap<>()).put(name, function);
      for (Consumer<ClientServices.ItemPropertySink> l : ClientEvents.ITEM_PROPERTIES.all()) l.accept(properties);
      ClientServices.ItemColorSink colors = (color, items) -> {
         for (ItemLike item : items) COLORS.put(item.asItem(), color);
      };
      for (Consumer<ClientServices.ItemColorSink> l : ClientEvents.ITEM_COLORS.all()) l.accept(colors);
   }

   /** A property 1.20.1 registered for an item in Java; an item without it had none, which no override matched. */
   record Property(Identifier name) implements RangeSelectItemModelProperty {
      static final MapCodec<Property> MAP_CODEC = RecordCodecBuilder.mapCodec(
         i -> i.group(Identifier.CODEC.fieldOf("name").forGetter(Property::name)).apply(i, Property::new));

      @Override
      public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
         Map<Identifier, ClientServices.ClampedItemPropertyFunction> own = PROPERTIES.get(stack.getItem());
         ClientServices.ClampedItemPropertyFunction function = own == null ? null : own.get(this.name);
         if (function == null) {
            return Float.NEGATIVE_INFINITY;
         }
         LivingEntity entity = owner == null ? null : owner.asLivingEntity();
         return Mth.clamp(function.call(stack, level, entity, seed), 0.0F, 1.0F);
      }

      @Override
      public MapCodec<Property> type() {
         return MAP_CODEC;
      }
   }

   /** The colour 1.20.1's ItemColor gave a tint index (-1 for none); 1.20.1 ignored its alpha, 26.2 multiplies by it. */
   record Tint(int index) implements ItemTintSource {
      static final MapCodec<Tint> MAP_CODEC = RecordCodecBuilder.mapCodec(
         i -> i.group(Codec.INT.fieldOf("index").forGetter(Tint::index)).apply(i, Tint::new));

      @Override
      public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
         ClientServices.ItemColor color = COLORS.get(stack.getItem());
         return color == null ? -1 : 0xFF000000 | color.getColor(stack, this.index);
      }

      @Override
      public MapCodec<Tint> type() {
         return MAP_CODEC;
      }
   }
}
