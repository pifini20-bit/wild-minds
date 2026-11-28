package pifini20bit.dominanceambitionbookofdragons.entity.base.dragon;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.debug.MindLog;
import com.wildminds.liveengine.platform.event.CommonEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryManager;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.BookStripMessage;

public final class AskReading {
   static final long DWELL_TICKS = 40L;
   static final double READ_RANGE = 48.0;
   static final double LOOK_MARGIN = 0.5;
   private static final int PERIOD = 2;
   private static final Map<UUID, AskReading.Reader> READERS = new HashMap<>();
   private static final String WAITS = "waits.";

   private AskReading() {
   }

   public static void init() {
      CommonEvents.SERVER_TICK_END.register(AskReading::tick);
      CommonEvents.PLAYER_LOGOUT.register((Consumer<ServerPlayer>)player -> READERS.remove(player.getUUID()));
   }

   static void say(DragonBase dragon, ServerPlayer player, String kind, String act) {
      if (!kind.equals("ask")) {
         deliver(dragon, player, kind, act);
      } else {
         READERS.computeIfAbsent(player.getUUID(), id -> new AskReading.Reader()).asks.putIfAbsent(dragon.getId(), "");
      }
   }

   private static void tick(MinecraftServer server) {
      if (server.getTickCount() % 2 == 0 && !READERS.isEmpty()) {
         Iterator<Entry<UUID, AskReading.Reader>> it = READERS.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, AskReading.Reader> entry = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
               it.remove();
            } else {
               AskReading.Reader reader = entry.getValue();
               reader.asks.keySet().removeIf(idx -> wild(player, idx) == null);
               reader.bodies.keySet().retainAll(reader.asks.keySet());
               if (!reader.asks.isEmpty()) {
                  long now = player.level().getGameTime();
                  DragonBase seen = looked(reader, player);
                  int id = seen == null ? -1 : seen.getId();
                  if (id != reader.looking) {
                     reader.looking = id;
                     reader.since = now;
                     reader.read = false;
                  }

                  if (seen != null && now - reader.since >= 40L) {
                     String act = seen.askFor(player);
                     if (act == null) {
                        act = seen.waitFor(player);
                     }

                     if (act != null) {
                        String body = body(seen);
                        if (!reader.read || !body.equals(reader.bodies.get(id)) || !sameAsk(act, reader.asks.get(id))) {
                           reader.asks.put(id, act);
                           reader.bodies.put(id, body);
                           reader.read = true;
                           deliver(seen, player, act.startsWith("waits.") ? act : "ask", act);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static String body(DragonBase dragon) {
      FaunaMind mind = dragon.faunaMind();
      return mind != null && mind.holder() != null ? mind.holder().id() : "";
   }

   private static boolean sameAsk(String act, String last) {
      return last != null && askOf(act).equals(askOf(last));
   }

   private static String askOf(String act) {
      int variant = act.indexOf(46);
      return !act.startsWith("waits.") && variant >= 0 ? act.substring(0, variant) : act;
   }

   private static DragonBase looked(AskReading.Reader reader, ServerPlayer player) {
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(player.getViewVector(1.0F).scale(48.0));
      DragonBase best = null;
      double bestDistance = Double.MAX_VALUE;

      for (int id : reader.asks.keySet()) {
         DragonBase d = wild(player, id);
         if (d != null) {
            AABB box = d.getBoundingBox().inflate(0.5);
            Vec3 hit = box.contains(eye) ? eye : (Vec3)box.clip(eye, end).orElse(null);
            if (hit != null) {
               double distance = eye.distanceToSqr(hit);
               if (!(distance >= bestDistance)) {
                  HitResult wall = player.level().clip(new ClipContext(eye, hit, Block.VISUAL, Fluid.NONE, player));
                  if (wall.getType() != Type.BLOCK || !(eye.distanceToSqr(wall.getLocation()) < distance - 1.0E-4)) {
                     bestDistance = distance;
                     best = d;
                  }
               }
            }
         }
      }

      return best;
   }

   private static DragonBase wild(ServerPlayer player, int id) {
      return player.level().getEntity(id) instanceof DragonBase d && d.isAlive() && !d.isTame() ? d : null;
   }

   private static void deliver(DragonBase dragon, ServerPlayer player, String kind, String act) {
      if (kind.equals("ask")) {
         DiscoveryManager.learn(player, dragon.getDragonType(), "ask:" + askOf(act));
      } else if (!kind.equals("sated") && !kind.equals("sniff") && !kind.equals("trapped") && !kind.startsWith("waits.")) {
         DiscoveryManager.learn(player, dragon.getDragonType(), "phase:" + kind);
      }

      ControlNetwork.sendToPlayer(new BookStripMessage(dragon.getId(), kind, act), player);
      MindLog.event(dragon.speciesId(), dragon.getUUID(), player.getUUID(), "READING " + kind + " " + act, dragon.level().getGameTime());
   }

   private static final class Reader {
      final Map<Integer, String> asks = new HashMap<>();
      final Map<Integer, String> bodies = new HashMap<>();
      int looking = -1;
      long since;
      boolean read;
   }
}
