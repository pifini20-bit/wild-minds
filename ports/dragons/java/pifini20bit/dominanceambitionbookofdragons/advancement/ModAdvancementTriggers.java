package pifini20bit.dominanceambitionbookofdragons.advancement;

import net.minecraft.advancements.triggers.CriteriaTriggers;

public class ModAdvancementTriggers {
   public static DragonTrigger DRAGON;

   public static void register() {
      DRAGON = (DragonTrigger)CriteriaTriggers.register(new DragonTrigger());
      DragonMilestones.init();
   }
}
