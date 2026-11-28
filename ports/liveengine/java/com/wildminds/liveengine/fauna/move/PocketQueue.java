package com.wildminds.liveengine.fauna.move;

import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import com.wildminds.liveengine.fauna.api.AnimalHandle;

public final class PocketQueue {
   public static final int CELLS_PER_TICK = 1024;
   static final int CELL_CAP = 16384;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "fauna-pocket");
      t.setDaemon(true);
      return t;
   });
   private static final ArrayDeque<PocketQueue.Entry> WAITING = new ArrayDeque<>();
   private static final ConcurrentLinkedQueue<Runnable> DONE = new ConcurrentLinkedQueue<>();
   @Nullable
   private static PocketFill running;
   private static boolean inFlight;
   private static long measured;
   private static long cells;
   private static int deepest;

   private PocketQueue() {
   }

   static void enqueue(AnimalHandle handle, Pocket pocket) {
      pocket.queued = true;
      pocket.again = false;
      WAITING.add(new PocketQueue.Entry(handle, pocket));
      deepest = Math.max(deepest, WAITING.size());
   }

   public static void tick() {
      Runnable done;
      while ((done = DONE.poll()) != null) {
         done.run();
      }

      if (!inFlight) {
         if (running == null) {
            running = next();
         }

         if (running != null) {
            PocketFill fill = running;
            inFlight = true;
            WORKER.execute(() -> {
               PocketFill.Verdict verdict;
               try {
                  verdict = fill.step(1024);
               } catch (RuntimeException var3) {
                  verdict = null;
               }

               PocketFill.Verdict answer = verdict;
               DONE.add(() -> settle(fill, answer));
            });
         }
      }
   }

   private static void settle(PocketFill fill, @Nullable PocketFill.Verdict verdict) {
      inFlight = false;
      boolean alive = fill.handle.entity().isAlive() && !fill.handle.entity().isRemoved();
      if (verdict != PocketFill.Verdict.MORE || !alive || fill.expanded() >= 16384) {
         running = null;
         cells = cells + fill.expanded();
         measured++;
         Pocket pocket = fill.pocket;
         if (alive && verdict != null) {
            Pocket.State state = verdict == PocketFill.Verdict.TRAPPED ? Pocket.State.TRAPPED : Pocket.State.FREE;
            pocket.measured(state, fill.range, fill.at, fill.cells());
         }

         fill.release();
         pocket.queued = false;
         if (alive && pocket.again) {
            pocket.again = false;
            enqueue(fill.handle, pocket);
         }
      }
   }

   @Nullable
   private static PocketFill next() {
      PocketQueue.Entry entry;
      while ((entry = WAITING.poll()) != null) {
         LivingEntity body = entry.handle().entity();
         if (body.isAlive() && !body.isRemoved()) {
            PocketFill fill = PocketFill.begin(entry.handle(), entry.pocket());
            if (fill != null) {
               return fill;
            }

            entry.pocket().measured(Pocket.State.NONE, entry.pocket().reach(), entry.handle().bodyPosition(), null);
            entry.pocket().queued = false;
         } else {
            entry.pocket().queued = false;
         }
      }

      return null;
   }

   public static String stats() {
      return "measured " + measured + " cells " + cells + " waiting " + WAITING.size() + " deepest " + deepest;
   }

   public static void clear() {
      for (PocketQueue.Entry entry : WAITING) {
         entry.pocket().queued = false;
      }

      WAITING.clear();
   }

   private record Entry(AnimalHandle handle, Pocket pocket) {
   }
}
