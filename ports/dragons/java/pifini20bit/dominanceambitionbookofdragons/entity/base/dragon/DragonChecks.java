package pifini20bit.dominanceambitionbookofdragons.entity.base.dragon;

import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Checks;
import com.wildminds.liveengine.fauna.api.Delivery;
import com.wildminds.liveengine.fauna.api.Check.Engagement;

public final class DragonChecks {
   public static final Check HUNT = Checks.register(Check.of("dominanceambitionbookofdragons:hunt", Engagement.FEEDING).fedBy(new Delivery[]{Delivery.PREY}));
   public static final Check SPAR = Checks.register(Check.of("dominanceambitionbookofdragons:spar", Engagement.SPAR));
   public static final Check FOLLOW = Checks.register(Check.of("dominanceambitionbookofdragons:follow", Engagement.TAG));
   public static final Check DEFEND = Checks.register(Check.of("dominanceambitionbookofdragons:defend", Engagement.DEFEND));
   public static final Check REST = Checks.register(Check.of("dominanceambitionbookofdragons:rest", Engagement.REST));
   public static final Check WALK = Checks.register(Check.of("dominanceambitionbookofdragons:walk", Engagement.WALK));
   public static final Check HUNT_TOGETHER = Checks.register(Check.of("dominanceambitionbookofdragons:hunt_together", Engagement.HUNT_TOGETHER));
   public static final Check GIFT = Checks.register(Check.of("dominanceambitionbookofdragons:gift", Engagement.GIFT));

   private DragonChecks() {
   }

   public static void register() {
   }
}
