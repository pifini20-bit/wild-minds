package com.wildminds.liveengine.attack.movement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record WindMod(float carry) implements MovementModifier {
   public static final Codec<WindMod> CODEC = RecordCodecBuilder.create(
      i -> i.group(Codec.FLOAT.optionalFieldOf("carry", 1.0F).forGetter(WindMod::carry)).apply(i, WindMod::new)
   );

   @Override
   public String type() {
      return "wind";
   }

   @Override
   public Vec3 apply(Vec3 velocity, @Nullable Entity entity, int tick) {
      return velocity;
   }

   public static float carryOf(List<MovementModifier> movement) {
      for (MovementModifier mod : movement) {
         if (mod instanceof WindMod wind) {
            return wind.carry();
         }
      }

      return 0.0F;
   }
}
