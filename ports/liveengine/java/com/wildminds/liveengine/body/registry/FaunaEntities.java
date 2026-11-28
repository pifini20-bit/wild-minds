package com.wildminds.liveengine.body.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import com.wildminds.liveengine.attack.entity.AttackProjectileEntity;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;

public final class FaunaEntities {
   public static final Registrar<EntityType<?>> ENTITY_TYPES = Services.registries().create(Registries.ENTITY_TYPE, "liveengine");
   public static final RegEntry<EntityType<AttackProjectileEntity>> ATTACK_PROJECTILE = ENTITY_TYPES.register(
      "attack_projectile",
      () -> Builder.<AttackProjectileEntity>of(AttackProjectileEntity::new, MobCategory.MISC)
         .sized(0.5F, 0.5F)
         .updateInterval(1)
         .clientTrackingRange(16)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("liveengine", "attack_projectile")))
   );

   public static void register() {
   }
}
