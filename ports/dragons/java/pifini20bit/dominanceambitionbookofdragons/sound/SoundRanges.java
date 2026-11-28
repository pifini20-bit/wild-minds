package pifini20bit.dominanceambitionbookofdragons.sound;

public final class SoundRanges {
   private static final int VOICE = quarterFarther(16);
   private static final int WARNING = halfFarther(32);
   private static final int FURY_SEEN = 80;

   private SoundRanges() {
   }

   public static int of(String event) {
      if (event.startsWith("nightfury_dive_")) {
         return 80;
      } else if (event.contains("roar") || event.contains("call") || event.contains("dive_")) {
         return WARNING;
      } else if (event.equals("large_flap")) {
         return halfFarther(halfFarther(16));
      } else if (event.equals("medium_flap")) {
         return halfFarther(quarterFarther(16));
      } else if (event.equals("small_flap")) {
         return halfFarther(16);
      } else {
         return event.equals("dragon_whistle") ? 64 : VOICE;
      }
   }

   private static int quarterFarther(int blocks) {
      return blocks * 5 / 4;
   }

   private static int halfFarther(int blocks) {
      return blocks * 3 / 2;
   }
}
