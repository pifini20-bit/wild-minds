package com.wildminds.guardian;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A ruin's guardian: a stone sentinel kneeling at its post, a statue until someone comes. A player within reach of its
 * sight wakes it (or a blow does): it rises, slowly, the violet in its eyes and the rune on its chest kindling, then
 * stalks them, and brings both fists down on whoever stands in front of it. Left alone a while, it walks back to its post
 * and kneels again. Killed, it falls to its knees and crumbles, and leaves amethyst (the stuff of the engraving anvil's
 * runes) and what else it guarded.
 */
public class RuinGuardian extends Monster {
   private static final EntityDataAccessor<Boolean> DORMANT = SynchedEntityData.defineId(RuinGuardian.class, EntityDataSerializers.BOOLEAN);
   /** Ticks it takes to rise. */
   public static final int WAKE_TICKS = 50;
   /** Ticks of its slam, and the tick of it when its fists land. */
   public static final int ATTACK_TICKS = 26;
   public static final int ATTACK_HIT = 12;
   /** Ticks it takes to crumble. */
   public static final int DEATH_TICKS = 44;
   /** The tick of its fall when what it guarded is left, thrown up out of the rubble. */
   public static final int LOOT_TICK = 36;
   /** Its own stone, and the moss on it: what breaks off it as it rises, strikes and crumbles. */
   static final BlockState BODY = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
   static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
   /** How near a player wakes it. */
   public static final double WAKE_RANGE = 9.0;
   static final byte EVENT_WAKE = 60;
   static final byte EVENT_ATTACK = 4;

   public final AnimationState dormantState = new AnimationState();
   public final AnimationState wakeState = new AnimationState();
   public final AnimationState attackState = new AnimationState();
   public final AnimationState deathState = new AnimationState();
   public int wakeTicks;
   /** How it was killed, kept until it has crumbled: its loot is left then (LOOT_TICK). */
   private DamageSource deathSource;
   public int attackTicks;
   private int idle;
   private @Nullable BlockPos post;

   public RuinGuardian(EntityType<? extends RuinGuardian> type, Level level) {
      super(type, level);
      this.xpReward = 20;
   }

   public static AttributeSupplier.Builder createAttributes() {
      return Monster.createMonsterAttributes()
         .add(Attributes.MAX_HEALTH, 80.0)
         .add(Attributes.MOVEMENT_SPEED, 0.23)
         .add(Attributes.ATTACK_DAMAGE, 11.0)
         .add(Attributes.ARMOR, 10.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.95)
         .add(Attributes.FOLLOW_RANGE, 24.0)
         .add(Attributes.STEP_HEIGHT, 1.0);
   }

