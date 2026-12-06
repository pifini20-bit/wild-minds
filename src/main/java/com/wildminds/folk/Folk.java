package com.wildminds.folk;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jspecify.annotations.Nullable;

/**
 * The Wild Folk's registration: their type (a player's size), their attributes (a villager's), their spawn egg; and
 * the one test the rest of Wild Minds asks of a creature, whether it is one of them.
 */
public final class Folk {
   public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("wildminds", "wild_folk"));
   public static final EntityType<WildFolk> WILD_FOLK = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
      EntityType.Builder.<WildFolk>of(WildFolk::new, MobCategory.MISC)
         .sized(0.6F, 1.8F)
         .eyeHeight(1.62F)
         .clientTrackingRange(10)
         .build(KEY));
   public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "wild_folk_spawn_egg"));
   public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
      new SpawnEggItem(new Item.Properties().spawnEgg(WILD_FOLK).setId(EGG_KEY)));

   private Folk() {
   }

   public static void init() {
      FabricDefaultAttributeRegistry.register(WILD_FOLK, Villager.createAttributes());
      CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs")))
         .register(out -> out.accept(new ItemStack(SPAWN_EGG)));
   }

   /** Whether {@code e} is one of the Wild Folk (who have Wild Minds' ways; the game's villagers are left as they are). */
   public static boolean is(@Nullable Entity e) {
      return e instanceof WildFolk;
   }

   /** The Wild Folk within {@code box} who pass {@code test}. */
   public static java.util.List<Villager> near(net.minecraft.world.level.EntityGetter level, net.minecraft.world.phys.AABB box,
      java.util.function.Predicate<? super Villager> test) {
      return new java.util.ArrayList<>(level.getEntitiesOfClass(WildFolk.class, box, test::test));
   }
}
