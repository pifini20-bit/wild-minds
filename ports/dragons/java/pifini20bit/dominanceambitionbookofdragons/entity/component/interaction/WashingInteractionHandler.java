package pifini20bit.dominanceambitionbookofdragons.entity.component.interaction;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import pifini20bit.dominanceambitionbookofdragons.entity.component.Washable;

public class WashingInteractionHandler implements IFaunaInteractionHandler {
   private static final int SPLASHES = 40;

   public InteractionResult handle(FaunaBase dragon, Player player, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && scrubbing(player)) {
         boolean washed = false;

         for (Washable washable : dragon.componentRegistry.getAll(Washable.class)) {
            washed |= washable.wash(player);
         }

         if (washed && dragon.level() instanceof ServerLevel level) {
            level.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.6F, 1.2F);
            level.sendParticles(
               ParticleTypes.SPLASH,
               dragon.getX(),
               dragon.getY() + dragon.getBbHeight() * 0.5,
               dragon.getZ(),
               40,
               dragon.getBbWidth() * 0.4,
               dragon.getBbHeight() * 0.3,
               dragon.getBbWidth() * 0.4,
               0.1
            );
         }

         return washed ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean claims(FaunaBase dragon, Player player, ItemStack stack) {
      return stack.is(Items.SPONGE) && scrubbing(player);
   }

   public static boolean scrubbing(Player player) {
      return player.getMainHandItem().is(Items.SPONGE) && player.getOffhandItem().is(Items.WATER_BUCKET);
   }
}
