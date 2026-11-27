package com.wildminds.villager;

import com.google.common.collect.ImmutableMap;
import com.wildminds.Config;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A player near who looks at them a moment: they look back, for a few seconds. */
public final class EyeContact extends Behavior<Villager> {
   private static final Map<Villager, int[]> STARE = new WeakHashMap<>();
   private @Nullable Player who;

   EyeContact() {
      super(ImmutableMap.of(), 40, 80);
   }

   /** Whether {@code p} is looking at {@code v}'s face. */
   static boolean looksAt(Player p, Villager v) {
      Vec3 to = v.getEyePosition().subtract(p.getEyePosition());
      double d = to.length();
      return d > 0.1 && d < 7.0 && p.getViewVector(1.0F).dot(to.scale(1.0 / d)) > 0.965 && v.hasLineOfSight(p);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, Villager v) {
      if (!People.on() || !Config.get.villagers.eyeContact || v.isSleeping() || v.isTrading()) {
         return false;
      }

      int[] stare = STARE.computeIfAbsent(v, k -> new int[1]);
      Player p = level.getNearestPlayer(v, 7.0);
      if (p == null || p.isSpectator() || !looksAt(p, v)) {
         stare[0] = 0;
         return false;
      }

      this.who = p;
      return ++stare[0] > 15;
   }

   @Override
   protected void start(ServerLevel level, Villager v, long time) {
      STARE.computeIfAbsent(v, k -> new int[1])[0] = 0;
      if (v.getRandom().nextBoolean()) {
         Voice.say(v, "eye", com.wildminds.net.Net.SPEECH);
      }
   }

   @Override
   protected boolean canStillUse(ServerLevel level, Villager v, long time) {
      return this.who != null && this.who.isAlive() && this.who.distanceTo(v) < 9.0 && !v.isSleeping();
   }

   @Override
   protected void tick(ServerLevel level, Villager v, long time) {
      if (this.who != null) {
         v.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(this.who, true));
      }
   }

   @Override
   protected void stop(ServerLevel level, Villager v, long time) {
      this.who = null;
   }
}
