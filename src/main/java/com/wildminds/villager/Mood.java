package com.wildminds.villager;

import com.wildminds.liveengine.FaunaMind;
import com.wildminds.liveengine.Representation;
import com.wildminds.liveengine.Trait;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;

/**
 * How a villager feels, from all that is going on with them: afraid in danger or near someone they fear; grieving a
 * neighbour lost (a friend for a day, any neighbour for a while); cross after being pushed about or near someone they
 * are angry with; sleepy late at night; else cheerful, content or glum, by their temper, how their day has gone
 * (trades, friends about) and the weather.
 */
public enum Mood {
   CHEERFUL("Cheerful", 0xFFD866),
   CONTENT("Content", 0x9BE07A),
   GLUM("Glum", 0x8FA8D8),
   CROSS("Cross", 0xFF9A4D),
   AFRAID("Afraid", 0xC58CFF),
   GRIEVING("Grieving", 0xA9A9B8),
   SLEEPY("Sleepy", 0x9AD0F5);

   public final String label;
   public final int color;

   Mood(String label, int color) {
      this.label = label;
      this.color = color;
   }

   static Mood of(ServerLevel level, Villager v) {
      FaunaMind mind = People.mind(v);
      Life life = Life.of(v);
      long now = level.getGameTime();
      float fear = 0.0F;
      float anger = 0.0F;
      int friendsNear = 0;
      for (Representation r : mind.knowledge().all()) {
         if (!r.kin()) {
            fear = Math.max(fear, r.alarm());
            anger = Math.max(anger, r.anger());
         } else if (r.visible() && r.familiarity() > 0.4F) {
            friendsNear++;
         }
      }

      if (v.getBrain().isActive(Activity.PANIC) || fear > 0.4F) {
         return AFRAID;
      }

      if (life.within(Life.FRIEND_DIED, 24000L, now) || life.within(Life.SAW_DEATH, 6000L, now) || life.within(Life.SPOUSE_DIED, 72000L, now)) {
         return GRIEVING;
      }

      if (anger > 0.3F || life.within(Life.CROWDED, 1200L, now) || life.within(Life.INSULTED, 1200L, now)) {
         return CROSS;
      }

      long time = level.getOverworldClockTime() % 24000L;
      if (time > 13500L && time < 23000L && !v.isSleeping()) {
         return SLEEPY;
      }

      float happy = (mind.trait(Trait.SYMPATHY) + mind.trait(Trait.ENERGY)) / 2.0F - 0.5F;
      happy += 0.15F * Math.min(3, life.count(Life.TRADED, 24000L, now));
      happy += 0.08F * Math.min(3, friendsNear);
      happy += 0.12F * Math.min(2, life.count(Life.PRAISED, 12000L, now));
      // newly wed; fed, or gone hungry
      if (life.within(Life.MARRIED, 48000L, now)) {
         happy += 0.4F;
      }

      if (life.within(Life.HUNGRY, 12000L, now) && !life.within(Life.ATE, 6000L, now)) {
         happy -= 0.45F;
      } else if (life.within(Life.ATE, 6000L, now)) {
         happy += 0.05F;
      }
      if (level.isRaining()) {
         happy -= 0.2F * (1.0F - mind.trait(Trait.ENERGY));
      }

      return happy > 0.2F ? CHEERFUL : happy < -0.2F ? GLUM : CONTENT;
   }
}
