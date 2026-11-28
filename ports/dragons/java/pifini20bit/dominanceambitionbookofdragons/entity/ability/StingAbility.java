package pifini20bit.dominanceambitionbookofdragons.entity.ability;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.ability.AbilityMoment;
import com.wildminds.liveengine.chassis.ability.AbstractFaunaAbility;
import com.wildminds.liveengine.chassis.component.melee.CombatReach;
import com.wildminds.liveengine.chassis.component.melee.IMeleeAttackHandler;
import com.wildminds.liveengine.chassis.component.melee.OmniMeleeAttackHandler;
import com.wildminds.liveengine.chassis.component.melee.data.MeleeAttackDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class StingAbility extends AbstractFaunaAbility {
   public static final ResourceLocation STING = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "speed_stinger_sting");
   private static final int STING_WINDUP = 20;
   private static final int FALLBACK_COOLDOWN = 200;
   @Nullable
   private LivingEntity electedAt;
   @Nullable
   private FaunaBase body;
   private final ResourceLocation attack;
   private int lastRest;

   public StingAbility() {
      this(STING);
   }

   public StingAbility(ResourceLocation attack) {
      this.attack = attack;
   }

   public String getId() {
      return "sting";
   }

   public int getCooldownTicks() {
      MeleeAttackDefinition sting = this.definition(this.body);
      if (sting == null) {
         return 200;
      } else {
         return sting.charges().isPresent() && this.lastRest > 0 ? this.lastRest : sting.cooldownTicks();
      }
   }

   public int getCharges(FaunaBase dragon) {
      OmniMeleeAttackHandler jaws = jaws(dragon);
      MeleeAttackDefinition sting = jaws == null ? null : jaws.definitionOf(this.attack);
      return sting != null && !sting.charges().isEmpty() ? jaws.chargesLeft(this.attack) : -1;
   }

   public void onDeactivate(FaunaBase dragon) {
      MeleeAttackDefinition sting = this.definition(dragon);
      OmniMeleeAttackHandler jaws = jaws(dragon);
      if (sting != null && sting.charges().isPresent() && jaws != null) {
         this.lastRest = jaws.remainingCooldown(this.attack);
      }

      super.onDeactivate(dragon);
   }

   public float getExhaustionCost() {
      return 1.0F;
   }

   public String getActivationAnimation() {
      return "";
   }

   public int getAnimationLengthTicks() {
      MeleeAttackDefinition sting = this.definition(this.body);
      return sting == null ? 0 : sting.windupTicks() + sting.activeTicks() + sting.recoveryTicks();
   }

   public boolean canActivate(FaunaBase dragon) {
      OmniMeleeAttackHandler jaws = jaws(dragon);
      return super.canActivate(dragon) && jaws != null && !jaws.isAttacking();
   }

   public void onActivate(FaunaBase dragon, @Nullable Player activator) {
      this.body = dragon;
      OmniMeleeAttackHandler jaws = jaws(dragon);
      LivingEntity at = activator == null ? this.electedAt : null;
      this.electedAt = null;
      if (jaws != null && jaws.attackWith(this.attack, at)) {
         super.onActivate(dragon, activator);
         this.active = true;
      }
   }

   public void onTick(FaunaBase dragon) {
      OmniMeleeAttackHandler jaws = jaws(dragon);
      if (this.active && (jaws == null || !jaws.isAttacking())) {
         this.onDeactivate(dragon);
      }
   }

   public boolean shouldAIActivate(FaunaBase dragon, AbilityMoment moment) {
      LivingEntity target = moment.target();
      if (target == null || !target.isAlive() || moment.spent() || moment.fleeing()) {
         return false;
      } else if (!moment.committedFor(20)) {
         return false;
      } else {
         MeleeAttackDefinition sting = this.definition(dragon);
         if (sting == null) {
            return false;
         } else {
            Vec3 origin = CombatReach.biteOrigin(dragon, target.position());
            double reach = sting.reach() * 0.8;
            if (origin.distanceToSqr(CombatReach.closestPoint(target, origin)) > reach * reach) {
               return false;
            } else {
               this.electedAt = target;
               return true;
            }
         }
      }
   }

   @Nullable
   private static OmniMeleeAttackHandler jaws(@Nullable FaunaBase dragon) {
      if (dragon == null) {
         return null;
      } else {
         return dragon.componentRegistry.get(IMeleeAttackHandler.class) instanceof OmniMeleeAttackHandler handler ? handler : null;
      }
   }

   @Nullable
   private MeleeAttackDefinition definition(@Nullable FaunaBase dragon) {
      OmniMeleeAttackHandler jaws = jaws(dragon);
      return jaws == null ? null : jaws.definitionOf(this.attack);
   }
}
