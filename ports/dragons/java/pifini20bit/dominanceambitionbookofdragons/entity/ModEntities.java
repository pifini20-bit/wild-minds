package pifini20bit.dominanceambitionbookofdragons.entity;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.HooliganDrifterEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.DeadlynadderEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.GronckleEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HideousZipplebackEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.HobgobblerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.MonstrousnightmareEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.NightfuryEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SkrillEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.SpeedStingerEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.TerribleTerrorEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon.WhisperingDeathEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushKind;
import pifini20bit.dominanceambitionbookofdragons.entity.projectile.PaintballEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.projectile.SpikeProjectile;

public class ModEntities {
   private static final int DRAGON_TRACKING = 16;
   public static final Registrar<EntityType<?>> ENTITY_TYPES = Services.registries().create(Registries.ENTITY_TYPE, "dominanceambitionbookofdragons");
   public static final RegEntry<EntityType<NightfuryEntity>> NIGHTFURY = ENTITY_TYPES.register(
      "nightfury",
      () -> Builder.of(NightfuryEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(0.9F, 1.8F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "nightfury")))
   );
   public static final RegEntry<EntityType<DeadlynadderEntity>> DEADLYNADDER = ENTITY_TYPES.register(
      "deadlynadder",
      () -> Builder.of(DeadlynadderEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(1.8F, 2.8F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "deadlynadder")))
   );
   public static final RegEntry<EntityType<SkrillEntity>> SKRILL = ENTITY_TYPES.register(
      "skrill",
      () -> Builder.of(SkrillEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(1.8F, 2.5F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "skrill")))
   );
   public static final RegEntry<EntityType<MonstrousnightmareEntity>> MONSTROUSNIGHTMARE = ENTITY_TYPES.register(
      "monstrousnightmare",
      () -> Builder.of(MonstrousnightmareEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(1.8F, 2.0F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "monstrousnightmare")))
   );
   public static final RegEntry<EntityType<GronckleEntity>> GRONCKLE = ENTITY_TYPES.register(
      "gronckle",
      () -> Builder.of(GronckleEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(1.8F, 1.8F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "gronckle")))
   );
   public static final RegEntry<EntityType<HideousZipplebackEntity>> HIDEOUS_ZIPPLEBACK = ENTITY_TYPES.register(
      "hideous_zippleback",
      () -> Builder.of(HideousZipplebackEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(1.8F, 1.8F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "hideous_zippleback")))
   );
   public static final RegEntry<EntityType<WhisperingDeathEntity>> WHISPERING_DEATH = ENTITY_TYPES.register(
      "whispering_death",
      () -> Builder.of(WhisperingDeathEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(0.9F, 1.3F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "whispering_death")))
   );
   public static final RegEntry<EntityType<TerribleTerrorEntity>> TERRIBLE_TERROR = ENTITY_TYPES.register(
      "terrible_terror",
      () -> Builder.of(TerribleTerrorEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(0.33F, 0.7F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "terrible_terror")))
   );
   public static final RegEntry<EntityType<HobgobblerEntity>> HOBGOBBLER = ENTITY_TYPES.register(
      "hobgobbler",
      () -> Builder.of(HobgobblerEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(0.8F, 1.1F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "hobgobbler")))
   );
   public static final RegEntry<EntityType<SpeedStingerEntity>> SPEED_STINGER = ENTITY_TYPES.register(
      "speed_stinger",
      () -> Builder.of(SpeedStingerEntity::new, MobCategory.CREATURE)
         .clientTrackingRange(16)
         .sized(0.6F, 1.5F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "speed_stinger")))
   );
   public static final RegEntry<EntityType<HooliganDrifterEntity>> HOOLIGAN_DRIFTER = ENTITY_TYPES.register(
      "hooligan_drifter",
      () -> Builder.of(HooliganDrifterEntity::new, MobCategory.CREATURE)
         .sized(0.6F, 1.95F)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "hooligan_drifter")))
   );
   public static final RegEntry<EntityType<SpikeProjectile>> SPIKE_PROJECTILE = ENTITY_TYPES.register(
      "spike_projectile",
      () -> Builder.<SpikeProjectile>of(SpikeProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(1).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "spike_projectile")))
   );
   public static final RegEntry<EntityType<PaintballEntity>> PAINTBALL = ENTITY_TYPES.register(
      "paintball", () -> Builder.<PaintballEntity>of(PaintballEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", "paintball")))
   );
   public static final RegEntry<EntityType<PlushEntity>> SHEEP_PLUSH = plush(PlushKind.SHEEP);
   public static final RegEntry<EntityType<PlushEntity>> FURY_PLUSH = plush(PlushKind.FURY);
   public static final RegEntry<EntityType<PlushEntity>> FISH_PLUSH = plush(PlushKind.FISH);
   public static final RegEntry<EntityType<PlushEntity>> STEAK_PLUSH = plush(PlushKind.STEAK);
   public static final RegEntry<EntityType<PlushEntity>> BALL_PLUSH = plush(PlushKind.BALL);
   public static final RegEntry<EntityType<PlushEntity>> TERROR_PLUSH = plush(PlushKind.TERROR);
   public static final RegEntry<EntityType<PlushEntity>> NIGHTMARE_PLUSH = plush(PlushKind.NIGHTMARE);
   public static final RegEntry<EntityType<PlushEntity>> SPEEDSTINGER_PLUSH = plush(PlushKind.STINGER);
   public static final RegEntry<EntityType<PlushEntity>> SKRILL_PLUSH = plush(PlushKind.SKRILL);
   public static final RegEntry<EntityType<PlushEntity>> GHAST_PLUSH = Services.platform().isProduction() ? null : plush(PlushKind.GHAST);

   private static RegEntry<EntityType<PlushEntity>> plush(PlushKind kind) {
      return ENTITY_TYPES.register(
         kind.id(),
         () -> Builder.of(PlushEntity::new, MobCategory.MISC)
            .sized(kind.width(), kind.height())
            .fireImmune()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", kind.id())))
      );
   }

   public static void register() {
   }
}
