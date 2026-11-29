package pifini20bit.dominanceambitionbookofdragons.platform.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.living.MobEffectEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import com.wildminds.port.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import pifini20bit.dominanceambitionbookofdragons.effect.Paralysis;

/**
 * Paralysis's hooks (Forge: ParalysisEventsForge) on the NeoForge shim's game events and Fabric's: a paralysed body
 * can't act, jump, be knocked back or hurt by the paralysed; the effect's end (expiry or removal) releases it
 * (mixin/LivingEntityEffectsMixin).
 */
public final class ParalysisEvents {
   private ParalysisEvents() {
   }

   public static void register() {
      IEventBus bus = NeoForge.EVENT_BUS;
      bus.addListener(MobEffectEvent.Applicable.class, event -> {
         if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance()) && !Paralysis.mayTake(event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
         }
      });
      bus.addListener(MobEffectEvent.Added.class, event -> {
         if (!event.getEntity().level().isClientSide() && Paralysis.is(event.getEffectInstance())) {
            Paralysis.take(event.getEntity(), event.getEffectInstance().getDuration());
         }
      });
      bus.addListener(EntityJoinLevelEvent.class, event -> {
         if (!event.getLevel().isClientSide()) {
            if (Paralysis.sentByParalysed(event.getEntity())) {
               event.setCanceled(true);
            } else if (event.loadedFromDisk() && event.getEntity() instanceof LivingEntity living) {
               Paralysis.releaseIfOver(living);
            }
         }
      });
      bus.addListener(LivingJumpEvent.class, event -> {
         if (Paralysis.is(event.getEntity())) Paralysis.stopJump(event.getEntity());
      });
      bus.addListener(LivingKnockBackEvent.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      bus.addListener(LivingIncomingDamageEvent.class, event -> {
         if (Paralysis.byParalysed(event.getSource())) event.setCanceled(true);
      });
      bus.addListener(AttackEntityEvent.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      bus.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      bus.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      bus.addListener(PlayerInteractEvent.EntityInteractSpecific.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      bus.addListener(PlayerInteractEvent.LeftClickBlock.class, event -> {
         if (Paralysis.is(event.getEntity())) event.setCanceled(true);
      });
      UseItemCallback.EVENT.register((player, level, hand) -> Paralysis.is(player) ? InteractionResult.FAIL : InteractionResult.PASS);
      if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
         ParalysisClientEvents.register();
      }
   }
}
