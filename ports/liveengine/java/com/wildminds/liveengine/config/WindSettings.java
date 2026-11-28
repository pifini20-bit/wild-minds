package com.wildminds.liveengine.config;

public final class WindSettings {
   private static final WindSettings.Source DEFAULTS = new WindSettings.Source() {};
   private static volatile WindSettings.Source host = DEFAULTS;

   private WindSettings() {
   }

   public static void install(WindSettings.Source source) {
      host = source == null ? DEFAULTS : source;
   }

   public static WindSettings.Source now() {
      return host;
   }

   public static double share(double strength) {
      WindSettings.Source s = host;
      if (s.enabled() && strength > 0.0) {
         double full = s.fullStrength();
         return full > 0.0 && !(strength >= full) ? Math.pow(strength / full, Math.max(0.0, s.taper())) : 1.0;
      } else {
         return 0.0;
      }
   }

   public interface Source {
      default boolean enabled() {
         return true;
      }

      default double fullStrength() {
         return 1.15;
      }

      default double taper() {
         return 2.0;
      }

      default double flight() {
         return 1.0;
      }

      default double lean() {
         return 1.0;
      }

      default double sway() {
         return 1.0;
      }

      default double membranes() {
         return 1.0;
      }

      default double attacks() {
         return 1.0;
      }
   }
}
