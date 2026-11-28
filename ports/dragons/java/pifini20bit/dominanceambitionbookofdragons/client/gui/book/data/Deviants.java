package pifini20bit.dominanceambitionbookofdragons.client.gui.book.data;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;
import com.wildminds.liveengine.body.gameplay.VariantGameplay;
import com.wildminds.liveengine.genetics.GeneticsNBT;
import com.wildminds.liveengine.genetics.GeneticsSpawner;
import com.wildminds.liveengine.genetics.GeneticsSpawner.SpawnResult;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfig;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfigRegistry;
import com.wildminds.liveengine.variant.CreatureVariant;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class Deviants {
   private static final Map<ResourceLocation, CompoundTag> LOOKS = new HashMap<>();

   private Deviants() {
   }

   public static Component name(CreatureVariant variant) {
      String name = variant.name();
      return name.isEmpty() ? Component.literal(variant.id().getPath()) : Component.translatableWithFallback(name, name);
   }

   public static UUID portraitId(CreatureVariant variant) {
      return UUID.nameUUIDFromBytes(("variant:" + variant.id()).getBytes(StandardCharsets.UTF_8));
   }

   public static List<Component> differences(CreatureVariant variant, DragonType type) {
      List<Component> lines = new ArrayList<>();
      lines.add(Component.translatable("book.dominanceambitionbookofdragons.variant.of", new Object[]{Component.translatable(type.getEntityType().getDescriptionId())}));
      String species = type.getSerializedName();
      SpeciesGameplayProfile own = SpeciesGameplayRegistry.getProfile(species);
      SpeciesGameplayProfile mine = VariantGameplay.of(variant, species);
      if (own != null && mine != null) {
         if (Math.abs(mine.scale() - own.scale()) > 0.001F) {
            lines.add(Component.translatable("book.dominanceambitionbookofdragons.variant.size", new Object[]{Math.round(mine.scale() / own.scale() * 100.0F)}));
         }

         if (mine.weightClass() != null && mine.weightClass() != own.weightClass()) {
            lines.add(Component.translatable("book.dominanceambitionbookofdragons.label.weight_value", new Object[]{mine.weightClass().name()}));
         }

         if (!mine.melee().equals(own.melee())) {
            lines.add(Component.translatable("book.dominanceambitionbookofdragons.variant.own_attacks"));
         }
      }

      if (variant.profile() != null) {
         lines.add(Component.translatable("book.dominanceambitionbookofdragons.variant.own_mind"));
      }

      return lines;
   }

   public static CompoundTag look(CreatureVariant variant, DragonType type) {
      CompoundTag known = LOOKS.get(variant.id());
      if (known != null) {
         return known;
      } else {
         String species = type.getSerializedName();
         SpeciesGeneticsConfig config = SpeciesGeneticsConfigRegistry.getConfig(species);
         if (config == null) {
            return null;
         } else {
            GeneticsSpawner spawner = new GeneticsSpawner(RandomSource.create(variant.id().toString().hashCode()));
            SpawnResult drawn = spawner.generateWildGenotype(config, species, null, variant.genetics());
            CompoundTag look = GeneticsNBT.save(drawn.genotype, species, drawn.paletteDraws);
            LOOKS.put(variant.id(), look);
            return look;
         }
      }
   }
}
