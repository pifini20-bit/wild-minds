package com.wildminds.liveengine.anim.core.flow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.IntUnaryOperator;
import com.wildminds.liveengine.anim.core.clip.Channel;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Track;
import com.wildminds.liveengine.anim.core.limb.Ease;
import com.wildminds.liveengine.anim.core.limb.Smoothing;
import com.wildminds.liveengine.anim.core.molang.Molang;

public final class ClipBlend {
   private static final Molang.Variable LIFE_TIME = Molang.variable("query.life_time");
   private static final Molang.Variable ANIM_TIME = Molang.variable("query.anim_time");
   private static final double EPS = 1.0E-4;
   private final List<List<ClipBlend.Source>> lists;
   private final double[][] weight;
   private final double[][] raw;
   private final double[][] lead;
   private final double[][] pace;
   private final double[] total;
   private final double[] totalLead;
   private final double[] totalPace;
   private final double[] before;
   private final double[][] time;
   private final Clip[][] playing;
   private final boolean[][] keyed;
   private final IntUnaryOperator random;
   private double phase;
   private final Map<String, double[]> listSums = new LinkedHashMap<>();
   private final Map<String, double[]> out = new LinkedHashMap<>();

   public ClipBlend(List<List<ClipBlend.Source>> lists, IntUnaryOperator random) {
      this.lists = new ArrayList<>();

      for (List<ClipBlend.Source> list : lists) {
         this.lists.add(List.copyOf(list));
      }

      this.random = random;
      this.weight = new double[lists.size()][];
      this.raw = new double[lists.size()][];
      this.lead = new double[lists.size()][];
      this.pace = new double[lists.size()][];
      this.time = new double[lists.size()][];
      this.playing = new Clip[lists.size()][];
      this.keyed = new boolean[lists.size()][];
      this.total = new double[lists.size()];
      this.totalLead = new double[lists.size()];
      this.totalPace = new double[lists.size()];
      int longest = 0;

      for (List<ClipBlend.Source> list : lists) {
         longest = Math.max(longest, list.size());
      }

      this.before = new double[longest];

      for (int k = 0; k < lists.size(); k++) {
         int n = lists.get(k).size();
         this.weight[k] = new double[n];
         this.raw[k] = new double[n];
         this.lead[k] = new double[n];
         this.pace[k] = new double[n];
         this.time[k] = new double[n];
         this.playing[k] = new Clip[n];
         this.keyed[k] = new boolean[n];

         for (int i = 0; i < n; i++) {
            this.pick(k, i);
         }
      }
   }

   private void pick(int k, int i) {
      List<Clip> pool = this.lists.get(k).get(i).clips();
      Clip clip = pool.isEmpty() ? null : (pool.size() == 1 ? pool.get(0) : pool.get(this.random.applyAsInt(pool.size())));
      this.playing[k][i] = clip;
      this.keyed[k][i] = keyed(clip);
      this.time[k][i] = 0.0;
   }

