package pifini20bit.dominanceambitionbookofdragons.entity.component.interaction;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile.SpeciesChannel;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import com.wildminds.liveengine.fauna.know.SocialBookTuning;
import com.wildminds.liveengine.fauna.know.Courtship.Act;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public class SpeciesChannelInteractionHandler implements IFaunaInteractionHandler {
   private final Map<UUID, Long> lastUse = new HashMap<>();

   public InteractionResult handle(FaunaBase dragon, Player player, InteractionHand hand) {
      SpeciesChannel channel = dragon instanceof DragonBase d ? d.speciesChannel() : null;
      if (channel == null) {
         return InteractionResult.PASS;
      } else {
         ItemStack stack = player.getItemInHand(hand);
         if (stack.isEmpty() || !channel.match().test(dragon, player)) {
            return InteractionResult.PASS;
         } else if (!dragon.isTame()) {
            return InteractionResult.PASS;
         } else {
            long now = dragon.level().getGameTime();
            Long last = this.lastUse.get(player.getUUID());
            if (last != null && now - last < channel.cooldown()) {
               return InteractionResult.CONSUME;
            } else {
               this.lastUse.put(player.getUUID(), now);
               award(dragon, player, channel, now);
               dragon.level().broadcastEntityEvent(dragon, (byte)7);
               return InteractionResult.SUCCESS;
            }
         }
      }
   }

   private static void award(FaunaBase dragon, Player player, SpeciesChannel channel, long now) {
      dragon.kept(player.getUUID(), Act.GIFT, 1.0F / (1.0F + repeatsFor(dragon, player)));
   }

   private static int repeatsFor(FaunaBase dragon, Player player) {
      if (dragon.faunaMind() == null) {
         return 0;
      } else {
         float familiarity = dragon.faunaMind().knowledge().social().of(player.getUUID()).familiarity();
         return Math.round(familiarity / SocialBookTuning.FAMILIARITY_PER_NOTE.f());
      }
   }

   public boolean claims(FaunaBase dragon, Player player, ItemStack stack) {
      SpeciesChannel channel = dragon instanceof DragonBase d ? d.speciesChannel() : null;
      return channel != null && channel.match().test(dragon, player);
   }
}
