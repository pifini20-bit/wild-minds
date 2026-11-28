package com.wildminds.liveengine.anim;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import com.wildminds.liveengine.anim.api.AnimatedBody;
import com.wildminds.liveengine.anim.event.EventRow;
import com.wildminds.liveengine.anim.event.EventTable;
import com.wildminds.liveengine.anim.event.ExpressionPlayer;
import com.wildminds.liveengine.anim.event.ExpressionSchedule;
import com.wildminds.liveengine.network.FaunaExpressionEventMessage;

public final class ExpressionEventClient {
   private static final Map<Integer, ExpressionSchedule> SCHEDULES = new HashMap<>();

   private ExpressionEventClient() {
   }

   public static void clear() {
      SCHEDULES.clear();
   }

   public static void accept(FaunaExpressionEventMessage msg) {
      Minecraft client = Minecraft.getInstance();
      if (client.level != null) {
         if (client.level.getEntity(msg.entityId()) instanceof AnimatedBody body) {
            EventTable table = tableFor(body);
            ExpressionSchedule schedule = SCHEDULES.computeIfAbsent(msg.entityId(), id -> new ExpressionSchedule());
            String due = schedule.accept(msg.key(), client.level.getGameTime(), table);
            if (due != null) {
               EventRow row = table.row(due);
               if (row != null) {
                  ExpressionPlayer.play(body, row);
               }
            }
         }
      }
   }

   public static void tick(AnimatedBody body, int entityId, long gameTime) {
      ExpressionSchedule schedule = SCHEDULES.get(entityId);
      if (schedule != null) {
         EventTable table = tableFor(body);

         for (String key : schedule.due(gameTime, table)) {
            EventRow row = table.row(key);
            if (row != null) {
               ExpressionPlayer.play(body, row);
            }
         }
      }
   }

   public static void fireLocal(AnimatedBody body, int entityId, String key, long gameTime) {
      EventTable table = tableFor(body);
      ExpressionSchedule schedule = SCHEDULES.computeIfAbsent(entityId, id -> new ExpressionSchedule());
      String due = schedule.accept(key, gameTime, table);
      if (due != null) {
         EventRow row = table.row(due);
         if (row != null) {
            ExpressionPlayer.play(body, row);
         }
      }
   }

   public static void forget(int entityId) {
      SCHEDULES.remove(entityId);
   }

   private static EventTable tableFor(AnimatedBody body) {
      return body.animEvents();
   }
}
