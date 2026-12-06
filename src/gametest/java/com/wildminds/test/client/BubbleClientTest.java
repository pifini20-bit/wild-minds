package com.wildminds.test.client;

import com.wildminds.Config;
import com.wildminds.client.Bubbles;
import com.wildminds.net.Net;
import com.wildminds.net.Speech;
import com.wildminds.villager.Conversations;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/**
 * The bubbles in play (Wild Minds' client): villagers before the player say a line, shout and think, animals show their
 * marks, a villager looked at shows its status tag; then two villagers, left to themselves (made chatty), fall to
 * talking, each line coming up over its speaker. Screenshots of each land in the run's screenshots folder.
 */
public class BubbleClientTest implements FabricClientGameTest {
   @Override
   public void runTest(ClientGameTestContext context) {
      String only = System.getProperty("wildminds.only");
      if (only != null && !only.contains(this.getClass().getSimpleName())) {
         return;
      }

      context.getInput().resizeWindow(1280, 720);
      try (TestSingleplayerContext world = context.worldBuilder().create()) {
         TestServerContext server = world.getServer();
         server.runCommand("gamerule advance_time false");
         server.runCommand("time set 1000");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("tp @a 0.5 ~ 0.5 0 15");
         context.waitTicks(20);
         world.getConnection().waitForChunksRender();
         int[] ids = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            var p = s.getPlayerList().getPlayers().get(0);
            Vec3 at = p.position();
            int[] out = new int[6];
            out[0] = put(level, com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND), at.add(-2.2, 0.0, 5.0), 160.0F).getId();
            out[1] = put(level, com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND), at.add(1.0, 0.0, 6.5), 200.0F).getId();
            out[2] = put(level, com.wildminds.folk.Folk.WILD_FOLK.create(level, EntitySpawnReason.COMMAND), at.add(4.0, 0.0, 9.0), 180.0F).getId();
            out[3] = put(level, EntityTypes.COW.create(level, EntitySpawnReason.COMMAND), at.add(-6.0, 0.0, 10.0), 0.0F).getId();
            out[4] = put(level, EntityTypes.SHEEP.create(level, EntitySpawnReason.COMMAND), at.add(-4.5, 0.0, 12.0), 0.0F).getId();
            out[5] = put(level, EntityTypes.WOLF.create(level, EntitySpawnReason.COMMAND), at.add(7.0, 0.0, 11.0), 0.0F).getId();
            return out;
         });
         context.waitTicks(10);
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            Speech.force(level.getEntity(ids[0]), Net.SPEECH, Component.literal("Lovely weather today! Have you seen the new houses by the river?"), 200, 0);
            Speech.force(level.getEntity(ids[1]), Net.THOUGHT, Component.literal("Hmm... where did I put that book..."), 200, 0);
            Speech.force(level.getEntity(ids[2]), Net.SHOUT, Component.literal("Help! A Zombie!"), 200, 0);
            Speech.emote(level.getEntity(ids[3]), "?", 0xFFFFE066);
            Speech.emote(level.getEntity(ids[4]), "!", 0xFFFF5050);
            Speech.emote(level.getEntity(ids[5]), "♪", 0xFFFF8AD8);
         });
         context.waitTicks(30);
         check(context.computeOnClient(mc -> Bubbles.sayingOf(ids[0])) != null, "the client has the villager's line");
         context.takeScreenshot("wildminds-bubbles");
         // looking at the first villager: its status tag
         // (it may stroll: kept in sight)
         for (int t = 0; t < 25; t++) {
            context.runOnClient(mc -> {
               Entity v = mc.level.getEntity(ids[0]);
               mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
            });
            context.waitTicks(1);
         }

         check(context.computeOnClient(mc -> Bubbles.lookedAt(mc, 1.0F) != null && Bubbles.lookedAt(mc, 1.0F).getId() == ids[0]), "the villager looked at is known");
         context.takeScreenshot("wildminds-status-tag");
         // left to themselves, chatty, two of them fall to talking
         Config.get.villagers.chattiness = 300.0;
         server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.getEntity(ids[2]).discard();
         });
         int talked = 0;
         for (int t = 0; t < 400 && talked < 60; t++) {
            context.waitTicks(1);
            boolean talking = server.computeOnServer(s -> Conversations.partnerOf((Villager)s.overworld().getEntity(ids[0])) != null);
            if (talking) {
               talked++;
               if (talked == 45) {
                  // between the two, a little back
                  context.runOnClient(mc -> {
                     Vec3 mid = mc.level.getEntity(ids[0]).position().add(mc.level.getEntity(ids[1]).position()).scale(0.5).add(0.0, 1.6, 0.0);
                     mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mid);
                  });
               }

               if (talked == 50) {
                  context.takeScreenshot("wildminds-conversation");
               }
            }
         }

         Config.get.villagers.chattiness = 0.0;
         check(talked >= 50, "two villagers fall to talking: " + talked + " ticks");

         // talking with one in chat: typed, as a player does; it answers (over its head and in chat)
         java.util.List<String> answers = new java.util.ArrayList<>();
         java.util.function.Consumer<Speech.Said> ear = said -> {
            if (said.who().getId() == ids[1] && said.kind() == Net.SPEECH) {
               answers.add(said.text().getString());
            }
         };
         server.runOnServer(s -> Speech.LISTENERS.add(ear));
         String name = server.computeOnServer(s -> com.wildminds.villager.Names.of((Villager)s.overworld().getEntity(ids[1])));
         for (int t = 0; t < 10; t++) {
            context.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mc.level.getEntity(ids[1]).getEyePosition()));
            context.waitTicks(1);
         }

         context.runOnClient(mc -> mc.player.connection.sendChat("Hello! What's your name?"));
         for (int t = 0; t < 60; t++) {
            context.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mc.level.getEntity(ids[1]).getEyePosition()));
            context.waitTicks(1);
         }

         context.runOnClient(mc -> mc.player.connection.sendChat("How are you?"));
         context.waitTicks(55);
         context.takeScreenshot("wildminds-chat");
         // a gift, handed over: tossed, caught, held up (a poppy)
         server.runCommand("item replace entity @a weapon.mainhand with minecraft:poppy 2");
         context.waitTicks(2);
         // (called by name: another villager may step into the player's sight line)
         String called = server.computeOnServer(s -> com.wildminds.villager.Names.of((Villager)s.overworld().getEntity(ids[1])));
         context.runOnClient(mc -> mc.player.connection.sendChat(called + ", this is for you!"));
         boolean[] held = new boolean[1];
         // (caught in the air, or, if it lands short, walked to and picked up: the game gives it ten seconds, Gifts.toss)
         for (int t = 0; t < 200 && !held[0]; t++) {
            context.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mc.level.getEntity(ids[1]).getEyePosition()));
            context.waitTicks(1);
            held[0] = context.computeOnClient(mc -> ((Villager)mc.level.getEntity(ids[1])).getMainHandItem().is(net.minecraft.world.item.Items.POPPY));
         }

         context.waitTicks(12);
         context.takeScreenshot("wildminds-gift");
         check(held[0], "the villager holds the gift (as its client sees it)");
         server.runOnServer(s -> Speech.LISTENERS.remove(ear));
         Config.get.villagers.chattiness = 1.0;
         check(answers.stream().anyMatch(l -> l.contains(name)), "asked in chat, it says its name (" + name + "): " + answers);
         check(answers.size() >= 2, "and answers the next: " + answers);
      }
   }

   private static Mob put(ServerLevel level, Mob mob, Vec3 at, float yaw) {
      mob.snapTo(at.x, at.y, at.z, yaw, 0.0F);
      mob.setPersistenceRequired();
      level.addFreshEntity(mob);
      return mob;
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }
}
