package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import com.wildminds.fauna.Representation;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;

/**
 * A player they know comes by (into a few blocks, having been away): they pause, turn to them and greet them; one they
 * dislike (bad dealings, or who hurt someone) gets a shake of the head instead. Once in five minutes for each player.
 */
public final class Greet extends Behavior<Villager> {
   static final int AGAIN = 6000;
   private static final Map<Villager, Map<UUID, Long>> GREETED = new WeakHashMap<>();
   private static final Map<Villager, Set<UUID>> PRESENT = new WeakHashMap<>();
   private @Nullable Player who;

   Greet() {
      super(ImmutableMap.of(), 40, 60);
   }

   /** How they feel about {@code p}: above 0 fond (known, or well thought of), below 0 cross or afraid, 0 a stranger. */
   public static float regard(Villager v, Player p) {
      Representation r = People.mind(v).knowledge().get(p.getUUID());
      float fear = r == null ? 0.0F : Math.max(r.alarm(), r.anger());
      int rep = v.getPlayerReputation(p);
      if (fear > 0.25F || rep <= -20) {
         return -1.0F;
      }

      float known = r == null ? 0.0F : r.familiarity();
      return known >= 0.15F || rep >= 10 ? 1.0F : 0.0F;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!People.on() || !Config.get.villagers.greetings || v.tickCount % 10 != 0 || v.isSleeping() || v.isTrading()
         || v.getBrain().isActive(Activity.PANIC) || v.isBaby()) {
         return false;
      }

      Set<UUID> present = PRESENT.computeIfAbsent(v, k -> new HashSet<>());
      Map<UUID, Long> greeted = GREETED.computeIfAbsent(v, k -> new HashMap<>());
      this.who = null;
      for (Player p : level.players()) {
         if (p.isSpectator()) {
            continue;
         }

         double d = p.distanceTo(v);
         if (d > 14.0) {
            present.remove(p.getUUID());
         } else if (d < 7.0 && present.add(p.getUUID()) && v.hasLineOfSight(p)) {
            // just come by
            long last = greeted.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2);
            if (level.getGameTime() - last > AGAIN && (regard(v, p) != 0.0F || last < 0L && v.getRandom().nextFloat() < 0.35F)) {
               // one it knows (or, now and then, a stranger come by for the first time)
               this.who = p;
            }
         }
      }

      return this.who != null;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      Player p = this.who;
      if (p == null) {
         return;
      }

      GREETED.computeIfAbsent(v, k -> new HashMap<>()).put(p.getUUID(), level.getGameTime());
      v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      v.getBrain().eraseMemory(MemoryModuleType.PATH);
      v.getNavigation().stop();
      v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(p, true));
      String name = p.getName().getString();
      float regard = regard(v, p);
      if (regard > 0.0F) {
         v.playSound(com.wildminds.folk.Voices.yes(v), 1.0F, v.getVoicePitch());
         Voice.force(v, p.hasEffect(net.minecraft.world.effect.MobEffects.HERO_OF_THE_VILLAGE) ? "greet.hero" : "greet.friend",
            com.wildminds.net.Net.SPEECH, "player", name);
      } else if (regard < 0.0F) {
         v.setUnhappyCounter(40);
         v.playSound(com.wildminds.folk.Voices.no(v), 1.0F, v.getVoicePitch());
         Voice.force(v, "greet.cold", com.wildminds.net.Net.SPEECH, "player", name);
      } else {
         Voice.force(v, "greet.stranger", com.wildminds.net.Net.SPEECH, "player", name);
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      // (not with them standing right in it: then it steps aside, PersonalSpace)
      return this.who != null && this.who.isAlive() && this.who.distanceTo(v) < 10.0 && this.who.distanceTo(v) > 1.2 && !v.getBrain().isActive(Activity.PANIC);
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      if (this.who != null) {
         v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(this.who, true));
         v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      }
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      this.who = null;
   }

   /** Tests: when {@code v} last greeted {@code p} (game time), or none. */
   public static @Nullable Long greeted(Villager v, Player p) {
      Map<UUID, Long> g = GREETED.get(v);
      return g == null ? null : g.get(p.getUUID());
   }
}
