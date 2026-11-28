package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Trait;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Two villagers stop to talk: one goes up to a neighbour who is about and free; they stand a couple of blocks apart,
 * facing each other, and take turns: the one speaking talks, the other listens and now and then nods. The sociable
 * talk more often (and longer with those they know); either breaks off if danger comes, or someone calls them away.
 * While they talk they share their news (the game's gossip).
 */
final class Converse extends Behavior<Villager> {
   Converse() {
      super(ImmutableMap.of(), 200, 600);
   }

   static boolean free(Villager v) {
      return v.isAlive() && !v.isBaby() && !v.isSleeping() && !v.isTrading() && Conversations.of(v) == null && ChatTalk.talkingWith(v) == null
         && (v.getBrain().isActive(Activity.IDLE) || v.getBrain().isActive(Activity.MEET)) && !v.getBrain().isActive(Activity.PANIC);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!People.on() || !Config.get.villagers.conversations) {
         return false;
      }

      // asked by a neighbour
      if (Conversations.partnerOf(v) != null) {
         return true;
      }

      if (!free(v)) {
         return false;
      }

      float sociable = 0.4F + People.mind(v).trait(Trait.SYMPATHY);
      if (v.getRandom().nextFloat() > Config.get.villagers.chattiness * sociable / 400.0) {
         return false;
      }

      Villager best = null;
      double bestScore = 0.0;
      for (Villager o : level.getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(10.0, 3.0, 10.0), o -> o != v && free(o))) {
         if (!v.hasLineOfSight(o)) {
            continue;
         }

         Representation r = People.mind(v).knowledge().get(o.getUUID());
         // the near, and those it knows
         double score = (1.0 + (r == null ? 0.0 : 2.0 * r.familiarity())) / (1.0 + v.distanceTo(o));
         if (score > bestScore) {
            bestScore = score;
            best = o;
         }
      }

      if (best == null) {
         return false;
      }

      Conversations.begin(v, best);
      return true;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      Villager o = Conversations.partnerOf(v);
      if (o != null) {
         v.getBrain().setMemory(MemoryModuleType.INTERACTION_TARGET, o);
         v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(o, true));
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      Villager o = Conversations.partnerOf(v);
      return o != null && o.isAlive() && o.distanceTo(v) < 12.0 && ChatTalk.talkingWith(v) == null && !v.isSleeping() && !v.isTrading() && !v.getBrain().isActive(Activity.PANIC)
         && People.on() && Config.get.villagers.conversations;
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      Conversations.Talk t = Conversations.of(v);
      if (t == null) {
         return;
      }

      Villager o = t.other(v);
      var brain = v.getBrain();
      if (v.distanceTo(o) > 2.8) {
         brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(o, 0.5F, 2));
         brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(o, true));
         return;
      }

      // there: standing, facing each other (nothing else may walk them off)
      brain.eraseMemory(MemoryModuleType.WALK_TARGET);
      brain.eraseMemory(MemoryModuleType.PATH);
      v.getNavigation().stop();
      long now = level.getGameTime();
      if (t.speaking == v && now >= t.turnEnds) {
         // its turn: an answer to what was said, or something new to say (Voice)
         String said;
         if (t.tone != null) {
            Voice.reply(v, t.tone);
            t.tone = null;
            said = "reply";
         } else {
            t.tone = Voice.opener(level, v, o);
            said = "opener";
         }

         v.playSound(SoundEvents.VILLAGER_AMBIENT, 0.6F, v.getVoicePitch());
         // talking together, they grow closer
         befriend(v, o, 0.015F);
         float talkative = 0.5F + People.mind(v).trait(Trait.SYMPATHY);
         t.turnEnds = now + 50 + v.getRandom().nextInt((int)(30 + 40 * talkative));
         // the other answers; after an answer, either may go on
         t.speaking = said.equals("opener") || v.getRandom().nextFloat() < 0.6F ? o : v;
      }

      if (t.speaking != v && v.getRandom().nextInt(50) == 0) {
         // listening: a nod (a glance down and up)
         brain.setMemoryWithExpiry(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(o.position().add(0.0, 0.6, 0.0)), 8L);
      } else if (!brain.getMemory(MemoryModuleType.LOOK_TARGET).map(l -> l instanceof BlockPosTracker).orElse(false)) {
         brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(o, true));
      }
   }

   /** {@code a} and {@code b} know each other a little better (each of the other). */
   static void befriend(Villager a, Villager b, float by) {
      Representation ra = People.mind(a).knowledge().get(b.getUUID());
      Representation rb = People.mind(b).knowledge().get(a.getUUID());
      if (ra != null) {
         ra.befriend(by);
      }

      if (rb != null) {
         rb.befriend(by);
      }
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      Villager o = Conversations.partnerOf(v);
      if (o != null) {
         befriend(v, o, 0.04F);
      }

      Conversations.end(v);
      v.getBrain().eraseMemory(MemoryModuleType.INTERACTION_TARGET);
   }
}
