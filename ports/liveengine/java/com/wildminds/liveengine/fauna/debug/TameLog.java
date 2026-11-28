package com.wildminds.liveengine.fauna.debug;

import java.util.UUID;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;

public final class TameLog {
   private static final Logger LOG = Logs.get("TAMELOG");
   private static final boolean ON = Logs.dev();

   private TameLog() {
   }

   static boolean on() {
      return ON;
   }

   public static void paid(String species, UUID animal, UUID courter, String act, float like, float familiarity, float fear, float anger, long gameTime) {
      if (ON) {
         LOG.info(
            "{} {} {} t={} {} like={} fam={} fear={} anger={}",
            new Object[]{
               species,
               animal,
               courter,
               gameTime,
               act,
               String.format("%.3f", like),
               String.format("%.3f", familiarity),
               String.format("%.3f", fear),
               String.format("%.3f", anger)
            }
         );
      }
   }

   public static void surprised(String species, UUID animal, UUID courter, float knew, float closeness, float fear, float anger, long gameTime) {
      if (ON) {
         LOG.info(
            "{} {} {} t={} SURPRISED knew={} close={} fear={} anger={}",
            new Object[]{
               species,
               animal,
               courter,
               gameTime,
               String.format("%.3f", knew),
               String.format("%.3f", closeness),
               String.format("%.3f", fear),
               String.format("%.3f", anger)
            }
         );
      }
   }

   public static void turned(
      String species, UUID animal, UUID courter, String from, String to, float like, float fear, float anger, float manner, long gameTime
   ) {
      if (ON) {
         LOG.info(
            "{} {} {} t={} {} -> {} like={} fear={} anger={} manner={}",
            new Object[]{
               species,
               animal,
               courter,
               gameTime,
               from,
               to,
               String.format("%.3f", like),
               String.format("%.3f", fear),
               String.format("%.3f", anger),
               String.format("%.3f", manner)
            }
         );
      }
   }
}
