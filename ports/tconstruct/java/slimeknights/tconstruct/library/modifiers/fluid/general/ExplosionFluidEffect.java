package slimeknights.tconstruct.library.modifiers.fluid.general;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.errorprone.annotations.CheckReturnValue;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Explosion.BlockInteraction;
import com.wildminds.port.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.primitive.BooleanLoadable;
import slimeknights.mantle.data.loadable.primitive.EnumLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.common.TinkerDamageTypes;
import slimeknights.tconstruct.library.json.LevelingValue;
import slimeknights.tconstruct.library.modifiers.fluid.EffectLevel;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffect;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectContext;
import slimeknights.tconstruct.library.modifiers.fluid.entity.DamageFluidEffect.DamageTypePair;
import slimeknights.tconstruct.library.utils.CustomExplosion;

/**
 * Fluid effect that simply explodes
 */
public record ExplosionFluidEffect(LevelingValue radius, LevelingValue damage, LevelingValue knockback, boolean placeFire, Explosion.BlockInteraction blockInteraction) implements FluidEffect<FluidEffectContext> {
  public static final RecordLoadable<ExplosionFluidEffect> LOADER = RecordLoadable.create(LevelingValue.LOADABLE.requiredField("radius", ExplosionFluidEffect::radius), LevelingValue.LOADABLE.requiredField("damage", ExplosionFluidEffect::damage), LevelingValue.LOADABLE.defaultField("knockback", LevelingValue.flat(1), true, ExplosionFluidEffect::knockback), BooleanLoadable.INSTANCE.defaultField("place_fire", false, ExplosionFluidEffect::placeFire), new EnumLoadable<>(Explosion.BlockInteraction.class).requiredField("block_interaction", ExplosionFluidEffect::blockInteraction), ExplosionFluidEffect::new);

  /**
   * Use the builder via {@link #radius(float, float)}, directly calling the constructor is subject to break when we add new features.
   */
  @Internal
  public ExplosionFluidEffect {
  }

  /**
   * Creates a new builder instance
   */
  public static Builder radius(float flat, float perLevel) {
    return new Builder(new LevelingValue(flat, perLevel));
  }

  @Override
  public RecordLoadable<? extends FluidEffect<FluidEffectContext>> getLoader() {
    return LOADER;
  }

  @Override
  public float apply(FluidStack fluid, EffectLevel level, FluidEffectContext context, com.wildminds.port.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction action) {
    // if nothing scales, charge 1 level. If anything scales, scale it
    boolean isFlat = radius.isFlat() && damage.isFlat() && knockback.isFlat();
    if (isFlat && !level.isFull()) {
      return 0;
    }
    float value = level.value();
    float radius = this.radius.computeForScale(value);
    if (radius < 0.5F) {
      return 0;
    }
    if (action.execute() && context.getLevel() instanceof net.minecraft.server.level.ServerLevel world) {
      // select the damage source based on the entities and whether we want difficulty scaling
      Entity cause = context.getEntity();
      DamageTypePair damageType = (cause != null ? TinkerDamageTypes.MOB_EXPLOSION : TinkerDamageTypes.EXPLOSION);
      Projectile projectile = context.getProjectile();
      DamageSource damageSource;
      if (projectile != null) {
        damageSource = TinkerDamageTypes.source(world.registryAccess(), damageType.ranged(), projectile, cause);
      } else {
        damageSource = TinkerDamageTypes.source(world.registryAccess(), damageType.melee(), cause, cause);
      }
      // create the explosion
      boolean breakRestricted = context.breakRestricted();
      
      // source is projectile, if null set no source to prevent the user from being immune to the explosion
      new CustomExplosion(world, context.getLocation(), radius, projectile, null, damage.computeForScale(value), damageSource, knockback.computeForScale(value), null, placeFire && !breakRestricted, breakRestricted ? Explosion.BlockInteraction.KEEP : blockInteraction, true).handleServer();
    }
    return isFlat ? 1 : level.value();
  }

  // API
  @CanIgnoreReturnValue
  @SuppressWarnings("unused")
  public static class Builder {
    /**
     * Explosion distance from target
     */
    private final LevelingValue radius;
    /**
     * Explosion damage multiplier for entities
     */
    private LevelingValue damage = LevelingValue.flat(0);
    /**
     * Explosion knockback multiplier for entities
     */
    private LevelingValue knockback = LevelingValue.flat(1.0F);
    /**
     * If true, explosion places fires
     */
    private boolean placeFire = false;
    /**
     * Behavior of explosion against blocks
     */
    private BlockInteraction blockInteraction = BlockInteraction.DESTROY_WITH_DECAY;

    /**
     * Sets the explosion not damage blocks
     */
    public Builder ignoreBlocks() {
      return blockInteraction(BlockInteraction.KEEP);
    }

    /**
     * Sets the explosion to drop all blocks
     */
    public Builder noBlockDecay() {
      return blockInteraction(BlockInteraction.DESTROY);
    }

    /**
     * Sets this to place fire
     */
    public Builder placeFire() {
      return placeFire(true);
    }

    /**
     * Builds the final effect
     */
    @CheckReturnValue
    public ExplosionFluidEffect build() {
      return new ExplosionFluidEffect(radius, damage, knockback, placeFire, blockInteraction);
    }

    /**
     * Creates a new {@code Builder} instance.
     *
     * @param radius Explosion distance from target
     */
    private Builder(final LevelingValue radius) {
      this.radius = radius;
    }

    /**
     * Explosion damage multiplier for entities
     * @return {@code this}.
     */
    public ExplosionFluidEffect.Builder damage(final LevelingValue damage) {
      this.damage = damage;
      return this;
    }

    /**
     * Explosion knockback multiplier for entities
     * @return {@code this}.
     */
    public ExplosionFluidEffect.Builder knockback(final LevelingValue knockback) {
      this.knockback = knockback;
      return this;
    }

    /**
     * If true, explosion places fires
     * @return {@code this}.
     */
    public ExplosionFluidEffect.Builder placeFire(final boolean placeFire) {
      this.placeFire = placeFire;
      return this;
    }

    /**
     * Behavior of explosion against blocks
     * @return {@code this}.
     */
    public ExplosionFluidEffect.Builder blockInteraction(final BlockInteraction blockInteraction) {
      this.blockInteraction = blockInteraction;
      return this;
    }
  }

  @Override
  public Component getDescription(RegistryAccess registryAccess) {
    return FluidEffect.makeTranslation(getLoader(), radius.compute(1));
  }
}
