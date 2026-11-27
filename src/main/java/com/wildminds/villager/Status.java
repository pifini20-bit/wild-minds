package com.wildminds.villager;

import com.wildminds.Config;
import com.wildminds.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Once a second, each player who has Wild Minds is told how the villagers near them are: their name, trade, mood, and
 * what they are doing (talking with whom, trading, sleeping, running home, keeping away from someone...). Their client
 * shows it over a villager they look at.
 */
public final class Status {
   static final double NEAR = 24.0;

   private Status() {
   }

   public static void tick(MinecraftServer server) {
      if (server.getTickCount() % 20 != 0 || !People.on() || !Config.get.villagers.statusTags) {
         return;
      }

      for (ServerPlayer p : server.getPlayerList().getPlayers()) {
         if (!ServerPlayNetworking.canSend(p, Net.Status.TYPE)) {
            continue;
         }

         List<Net.Entry> entries = new ArrayList<>();
         for (Villager v : p.level().getEntitiesOfClass(Villager.class, p.getBoundingBox().inflate(NEAR), Villager::isAlive)) {
            entries.add(new Net.Entry(v.getId(), Names.of(v), job(v), (byte)Voice.mood(v).ordinal(), Component.literal(doing(p.level(), v))));
         }

         ServerPlayNetworking.send(p, new Net.Status(entries));
      }
   }

   /** Its trade, as the game names it. */
   public static Component job(Villager v) {
      // (and its office at court, if it holds one)
      String office = v.level() instanceof ServerLevel level ? com.wildminds.village.Crown.office(level, v) : null;
      return office == null ? com.wildminds.job.Workshop.job(v) : com.wildminds.job.Workshop.job(v).copy().append(", " + office);
   }

   /** What it is doing, in a few words (from its brain's running behaviours, as the game's debug view reads them). */
   @SuppressWarnings("deprecation")
   public static String doing(ServerLevel level, Villager v) {
      var brain = v.getBrain();
      if (v.isSleeping()) {
         return "Sleeping";
      }

      for (var b : brain.getRunningBehaviors()) {
         if (b instanceof SeekSafety s) {
            LivingEntity d = SeekSafety.danger(v);
            String what = d == null ? "danger" : Names.call(d);
            return switch (s.plan) {
               case "home" -> "Running home from " + what;
               case "others" -> "Running to the others";
               case "watching" -> "Hiding from " + what;
               default -> "Fleeing from " + what;
            };
         }

         if (b instanceof com.wildminds.job.Craft) {
            String making = com.wildminds.job.Workshop.doing(v);
            if (making != null) {
               return making;
            }
         }

         if (b instanceof Wary) {
            LivingEntity w = Wary.mistrusted(level, v, 10.0);
            return w == null ? "Keeping away" : "Keeping away from " + w.getName().getString();
         }
      }

      if (brain.isActive(Activity.PANIC)) {
         return "Panicking";
      }

      if (v.isTrading() && v.getTradingPlayer() != null) {
         return "Trading with " + v.getTradingPlayer().getName().getString();
      }

      var player = ChatTalk.talkingWith(v);
      if (player != null) {
         return (ChatTalk.following(v) ? "Following " : "Talking with ") + player.getName().getString();
      }

      Villager partner = Conversations.partnerOf(v);
      if (partner != null) {
         return "Talking with " + Names.of(partner);
      }

      Life.Event lost = Life.of(v).latest(Life.FRIEND_DIED, 1200L, level.getGameTime());
      if (lost != null) {
         return "Mourning " + lost.who();
      }

      String ceremony = com.wildminds.village.Crown.doing(v);
      if (ceremony != null) {
         return ceremony;
      }

      String eating = Meals.doing(v);
      if (eating != null) {
         return eating;
      }

      String family = Families.doing(v);
      if (family != null) {
         return family;
      }

      String market = com.wildminds.village.Market.doing(v);
      if (market != null) {
         return market;
      }

      String learning = com.wildminds.job.Apprentices.doing(v);
      if (learning != null) {
         return learning;
      }

      String building = com.wildminds.village.Growth.building(v);
      if (building != null) {
         return building;
      }

      String waiting = com.wildminds.job.Workshop.waiting(v);
      if (waiting != null && (brain.isActive(Activity.WORK) || brain.isActive(Activity.IDLE))) {
         return waiting;
      }

      if (brain.isActive(Activity.WORK)) {
         return brain.hasMemoryValue(MemoryModuleType.WALK_TARGET) ? "Going to work" : "Working";
      }

      if (brain.isActive(Activity.MEET)) {
         return "Gathering at the bell";
      }

      if (brain.isActive(Activity.REST)) {
         return "Going to bed";
      }

      if (brain.isActive(Activity.PLAY)) {
         return "Playing";
      }

      if (brain.isActive(Activity.RAID) || brain.isActive(Activity.PRE_RAID) || brain.isActive(Activity.HIDE)) {
         return "Hiding from the raid";
      }

      return brain.hasMemoryValue(MemoryModuleType.WALK_TARGET) ? "Strolling" : "Idling";
   }
}
