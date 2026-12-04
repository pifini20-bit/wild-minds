package com.wildminds.guardian;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

/** The ruin guardian's registration: its type, its attributes and its spawn egg. */
public final class Guardians {
   public static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("wildminds", "ruin_guardian"));
   public static final EntityType<RuinGuardian> RUIN_GUARDIAN = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
      EntityType.Builder.of(RuinGuardian::new, MobCategory.MONSTER)
         .sized(1.5F, 2.6F)
         .eyeHeight(2.2F)
         .clientTrackingRange(10)
         .build(KEY));
   public static final ResourceKey<Item> EGG_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "ruin_guardian_spawn_egg"));
   public static final Item SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, EGG_KEY,
      new SpawnEggItem(new Item.Properties().spawnEgg(RUIN_GUARDIAN).setId(EGG_KEY)));

   private Guardians() {
   }

   public static void init() {
      FabricDefaultAttributeRegistry.register(RUIN_GUARDIAN, RuinGuardian.createAttributes());
      CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs")))
         .register(out -> out.accept(new ItemStack(SPAWN_EGG)));
   }
}