   private static boolean keyed(Clip clip) {
      if (clip == null) {
         return false;
      } else {
         for (Track track : clip.tracks()) {
            for (int c = 0; c < 9; c++) {
               if (track.channel(c).totalLength() > 0.0) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public List<List<ClipBlend.Source>> lists() {
      return this.lists;
   }

   public double phase() {
      return this.phase;
   }

   public double weight(int list, int i) {
      return this.weight[list][i];
   }

   public double weight(String name) {
      for (int k = 0; k < this.lists.size(); k++) {
         List<ClipBlend.Source> list = this.lists.get(k);

         for (int i = 0; i < list.size(); i++) {
            if (list.get(i).name().equals(name)) {
               return this.weight[k][i];
            }
         }
      }

      return 0.0;
   }

   public static double[] cascade(double[] targets) {
      double[] out = new double[targets.length];
      double left = 1.0;

      for (int i = 0; i < targets.length; i++) {
         double t = Double.isNaN(targets[i]) ? 0.0 : Math.max(0.0, Math.min(1.0, targets[i]));
         out[i] = t * left;
         left -= out[i];
      }

      return out;
   }

   public void step(double dt, double[][] targets, double tempo, double speed) {
      double rate = 0.0;
      double beating = 0.0;

      for (int k = 0; k < this.lists.size(); k++) {
         List<ClipBlend.Source> list = this.lists.get(k);
         double[] shares = cascade(targets[k]);
         double[] was = this.before;
         System.arraycopy(this.weight[k], 0, was, 0, list.size());
         double curvedShare = 0.0;
         double curvedSum = 0.0;
         double rise = Double.MAX_VALUE;
         double fall = Double.MAX_VALUE;
         boolean curved = false;

         for (int i = 0; i < list.size(); i++) {
            ClipBlend.Source s = list.get(i);
            if (s.curve()) {
               this.raw[k][i] = damped(this.raw[k][i], this.lead[k], this.pace[k], i, shares[i], dt, shares[i] >= this.raw[k][i] ? s.rise() : s.fall());
               curvedShare += shares[i];
               curvedSum += this.raw[k][i];
               rise = Math.min(rise, s.rise());
               fall = Math.min(fall, s.fall());
               curved = true;
            } else {
               double ease = s.smooth() > 0.0 ? Ease.lag(dt, s.smooth()) : 1.0;
               this.weight[k][i] = Ease.step(was[i], shares[i], ease, dt / Math.max(1.0E-4, s.rise()), dt / Math.max(1.0E-4, s.fall()));
            }
         }

         if (curved) {
            this.total[k] = damped(this.total[k], this.totalLead, this.totalPace, k, curvedShare, dt, curvedShare >= this.total[k] ? rise : fall);
         }

         for (int ix = 0; ix < list.size(); ix++) {
            ClipBlend.Source s = list.get(ix);
            if (s.curve()) {
               this.weight[k][ix] = curvedSum > 1.0E-4 ? Math.min(1.0, this.raw[k][ix] * this.total[k] / curvedSum) : 0.0;
            }

            if (was[ix] <= 1.0E-4 && this.weight[k][ix] > 1.0E-4) {
               this.pick(k, ix);
            }

            if (s.beats() && this.weight[k][ix] > 1.0E-4) {
               rate += this.weight[k][ix] * s.beat();
               beating += this.weight[k][ix];
            }

            if (s.clock() == ClipBlend.Clock.SPEED && s.speed() > 0.0) {
               double run = s.max() > 0.0 ? Math.min(speed, s.max() * s.speed()) : speed;
               this.time[k][ix] = this.time[k][ix] + (s.reverse() ? -run : run) / s.speed() * dt;
            } else if (s.clock() == ClipBlend.Clock.WALL) {
               this.time[k][ix] = this.time[k][ix] + (s.reverse() ? -dt : dt);
            }
         }
      }

      if (beating > 1.0E-4) {
         this.phase += rate / beating * tempo * dt / 20.0;
      }
   }

   private static double damped(double value, double[] lead, double[] speed, int at, double target, double dt, double ticks) {
      if (!Smoothing.on) {
         lead[at] = target;
         speed[at] = 0.0;
         return target;
      } else {
         double omega = 6.3 / Math.max(1.0E-4, ticks);
         double decay = Math.exp(-omega * dt);
         lead[at] = target + (lead[at] - target) * decay;
         double x0 = value - lead[at];
         double c = speed[at] + omega * x0;
         double w = lead[at] + (x0 + c * dt) * decay;
         double v = (speed[at] - omega * c * dt) * decay;
         if (w <= 0.0 || w >= 1.0) {
            w = Math.max(0.0, Math.min(1.0, w));
            v = 0.0;
         }

         speed[at] = v;
         return w;
      }
   }

   public void pose(double wallSeconds, ClipBlend.Sink sink) {
      this.out.clear();

      for (int k = 0; k < this.lists.size(); k++) {
         List<ClipBlend.Source> list = this.lists.get(k);
         this.listSums.clear();

         for (int i = 0; i < list.size(); i++) {
            double w = this.weight[k][i];
            Clip clip = this.playing[k][i];
            if (!(w <= 1.0E-4) && clip != null) {
               ClipBlend.Source s = list.get(i);
               double tick = this.tick(s, clip, k, i, wallSeconds);
               LIFE_TIME.set(tick / 20.0);
               ANIM_TIME.set(tick / 20.0);

               for (Track track : clip.tracks()) {
                  double[] sum = this.listSums.computeIfAbsent(track.bone(), b -> new double[18]);

                  for (int group = 0; group < 9; group += 3) {
                     if (!track.channel(group).isEmpty()) {
                        for (int c = group; c < group + 3; c++) {
                           Channel channel = track.channel(c);
                           sum[c] += w * (channel.isEmpty() ? 0.0 : channel.value(tick, null));
                           sum[9 + c] = sum[9 + c] + w;
                        }
                     }
                  }
               }
            }
         }

         for (Entry<String, double[]> e : this.listSums.entrySet()) {
            double[] sum = e.getValue();
            double[] acc = this.out.computeIfAbsent(e.getKey(), b -> new double[18]);

            for (int c = 0; c < 9; c++) {
               if (!(sum[9 + c] <= 1.0E-4)) {
                  double share = Math.min(1.0, sum[9 + c]);
                  double v = sum[c] / sum[9 + c];
                  acc[c] = acc[c] * (1.0 - share) + v * share;
                  acc[9 + c] = acc[9 + c] + share * (1.0 - acc[9 + c]);
               }
            }
         }
      }

      LIFE_TIME.set(wallSeconds);
      ANIM_TIME.set(0.0);

      for (Entry<String, double[]> e : this.out.entrySet()) {
         double[] acc = e.getValue();

         for (int cx = 0; cx < 9; cx++) {
            if (acc[9 + cx] > 1.0E-4) {
               sink.write(e.getKey(), cx, acc[cx] / acc[9 + cx], acc[9 + cx]);
            }
         }
      }
   }

   private double tick(ClipBlend.Source s, Clip clip, int k, int i, double wallSeconds) {
      double tick;
      if (s.beats()) {
         tick = this.phase / s.beat() * 20.0;
      } else if (s.clock() != ClipBlend.Clock.SPEED && s.clock() != ClipBlend.Clock.WALL) {
         tick = wallSeconds * 20.0;
      } else {
         tick = this.time[k][i];
      }

      double length = clip.length();
      if (this.keyed[k][i] && !(length <= 0.0)) {
         if (s.behavior() == ClipBlend.Behavior.HOLD) {
            return Math.max(0.0, Math.min(tick, length));
         } else {
            tick %= length;
            return tick < 0.0 ? tick + length : tick;
         }
      } else {
         return tick;
      }
   }

   public static enum Behavior {
      LOOP,
      HOLD;
   }

   public static enum Clock {
      BEAT,
      SPEED,
      WALL;
   }

   public interface Sink {
      void write(String var1, int var2, double var3, double var5);
   }

   public record Source(
      String name,
      List<Clip> clips,
      ClipBlend.Clock clock,
      double beat,
      double speed,
      double max,
      boolean reverse,
      ClipBlend.Behavior behavior,
      double rise,
      double fall,
      double smooth,
      boolean curve
   ) {
      public Source(
         String name,
         List<Clip> clips,
         ClipBlend.Clock clock,
         double beat,
         double speed,
         double max,
         boolean reverse,
         ClipBlend.Behavior behavior,
         double rise,
         double fall,
         double smooth
      ) {
         this(name, clips, clock, beat, speed, max, reverse, behavior, rise, fall, smooth, false);
      }

      public boolean beats() {
         return this.clock == ClipBlend.Clock.BEAT && this.beat > 0.0;
      }
   }
}
