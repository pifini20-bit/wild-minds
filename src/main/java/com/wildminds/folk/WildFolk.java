package com.wildminds.folk;

import com.wildminds.villager.Names;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * One of the Wild Folk: a person, drawn with a player's body and a skin of its own, who has everything Wild Minds gives
 * a villager (a mind, talk, a trade it really works at, family, meals, a say in its village). Under the skin it is still
 * a villager (its day, its job site, its trades), so the game's villager life goes on for it; but the game's own
 * villagers are left as the game has them. The Wild Folk come to the world as travellers (Travelers) and settle where
 * they are made welcome.
 */
public class WildFolk extends Villager {
   public WildFolk(EntityType<? extends WildFolk> type, Level level) {
      super(type, level);
   }

   /** Its name, wherever the game would say "Villager" or its trade. */
   @Override
   protected Component getTypeName() {
      return Component.literal(Names.of(this));
   }

   /** Two of the Wild Folk have one of the Wild Folk: of the land of one of them, as the game's villagers do. */
   @Override
   public @Nullable Villager getBreedOffspring(ServerLevel level, AgeableMob partner) {
      WildFolk baby = Folk.WILD_FOLK.create(level, EntitySpawnReason.BREEDING);
      if (baby == null) {
         return null;
      }

      var type = this.random.nextBoolean() || !(partner instanceof Villager other) ? this.getVillagerData().type() : other.getVillagerData().type();
      baby.setVillagerData(baby.getVillagerData().withType(type));
      baby.finalizeSpawn(level, level.getCurrentDifficultyAt(baby.blockPosition()), EntitySpawnReason.BREEDING, null);
      return baby;
   }

   /** The land it is from, by its biome (the look of its clothes, and its village's style). */
   public static net.minecraft.resources.ResourceKey<VillagerType> landOf(ServerLevel level, net.minecraft.core.BlockPos at) {
      return VillagerType.byBiome(level.getBiome(at));
   }
}
