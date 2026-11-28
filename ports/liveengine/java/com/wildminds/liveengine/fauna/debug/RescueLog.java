package com.wildminds.liveengine.fauna.debug;

import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import com.wildminds.liveengine.platform.Logs;

public final class RescueLog {
   private static final Logger LOG = Logs.get("RESCUELOG");
   private static final boolean ON = present("com.wildminds.liveengine.fauna.debug.FaunaCommand");

   private static boolean present(String name) {
      try {
         Class.forName(name, false, RescueLog.class.getClassLoader());
         return true;
      } catch (ClassNotFoundException var2) {
         return false;
      }
   }

   private RescueLog() {
   }

   public static void flight(long age, String mode, Vec3 toOwner, Vec3 ownerGoing, double pace) {
      if (ON) {
         LOG.info(
            "t={} {} lateral={} above={} fall={} pace={}",
            new Object[]{
               age,
               mode,
               String.format("%.1f", toOwner.horizontalDistance()),
               String.format("%.1f", toOwner.y),
               String.format("%.2f", ownerGoing.length()),
               String.format("%.2f", pace)
            }
         );
      }
   }

   public static void grip(int body, boolean shape, boolean weight, boolean reach, double gap) {
      if (ON) {
         LOG.info("body={} shape={} weight={} reach={} gap={}", new Object[]{body, shape, weight, reach, String.format("%.1f", gap)});
      }
   }
}
