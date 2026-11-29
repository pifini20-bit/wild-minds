package pifini20bit.dominanceambitionbookofdragons.compat.v20;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class StillnessImpl {
   private StillnessImpl() {
   }

   public static void addTo(MobEffect effect, String key) {
      Operation total = Operation.ADD_MULTIPLIED_TOTAL;
      effect.addAttributeModifier(Attributes.MOVEMENT_SPEED, uuid(key, "movement_speed"), -1.0, total);
      effect.addAttributeModifier(Attributes.FLYING_SPEED, uuid(key, "flying_speed"), -1.0, total);
   }

   private static net.minecraft.resources.Identifier uuid(String key, String attribute) {
      return net.minecraft.resources.Identifier.fromNamespaceAndPath("dominanceambitionbookofdragons", (key + "/" + attribute).toLowerCase(java.util.Locale.ROOT));
   }
}
