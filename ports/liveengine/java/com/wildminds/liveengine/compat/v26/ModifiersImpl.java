package com.wildminds.liveengine.compat.v26;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class ModifiersImpl {
   private ModifiersImpl() {
   }

   public static void scaleFlyingSpeed(LivingEntity body, String name, double share, boolean on) {
      AttributeInstance speed = body.getAttribute(Attributes.FLYING_SPEED);
      if (speed != null) {
         net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("liveengine", name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_"));
         speed.removeModifier(id);
         if (on) {
            speed.addTransientModifier(new AttributeModifier(id, share - 1.0, Operation.ADD_MULTIPLIED_TOTAL));
         }
      }
   }
}
