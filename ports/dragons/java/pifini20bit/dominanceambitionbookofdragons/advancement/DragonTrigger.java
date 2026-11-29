package pifini20bit.dominanceambitionbookofdragons.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.advancements.predicates.ContextAwarePredicate;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;

/**
 * The dragon advancements' trigger ({@code dominanceambitionbookofdragons:dragon}): an event ("tamed", "fed"...),
 * optionally of a dragon type or class, or of one whose favourite foods include one of {@code favorite_food}.
 */
public class DragonTrigger extends SimpleCriterionTrigger<DragonTrigger.TriggerInstance> {
   private static final String ANY = "any";

   @NotNull
   @Override
   public Codec<DragonTrigger.TriggerInstance> codec() {
      return TriggerInstance.CODEC;
   }

   public void trigger(ServerPlayer player, String event, @Nullable String species, @Nullable String dragonClass) {
      Set<String> loves = new HashSet<>();
      SpeciesGameplayProfile profile = species == null ? null : SpeciesGameplayRegistry.getProfile(species);
      if (profile != null) {
         profile.favoriteFoods().forEach(food -> loves.add(food.toString()));
      }

      this.trigger(player, instance -> instance.matches(event, species, dragonClass, loves));
   }

   public record TriggerInstance(Optional<ContextAwarePredicate> player, String event, String dragonType, String dragonClass, List<String> favoriteFood)
      implements SimpleCriterionTrigger.SimpleInstance {
      public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
            ContextAwarePredicate.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
            Codec.STRING.fieldOf("event").forGetter(TriggerInstance::event),
            Codec.STRING.optionalFieldOf("dragon_type", ANY).forGetter(TriggerInstance::dragonType),
            Codec.STRING.optionalFieldOf("dragon_class", ANY).forGetter(TriggerInstance::dragonClass),
            Codec.STRING.listOf().optionalFieldOf("favorite_food", List.of()).forGetter(TriggerInstance::favoriteFood))
         .apply(i, TriggerInstance::new));

      public boolean matches(String event, @Nullable String species, @Nullable String dragonClass, Set<String> loves) {
         if (!this.event.equals(event)) {
            return false;
         } else if (!this.dragonType.equals(ANY) && !this.dragonType.equalsIgnoreCase(species)) {
            return false;
         } else if (!this.favoriteFood.isEmpty() && this.favoriteFood.stream().noneMatch(loves::contains)) {
            return false;
         } else {
            return this.dragonClass.equals(ANY) || this.dragonClass.equalsIgnoreCase(dragonClass);
         }
      }
   }
}
