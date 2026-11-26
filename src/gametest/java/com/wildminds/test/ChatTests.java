package com.wildminds.test;

import com.wildminds.fauna.Representation;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.ChatTalk;
import com.wildminds.villager.Names;
import com.wildminds.villager.People;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;

/**
 * Talking with villagers in chat (ChatTalk): one looked at answers a greeting, and tells its name when asked; one named
 * from afar answers, while chat said to no one is answered by no one; rudeness makes it cross (and dearer to trade
 * with), three times and it will not talk; kindness warms it; one that likes a player follows them when asked; it says
 * where its home is, by the compass; and it says what it thinks of a neighbour named.
 */
public class ChatTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   /** What {@code v} answers (its speech, not its "..."), during the test. */
   static List<String> answers(GameTestHelper helper, Villager v, int until) {
      List<String> heard = new ArrayList<>();
      Consumer<Speech.Said> ear = s -> {
         if (s.who() == v && s.kind() == Net.SPEECH) {
            heard.add(s.text().getString());
         }
      };
      Speech.LISTENERS.add(ear);
      helper.runAfterDelay(until, () -> Speech.LISTENERS.remove(ear));
      return heard;
   }

   static ServerPlayer facing(GameTestHelper helper, Arena a, Villager v, double x, double z, String name) {
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, x + 0.5, a.y + 1.0, z + 0.5, name);
      p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
      return p;
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 140)
   public void oneLookedAtAnswersAndTellsItsName(GameTestHelper helper) {
      Arena a = new Arena(helper, 220);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      v.setNoAi(false);
      ServerPlayer p = facing(helper, a, v, 0, 3, "talker");
      List<String> heard = answers(helper, v, 135);
      helper.runAfterDelay(5, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(p, "Hello there!");
      });
      helper.runAfterDelay(60, () -> {
         check(helper, !heard.isEmpty(), "greeted, it answers: " + heard);
         check(helper, ChatTalk.talkingWith(v) == p, "and is talking with them");
         // (a conversation going: no need to look again)
         ChatTalk.heard(p, "What's your name?");
      });
      helper.runAfterDelay(125, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains(Names.of(v))), "asked, it says its name (" + Names.of(v) + "): " + heard);
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 90)
   public void namedFromAfarItAnswersChatToNoOneIsNotAnswered(GameTestHelper helper) {
      Arena a = new Arena(helper, 230);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer p = TestPlayers.inLevel(helper, GameType.SURVIVAL, 0.5, 231.0, 11.5, "caller");
      List<String> heard = answers(helper, v, 85);
      helper.runAfterDelay(5, () -> {
         p.setXRot(-60.0F);
         ChatTalk.heard(p, "anyone want to go mining?");
      });
      helper.runAfterDelay(40, () -> {
         check(helper, heard.isEmpty(), "chat said to no one: no answer: " + heard);
         ChatTalk.heard(p, Names.of(v) + ", how are you?");
      });
      helper.runAfterDelay(85, () -> {
         check(helper, !heard.isEmpty(), "called by name from afar, it answers: " + heard);
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 60)
   public void rudenessMakesItCrossAndKindnessWarmsIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 240);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer rude = facing(helper, a, v, 0, 3, "rude");
      ServerPlayer kind = facing(helper, a, v, 3, 0, "kind");
      helper.runAfterDelay(5, () -> {
         rude.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(rude, "you're so stupid");
         Representation r = People.mind(v).knowledge().get(rude.getUUID());
         check(helper, r != null && r.anger() > 0.1F, "cross with the rude one: " + r);
         check(helper, v.getPlayerReputation(rude) < 0, "and its prices for them go up: " + v.getPlayerReputation(rude));
      });
      helper.runAfterDelay(30, () -> {
         kind.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         float before = People.mind(v).knowledge().get(kind.getUUID()) == null ? 0.0F : People.mind(v).knowledge().get(kind.getUUID()).familiarity();
         ChatTalk.heard(kind, "thank you, you're lovely");
         Representation r = People.mind(v).knowledge().get(kind.getUUID());
         check(helper, r != null && r.familiarity() > before, "warmer to the kind one: " + before + " -> " + r);
         check(helper, v.getPlayerReputation(kind) > 0, "and kinder in its prices");
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void oneThatLikesThemFollowsWhenAsked(GameTestHelper helper) {
      Arena a = new Arena(helper, 250);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer p = facing(helper, a, v, 0, 4, "leader");
      v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 25);
      helper.runAfterDelay(5, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(p, "follow me");
         check(helper, ChatTalk.following(v), "it follows");
      });
      HerdTests.poll(helper, 6, 70, () -> {
         if (v.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isPresent()) {
            v.discard();
            a.done();
            helper.succeed();
            return true;
         }

         return false;
      });
      helper.runAfterDelay(75, () -> check(helper, false, "it walks after them"));
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void aGiftOfFlowersDelightsIt(GameTestHelper helper) {
      Arena a = new Arena(helper, 280);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer p = facing(helper, a, v, 0, 3, "giver");
      p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POPPY, 2));
      List<String> heard = answers(helper, v, 75);
      helper.runAfterDelay(5, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(p, "this is for you");
         check(helper, p.getMainHandItem().getCount() == 1, "it takes one: " + p.getMainHandItem());
         Representation r = People.mind(v).knowledge().get(p.getUUID());
         check(helper, r != null && r.familiarity() > 0.1F, "and warms to the giver: " + r);
         check(helper, v.getPlayerReputation(p) > 0, "and its prices");
      });
      helper.runAfterDelay(70, () -> {
         check(helper, heard.stream().anyMatch(l -> l.toLowerCase(java.util.Locale.ROOT).contains("flower") || l.contains("beautiful")), "delighted: " + heard);
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 80)
   public void itSaysWhereItsHomeIs(GameTestHelper helper) {
      Arena a = new Arena(helper, 260);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer p = facing(helper, a, v, 0, 3, "visitor");
      List<String> heard = answers(helper, v, 75);
      helper.runAfterDelay(3, () -> {
         BlockPos home = v.blockPosition().east(10);
         v.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(helper.getLevel().dimension(), home));
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(p, "where do you live?");
      });
      helper.runAfterDelay(70, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains("east") && l.contains("blocks")), "home, by the compass: " + heard);
         v.discard();
         a.done();
         helper.succeed();
      });
   }

   @GameTest(environment = "wildminds-test:day", maxTicks = 90)
   public void itSaysWhatItThinksOfANeighbour(GameTestHelper helper) {
      Arena a = new Arena(helper, 270);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      Villager friend = a.put(EntityTypes.VILLAGER, 4, 0, m -> true);
      ServerPlayer p = facing(helper, a, v, 0, 3, "asker");
      List<String> heard = answers(helper, v, 85);
      helper.runAfterDelay(20, () -> {
         Representation r = People.mind(v).knowledge().get(friend.getUUID());
         check(helper, r != null, "it knows its neighbour");
         r.befriend(0.7F);
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         ChatTalk.heard(p, "what do you think of " + Names.of(friend) + "?");
      });
      helper.runAfterDelay(80, () -> {
         check(helper, heard.stream().anyMatch(l -> l.contains(Names.of(friend)) && l.contains("friend")), "a dear friend: " + heard);
         v.discard();
         friend.discard();
         a.done();
         helper.succeed();
      });
   }
}
