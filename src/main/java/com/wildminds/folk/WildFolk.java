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
   /** The player whose skin it wears, if it has been given one (a name the clients look up; the game's own profile data). */
   private static final net.minecraft.network.syncher.EntityDataAccessor<net.minecraft.world.item.component.ResolvableProfile> DATA_SKIN =
      net.minecraft.network.syncher.SynchedEntityData.defineId(WildFolk.class, net.minecraft.network.syncher.EntityDataSerializers.RESOLVABLE_PROFILE);
   /** A champion's mask: 0 on only while its sword is drawn, 1 always worn, 2 never. */
   private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_MASK =
      net.minecraft.network.syncher.SynchedEntityData.defineId(WildFolk.class, net.minecraft.network.syncher.EntityDataSerializers.INT);
   /** Whether it has been looked at for a skin of its own (so a skin taken off stays off). */
   private boolean skinned;
   /** A traveller's: the game time it means to move on (unless made welcome); 0 once it has settled (or was never travelling). */
   long leaves;
   /** A traveller who has said hello to whoever it came to (not saved: it says it again another day). */
   boolean greeted;
   boolean saidGoodbye;

   public WildFolk(EntityType<? extends WildFolk> type, Level level) {
      super(type, level);
   }

   @Override
   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DATA_SKIN, net.minecraft.world.item.component.ResolvableProfile.Static.EMPTY);
      builder.define(DATA_MASK, 0);
   }

   /** Its mask: 0 worn with its sword drawn, 1 always, 2 never. */
   public int maskMode() {
      return this.entityData.get(DATA_MASK);
   }

   public void setMaskMode(int mode) {
      this.entityData.set(DATA_MASK, Math.floorMod(mode, 3));
   }

   /** The profile of the player whose skin it wears: empty if it wears one of Wild Minds' own. */
   public net.minecraft.world.item.component.ResolvableProfile skinProfile() {
      return this.entityData.get(DATA_SKIN);
   }

   /** Gives it a player's skin by name; an empty name takes it off (and it is not given another). */
   public void setSkinName(String name) {
      this.skinned = true;
      this.entityData.set(DATA_SKIN, name.isEmpty() ? net.minecraft.world.item.component.ResolvableProfile.Static.EMPTY
         : net.minecraft.world.item.component.ResolvableProfile.createUnresolved(name));
   }

   @Override
   public void tick() {
      super.tick();
      if (!this.skinned && !this.level().isClientSide()) {
         this.skinned = true;
         PlayerSkins.assign(this);
      }
   }

   @Override
   protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
      super.addAdditionalSaveData(output);
      output.putBoolean("WildMindsSkinned", this.skinned);
      if (this.maskMode() != 0) {
         output.putInt("WildMindsMask", this.maskMode());
      }

      if (this.skinProfile().name().isPresent()) {
         output.store("WildMindsSkin", net.minecraft.world.item.component.ResolvableProfile.CODEC, this.skinProfile());
      }
      if (this.leaves > 0L) {
         output.putLong("WildMindsLeaves", this.leaves);
      }
   }

   @Override
   protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
      super.readAdditionalSaveData(input);
      this.skinned = input.getBooleanOr("WildMindsSkinned", false);
      this.setMaskMode(input.getIntOr("WildMindsMask", 0));
      input.read("WildMindsSkin", net.minecraft.world.item.component.ResolvableProfile.CODEC).ifPresent(p -> this.entityData.set(DATA_SKIN, p));
      this.leaves = input.getLongOr("WildMindsLeaves", 0L);
   }

   /** Whether it is passing through (a traveller not yet settled). */
   public boolean travelling() {
      return this.leaves > 0L;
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

   // ---- its voice

   @Override
   protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
      return this.isSleeping() ? null : this.isTrading() ? Voices.TRADE : Voices.AMBIENT;
   }

   @Override
   protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
      return Voices.HURT;
   }

   @Override
   protected net.minecraft.sounds.SoundEvent getDeathSound() {
      return Voices.DEATH;
   }

   @Override
   public net.minecraft.sounds.SoundEvent getNotifyTradeSound() {
      return Voices.YES;
   }

   @Override
   protected net.minecraft.sounds.SoundEvent getTradeUpdatedSound(boolean validTrade) {
      return validTrade ? Voices.YES : Voices.NO;
   }

   @Override
   public void playCelebrateSound() {
      this.makeSound(Voices.CELEBRATE);
   }
}