   @Override
   protected void defineSynchedData(SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DORMANT, true);
   }

   @Override
   protected void registerGoals() {
      this.goalSelector.addGoal(1, new Slam(this));
      this.goalSelector.addGoal(3, new ReturnToPost(this));
      this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
   }

   public boolean isDormant() {
      return this.entityData.get(DORMANT);
   }

   /** Kneeling at {@code pos}, asleep: where it was set down to guard. */
   public void guard(BlockPos pos) {
      this.post = pos.immutable();
      this.entityData.set(DORMANT, true);
   }

   public @Nullable BlockPos post() {
      return this.post;
   }

   /** It rises: a player came, or something struck it. */
   public void wake() {
      if (!this.isDormant() || this.level().isClientSide()) {
         return;
      }

      this.entityData.set(DORMANT, false);
      this.wakeTicks = WAKE_TICKS;
      this.idle = 0;
      this.level().broadcastEntityEvent(this, EVENT_WAKE);
      this.playSound(SoundEvents.WARDEN_EMERGE, 1.2F, 1.35F);
   }

   /** Dust of the ground it strikes, at a place (the block under it, or stone where there is none). */
   /** {@code n} chips of {@code state} thrown from {@code at}, out by about {@code out} and up by about {@code up} a tick:
    * they arc and fall back under their own weight. */
   void burst(ServerLevel level, Vec3 at, BlockState state, int n, double up, double out) {
      this.burst(level, at, state, n, up, out, false);
   }

   /** As {@link #burst}; {@code away}: thrown only back and to the sides, never toward whatever is in front of it. */
   void burst(ServerLevel level, Vec3 at, BlockState state, int n, double up, double out, boolean away) {
      var chips = new BlockParticleOption(ParticleTypes.BLOCK, state);
      Vec3 front = Vec3.directionFromRotation(0.0F, this.getYRot());
      for (int i = 0; i < n; i++) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         if (away && Math.cos(a) * front.x + Math.sin(a) * front.z > 0.0) {
            a += Math.PI;
         }

         double o = out * (0.4 + this.random.nextDouble() * 0.6);
         level.sendParticles(chips, at.x + Math.cos(a) * 0.3, at.y, at.z + Math.sin(a) * 0.3, 0, Math.cos(a) * o, up * (0.6 + this.random.nextDouble() * 0.6),
            Math.sin(a) * o, 1.0);
      }
   }

   /** A ring of dust of {@code state} thrown up round {@code at} (the dust pillars of a mace's smash: the ground's own
    * colour, not white smoke). */
   void ring(ServerLevel level, Vec3 at, BlockState state, int n, double speed) {
      var dust = new BlockParticleOption(ParticleTypes.DUST_PILLAR, state);
      for (int i = 0; i < n; i++) {
         double a = Math.PI * 2.0 * i / n + this.random.nextDouble() * 0.3;
         double r = 0.4 + this.random.nextDouble() * 0.5;
         level.sendParticles(dust, at.x + Math.cos(a) * r, at.y + 0.05, at.z + Math.sin(a) * r, 0, Math.cos(a) * speed, 0.3 + this.random.nextDouble() * 0.2,
            Math.sin(a) * speed, 1.0);
      }
   }

   BlockState ground(ServerLevel level, Vec3 at) {
      var ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
      return ground.isAir() ? Blocks.STONE_BRICKS.defaultBlockState() : ground;
   }

   void dust(ServerLevel level, Vec3 at, int count, double spread) {
      var ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.2, at.z));
      if (ground.isAir()) {
         ground = Blocks.STONE_BRICKS.defaultBlockState();
      }

      level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, count, spread, 0.05, spread, 0.12);
   }

   /** A place on the ground ahead of it. */
   Vec3 ahead(double distance) {
      return this.position().add(Vec3.directionFromRotation(0.0F, this.getYRot()).scale(distance));
   }

   /** Kneels again at its post, a statue. */
   public void sleep() {
      this.entityData.set(DORMANT, true);
      this.getNavigation().stop();
      this.setTarget(null);
   }

   @Override
   public void tick() {
      super.tick();
      if (this.wakeTicks > 0) {
         this.wakeTicks--;
         if (this.level() instanceof ServerLevel level) {
            int t = WAKE_TICKS - this.wakeTicks;
            Vec3 c = this.position();
            if (t == 8) {
               // (a still moment, then as its head lifts, grit and moss sift off its head and shoulders)
               this.burst(level, c.add(0, 1.9, 0), BODY, 8, 0.08, 0.08);
               this.burst(level, c.add(0, 1.8, 0), MOSS, 6, 0.06, 0.08);
            } else if (t == 19) {
               // (it pushes off the ground: stone and moss shed from its shoulders and back in a mass, and fall; the
               // fists and knees throw up the ground)
               this.burst(level, c.add(0, 1.6, 0), BODY, 26, 0.16, 0.14);
               this.burst(level, c.add(0, 1.7, 0), MOSS, 20, 0.14, 0.14);
               this.dust(level, this.ahead(0.8), 24, 0.6);
               this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
            } else if (t == 31) {
               // (on its feet)
               this.ring(level, c, this.ground(level, c), 8, 0.08);
               this.playSound(SoundEvents.IRON_GOLEM_STEP, 0.8F, 0.5F);
            }
         }
      }

      if (this.attackTicks > 0) {
         this.attackTicks--;
         if (!this.level().isClientSide() && this.attackTicks == ATTACK_TICKS - ATTACK_HIT) {
            this.land();
         }
      }

      if (this.level().isClientSide()) {
         this.dormantState.animateWhen(this.isDormant() && this.wakeTicks == 0 && !this.isDeadOrDying(), this.tickCount);
         this.wakeState.animateWhen(this.wakeTicks > 0, this.tickCount);
         this.attackState.animateWhen(this.attackTicks > 0, this.tickCount);
         this.deathState.animateWhen(this.isDeadOrDying(), this.tickCount);
         return;
      }

      if (this.isDormant()) {
         // (a statue: it keeps its place, and its post is where it kneels)
         if (this.post == null) {
            this.post = this.blockPosition();
         }

         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         if (this.tickCount % 10 == 0) {
            Player near = this.level().getNearestPlayer(this, WAKE_RANGE);
            if (near != null && !near.isCreative() && !near.isSpectator() && this.hasLineOfSight(near)) {
               this.wake();
            }
         }
      }
   }

   /** Its fists land: whoever stands in front of it, within its reach, is struck and thrown up. */
   private void land() {
      LivingEntity target = this.getTarget();
      if (!(this.level() instanceof ServerLevel level)) {
         return;
      }

      // (where the fists land, close in front of its feet: a ring of dust rolling out, a low column of it over the fists,
      // and its own stone and moss knocked off it, all thrown back and to the sides, never up into the eyes of whoever
      // was struck. No explosion puff: at arm's length it would burst in their face and blind them)
      Vec3 at = this.ahead(0.9);
      BlockState ground = this.ground(level, at);
      this.ring(level, at, ground, 24, 0.22);
      var dust = new BlockParticleOption(ParticleTypes.DUST_PILLAR, ground);
      for (int i = 0; i < 8; i++) {
         level.sendParticles(dust, at.x + this.random.nextGaussian() * 0.25, at.y + 0.1, at.z + this.random.nextGaussian() * 0.25, 0,
            this.random.nextGaussian() * 0.03, 0.16 + this.random.nextDouble() * 0.1, this.random.nextGaussian() * 0.03, 1.0);
      }

      this.burst(level, at, BODY, 18, 0.2, 0.22, true);
      this.burst(level, at, MOSS, 10, 0.18, 0.2, true);
      this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.6F);
      this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.6F);
      if (target != null && target.isAlive() && this.distanceToSqr(target) <= reach(target) * reach(target)) {
         if (this.doHurtTarget(level, target)) {
            target.push(0.0, 0.45, 0.0);
            target.hurtMarked = true;
         }
      }
   }

   double reach(LivingEntity target) {
      return 2.6 + target.getBbWidth() * 0.5;
   }

   /** Begins its slam (the fists land halfway through). */
   void slam() {
      this.attackTicks = ATTACK_TICKS;
      this.level().broadcastEntityEvent(this, EVENT_ATTACK);
   }

   @Override
   public void handleEntityEvent(byte id) {
      if (id == EVENT_WAKE) {
         this.wakeTicks = WAKE_TICKS;
      } else if (id == EVENT_ATTACK) {
         this.attackTicks = ATTACK_TICKS;
      } else {
         super.handleEntityEvent(id);
      }
   }

   @Override
   protected void customServerAiStep(ServerLevel level) {
      // (asleep or still rising: it does nothing else)
      if (this.isDormant() || this.wakeTicks > 0) {
         return;
      }

      super.customServerAiStep(level);
   }

   @Override
   public boolean isImmobile() {
      return super.isImmobile() || this.isDormant() || this.wakeTicks > 0;
   }

   @Override
   public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
      if (this.isDormant()) {
         // (stone asleep: half of a blow, and it wakes)
         this.wake();
         return super.hurtServer(level, source, damage * 0.5F);
      }

      return super.hurtServer(level, source, damage);
   }

   @Override
   public boolean isPushable() {
      return !this.isDormant() && super.isPushable();
   }

   @Override
   protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
      // (not at the death blow: what it guarded is left when it has crumbled, LOOT_TICK)
      this.deathSource = source;
   }

   @Override
   public ItemEntity spawnAtLocation(ServerLevel level, ItemStack stack, Vec3 offset) {
      ItemEntity item = super.spawnAtLocation(level, stack, offset);
      if (item != null && this.isDeadOrDying()) {
         // (thrown up out of the rubble where its chest lay, a hop)
         Vec3 at = this.ahead(0.8);
         item.setPos(at.x, this.getY() + 0.4, at.z);
         item.setDeltaMovement(this.random.nextGaussian() * 0.06, 0.28 + this.random.nextDouble() * 0.08, this.random.nextGaussian() * 0.06);
      }

      return item;
   }

   @Override
   protected void tickDeath() {
      // (it staggers, falls to its knees, sways, topples face down, and comes apart: RuinGuardianAnimation.FALL)
      this.deathTime++;
      if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
         if (this.deathTime == 6) {
            // (the stagger: a foot planted back)
            Vec3 c = this.position();
            this.dust(level, c, 8, 0.3);
            this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.6F);
         } else if (this.deathTime == 15) {
            // (the knees hit)
            Vec3 c = this.position();
            this.ring(level, c, this.ground(level, c), 12, 0.14);
            this.burst(level, c, this.ground(level, c), 16, 0.26, 0.16);
            this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.4F, 0.5F);
         } else if (this.deathTime == 31) {
            // (face down: the heaviest hit)
            Vec3 c = this.ahead(1.2);
            this.ring(level, c, this.ground(level, c), 20, 0.24);
            this.burst(level, c, this.ground(level, c), 26, 0.36, 0.22);
            this.burst(level, c, BODY, 14, 0.3, 0.2);
            this.playSound(SoundEvents.STONE_BREAK, 1.4F, 0.5F);
         } else if (this.deathTime > 33 && this.deathTime % 2 == 0) {
            // (it comes apart: chips break off where each piece falls away, the head, the arms, the lintel, and skitter out
            // low along the ground)
            Vec3 c = this.ahead(0.7 + (this.deathTime - 34) * 0.06);
            this.burst(level, c.add(0, 0.15, 0), this.deathTime % 4 == 0 ? MOSS : BODY, 8, 0.05, 0.2);
            this.ring(level, c, BODY, 4, 0.06);
         }

         if (this.deathTime == LOOT_TICK && this.deathSource != null) {
            // (what it guarded, left in the rubble with time to see it before the rubble settles)
            super.dropAllDeathLoot(level, this.deathSource);
            this.deathSource = null;
         }
      }

      if (this.deathTime >= DEATH_TICKS && !this.level().isClientSide() && !this.isRemoved()) {
         if (this.level() instanceof ServerLevel level) {
            Vec3 c = this.ahead(0.8).add(0.0, 0.1, 0.0);
            this.burst(level, c, BODY, 40, 0.08, 0.26);
            this.burst(level, c, MOSS, 20, 0.06, 0.24);
            this.ring(level, c.add(0.0, -0.2, 0.0), this.ground(level, c), 14, 0.12);
         }

         this.playSound(SoundEvents.STONE_BREAK, 1.2F, 0.6F);
         this.remove(Entity.RemovalReason.KILLED);
      }
   }

   @Override
   protected void addAdditionalSaveData(ValueOutput output) {
      super.addAdditionalSaveData(output);
      output.putBoolean("dormant", this.isDormant());
      output.storeNullable("post", BlockPos.CODEC, this.post);
   }

   @Override
   protected void readAdditionalSaveData(ValueInput input) {
      super.readAdditionalSaveData(input);
      this.entityData.set(DORMANT, input.getBooleanOr("dormant", true));
      this.post = input.read("post", BlockPos.CODEC).orElse(null);
   }

   @Override
   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   @Override
   protected @Nullable SoundEvent getAmbientSound() {
      return null;
   }

   @Override
   protected SoundEvent getHurtSound(DamageSource source) {
      return SoundEvents.IRON_GOLEM_HURT;
   }

   @Override
   protected SoundEvent getDeathSound() {
      return SoundEvents.IRON_GOLEM_DEATH;
   }

   @Override
   public float getVoicePitch() {
      return 0.6F;
   }

   @Override
   protected void playStepSound(BlockPos pos, BlockState state) {
      this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 0.7F);
   }

   /** Its fists: walk up to its target and, in reach, bring them down. */
   static final class Slam extends Goal {
      private final RuinGuardian g;
      private int cooldown;

      Slam(RuinGuardian g) {
         this.g = g;
         this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
      }

      @Override
      public boolean canUse() {
         LivingEntity t = this.g.getTarget();
         return !this.g.isDormant() && t != null && t.isAlive();
      }

      @Override
      public void stop() {
         this.g.getNavigation().stop();
      }

      @Override
      public boolean requiresUpdateEveryTick() {
         return true;
      }

      @Override
      public void tick() {
         LivingEntity t = this.g.getTarget();
         if (t == null) {
            return;
         }

         this.g.getLookControl().setLookAt(t, 30.0F, 30.0F);
         this.cooldown = Math.max(0, this.cooldown - 1);
         double d = this.g.distanceToSqr(t);
         double reach = this.g.reach(t);
         if (this.g.attackTicks > 0) {
            this.g.getNavigation().stop();
            return;
         }

         if (d > (reach - 0.4) * (reach - 0.4)) {
            this.g.getNavigation().moveTo(t, 1.0);
         } else if (this.cooldown == 0) {
            this.g.getNavigation().stop();
            this.g.slam();
            this.cooldown = ATTACK_TICKS + 12;
         }
      }
   }

   /** Nothing to fight a good while: back to its post, and kneel. */
   static final class ReturnToPost extends Goal {
      private final RuinGuardian g;

      ReturnToPost(RuinGuardian g) {
         this.g = g;
         this.setFlags(EnumSet.of(Goal.Flag.MOVE));
      }

      @Override
      public boolean canUse() {
         if (this.g.isDormant() || this.g.getTarget() != null) {
            this.g.idle = 0;
            return false;
         }

         return ++this.g.idle > 200 && this.g.post != null;
      }

      @Override
      public void tick() {
         BlockPos p = this.g.post;
         if (p == null) {
            return;
         }

         if (this.g.blockPosition().closerThan(p, 1.5)) {
            this.g.getNavigation().stop();
            this.g.sleep();
         } else {
            this.g.getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.8);
         }
      }
   }
}
