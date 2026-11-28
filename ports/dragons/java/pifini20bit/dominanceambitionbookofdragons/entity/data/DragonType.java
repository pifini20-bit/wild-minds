package pifini20bit.dominanceambitionbookofdragons.entity.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;

public enum DragonType {
   NIGHTFURY(() -> (EntityType<? extends Mob>)ModEntities.NIGHTFURY.get()),
   DEADLY_NADDER(() -> (EntityType<? extends Mob>)ModEntities.DEADLYNADDER.get()),
   MONSTROUS_NIGHTMARE(() -> (EntityType<? extends Mob>)ModEntities.MONSTROUSNIGHTMARE.get()),
   GRONCKLE(() -> (EntityType<? extends Mob>)ModEntities.GRONCKLE.get()),
   HIDEOUS_ZIPPLEBACK(() -> (EntityType<? extends Mob>)ModEntities.HIDEOUS_ZIPPLEBACK.get()),
   SKRILL(() -> (EntityType<? extends Mob>)ModEntities.SKRILL.get()),
   WHISPERING_DEATH(() -> (EntityType<? extends Mob>)ModEntities.WHISPERING_DEATH.get()),
   TERRIBLE_TERROR(() -> (EntityType<? extends Mob>)ModEntities.TERRIBLE_TERROR.get()),
   HOBGOBBLER(() -> (EntityType<? extends Mob>)ModEntities.HOBGOBBLER.get(), true),
   SPEED_STINGER(() -> (EntityType<? extends Mob>)ModEntities.SPEED_STINGER.get()),
   DEATHGRIPPER(() -> registered("deathgripper"));

   private final DragonType.EntityTypeSupplier entityTypeSupplier;
   private final boolean secret;
   private final String serializedName = this.name().toLowerCase(Locale.ROOT);

   private DragonType(DragonType.EntityTypeSupplier entityTypeSupplier) {
      this(entityTypeSupplier, false);
   }

   private DragonType(DragonType.EntityTypeSupplier entityTypeSupplier, boolean secret) {
      this.entityTypeSupplier = entityTypeSupplier;
      this.secret = secret;
   }

   public boolean secret() {
      return this.secret;
   }

   public EntityType<? extends Mob> getEntityType() {
      return this.entityTypeSupplier.get();
   }

   public boolean inGame() {
      return this.entityTypeSupplier.get() != null;
   }

   public static List<DragonType> present() {
      List<DragonType> out = new ArrayList<>();

      for (DragonType type : values()) {
         if (type.inGame()) {
            out.add(type);
         }
      }

      return out;
   }

   @Nullable
   private static EntityType<? extends Mob> registered(String path) {
      return (EntityType<? extends Mob>)BuiltInRegistries.ENTITY_TYPE
         .getOptional(ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", path))
         .orElse(null);
   }

   public String getSerializedName() {
      return this.serializedName;
   }

   public static DragonType fromString(String name) {
      for (DragonType type : values()) {
         if (type.getSerializedName().equalsIgnoreCase(name)) {
            return type;
         }
      }

      return NIGHTFURY;
   }

   @FunctionalInterface
   public interface EntityTypeSupplier {
      EntityType<? extends Mob> get();
   }
}
