package com.wildminds.liveengine.body;

import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

public record PartSpec(
   String name,
   String bone,
   @Nullable String toward,
   float width,
   float height,
   float damage,
   boolean head,
   float stretch,
   Vec3 rest,
   boolean walkable,
   Map<ResourceLocation, Float> resist
) {
   public float damageFrom(DamageSource source) {
      float scale = this.damage;

      for (Entry<ResourceLocation, Float> entry : this.resist.entrySet()) {
         if (source.is(TagKey.create(Registries.DAMAGE_TYPE, entry.getKey()))) {
            scale *= entry.getValue();
         }
      }

      return scale;
   }

   public boolean elongated() {
      return this.toward != null && !this.toward.isEmpty();
   }
}
