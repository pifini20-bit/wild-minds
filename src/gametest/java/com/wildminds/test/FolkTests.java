package com.wildminds.test;

import com.wildminds.fauna.FaunaMind;
import com.wildminds.folk.Folk;
import com.wildminds.folk.WildFolk;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * The Wild Folk have Wild Minds' ways; the game's own villagers are left as the game has them: no mind, none of a
 * person's behaviours in their brain, and their babies are the game's villagers. The Wild Folk's babies are Wild Folk.
 */
public class FolkTests {
   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void theGamesVillagersAreLeftAlone(GameTestHelper helper) {
      Arena a = new Arena(helper, 400);
      Villager plain = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      Villager folk = a.put(Folk.WILD_FOLK, 3, 0, m -> true);
      helper.runAfterDelay(40, () -> {
         HerdTests.check(helper, !(plain instanceof WildFolk) && FaunaMind.of(plain) == null, "a villager has no mind of Wild Minds'");
         HerdTests.check(helper, FaunaMind.of(folk) != null, "the Wild Folk have minds of their own");
         var baby = folk.getBreedOffspring(helper.getLevel(), folk);
         HerdTests.check(helper, baby instanceof WildFolk, "the Wild Folk's children are Wild Folk");
         HerdTests.check(helper, !(plain.getBreedOffspring(helper.getLevel(), plain) instanceof WildFolk), "a villager's are villagers");
         plain.discard();
         folk.discard();
         a.done();
         helper.succeed();
      });
   }
}
