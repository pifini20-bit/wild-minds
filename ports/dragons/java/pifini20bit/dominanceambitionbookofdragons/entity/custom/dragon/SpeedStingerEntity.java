package pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon;

import com.wildminds.liveengine.anim.clip.ClipPlayer.Layer;
import com.wildminds.liveengine.anim.event.EventRow;
import com.wildminds.liveengine.body.stats.FaunaProfile;
import com.wildminds.liveengine.chassis.FaunaAnimator;
import com.wildminds.liveengine.chassis.FaunaDispatcher;
import com.wildminds.liveengine.chassis.component.FaunaComponentRegistry;
import com.wildminds.liveengine.chassis.component.melee.OmniMeleeAttackHandler;
import com.wildminds.liveengine.fauna.api.ExpressionKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.entity.ability.StingAbility;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;

public class SpeedStingerEntity extends DragonBase {
   private static final String CALL_LAYER = "call";
   private static final String POUNCE_LAYER = "pounce";
   private ExpressionKey heldCall;

   public SpeedStingerEntity(EntityType<? extends TamableAnimal> pEntityType, Level pLevel) {
      super(pEntityType, pLevel);
   }

   public static Builder setAttributes() {
      return DragonBase.createFaunaAttributes();
   }

   protected FaunaProfile buildProfile() {
      return dragonProfile().canFly(false).canBeRidden(false).canJump(true).opensDoors(true).build();
   }

   protected void registerSpeciesComponents(FaunaComponentRegistry registry) {
      registry.register(OmniMeleeAttackHandler.fromGameplay());
      this.setSecondaryAbility(new StingAbility());
   }

   public void express(ExpressionKey key) {
      if (!this.level().isClientSide() && this.hopping() && this.playsOn(key, "call")) {
         this.heldCall = key;
      } else {
         super.express(key);
      }
   }

   public void playClip(String layer, String fullClip) {
      if ("pounce".equals(layer)) {
         this.clearSlot("call");
      }

      super.playClip(layer, fullClip);
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide()) {
         this.clearIfDone("call");
         this.clearIfDone("pounce");
      } else if (this.heldCall != null && !this.hopping()) {
         ExpressionKey key = this.heldCall;
         this.heldCall = null;
         super.express(key);
      }
   }

   private boolean playsOn(ExpressionKey key, String layer) {
      EventRow row = this.animEvents().row(key.key());
      return row != null && layer.equals(row.layer());
   }

   private void clearIfDone(String layer) {
      FaunaAnimator<?> animator = this.getAnimatorOrNull();
      Layer slot = animator == null ? null : animator.player().layer(layer);
      if (slot != null && slot.clip() != null && slot.stopped()) {
         this.clearSlot(layer);
      }
   }

   private void clearSlot(String layer) {
      FaunaDispatcher dispatcher = this.getDispatcher();
      if (dispatcher != null && dispatcher.ready()) {
         dispatcher.cancelSlot(layer);
      }
   }

   @Override
   public DragonType getDragonType() {
      return DragonType.SPEED_STINGER;
   }

   @Override
   public ItemStack getScaleItem() {
      return new ItemStack((ItemLike)ModItems.SPEED_STINGER_SCALES.get());
   }
}
