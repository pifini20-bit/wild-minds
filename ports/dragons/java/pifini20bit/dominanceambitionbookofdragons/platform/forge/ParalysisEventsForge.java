package pifini20bit.dominanceambitionbookofdragons.platform.forge;

import com.wildminds.liveengine.platform.Services;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent.Added;
import net.minecraftforge.event.entity.living.MobEffectEvent.Applicable;
import net.minecraftforge.event.entity.living.MobEffectEvent.Expired;
import net.minecraftforge.event.entity.living.MobEffectEvent.Remove;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.Event.Result;
import pifini20bit.dominanceambitionbookofdragons.client.ParalysisInput;
import pifini20bit.dominanceambitionbookofdragons.effect.Paralysis;

public final class ParalysisEventsForge {
   private ParalysisEventsForge() {
   }

   public static void register() {
      IEventBus bus = MinecraftForge.EVENT_BUS;
      bus.addListener(ParalysisEventsForge::onApplicable);
      bus.addListener(ParalysisEventsForge::onAdded);
      bus.addListener(ParalysisEventsForge::onExpired);
      bus.addListener(ParalysisEventsForge::onRemove);
      bus.addListener(ParalysisEventsForge::onJoin);
      bus.addListener(ParalysisEventsForge::onJump);
      bus.addListener(ParalysisEventsForge::onKnockBack);
      bus.addListener(ParalysisEventsForge::onAttacked);
      bus.addListener(ParalysisEventsForge::onAttackEntity);
      bus.addListener(ParalysisEventsForge::onRightClickItem);
      bus.addListener(ParalysisEventsForge::onRightClickBlock);
      bus.addListener(ParalysisEventsForge::onEntityInteract);
      bus.addListener(ParalysisEventsForge::onEntityInteractSpecific);
      bus.addListener(ParalysisEventsForge::onLeftClickBlock);
      if (Services.platform().isClient()) {
         ParalysisEventsForge.Client.register();
      }
   }

   private static void onApplicable(Applicable event) {
      if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance())) {
         if (!Paralysis.mayTake(event.getEntity())) {
            event.setResult(Result.DENY);
         }
      }
   }

   private static void onAdded(Added event) {
      if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance())) {
         Paralysis.take(event.getEntity(), event.getEffectInstance().getDuration());
      }
   }

   private static void onExpired(Expired event) {
      if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance())) {
         Paralysis.release(event.getEntity());
      }
   }

   private static void onRemove(Remove event) {
      if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance())) {
         Paralysis.release(event.getEntity());
      }
   }

   private static void onJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide()) {
         if (Paralysis.sentByParalysed(event.getEntity())) {
            event.setCanceled(true);
         } else if (event.loadedFromDisk() && event.getEntity() instanceof LivingEntity living) {
            Paralysis.releaseIfOver(living);
         }
      }
   }

   private static void onJump(LivingJumpEvent event) {
      if (Paralysis.is(event.getEntity())) {
         Paralysis.stopJump(event.getEntity());
      }
   }

   private static void onKnockBack(LivingKnockBackEvent event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onAttacked(LivingAttackEvent event) {
      if (Paralysis.byParalysed(event.getSource())) {
         event.setCanceled(true);
      }
   }

   private static void onAttackEntity(AttackEntityEvent event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onRightClickItem(RightClickItem event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onRightClickBlock(RightClickBlock event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onEntityInteract(EntityInteract event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onEntityInteractSpecific(EntityInteractSpecific event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static void onLeftClickBlock(LeftClickBlock event) {
      if (Paralysis.is(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   private static final class Client {
      static void register() {
         MinecraftForge.EVENT_BUS.addListener(ParalysisEventsForge.Client::onMovementInput);
      }

      private static void onMovementInput(MovementInputUpdateEvent event) {
         ParalysisInput.still(event.getEntity(), event.getInput());
      }
   }
}
