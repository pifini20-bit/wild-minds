package com.wildminds.liveengine.anim.core.flow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.limb.Ease;
import com.wildminds.liveengine.anim.core.molang.Expression;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;

public final class Drive {
   private static final double HELD = 0.5;
   private static final double EPS = 1.0E-4;
   private static final Expression SPEED = Expression.parse("q.horiz_speed");
   private final DriveSpec spec;
   private final Clip[] clips;
   private final ClipBlend blend;
   private final Consumer<String> events;
   private final Consumer<String> wakes;
   private final double[] medium;
   private final double[][] targets;
   private final boolean[][] awake;
   private final IntUnaryOperator random;
   private final double[][] spellLeft;
   private final double[][] spellWait;
   private final boolean[][] spellPlayed;
   private final Set<String> ended = new HashSet<>();
   private final Set<String> endedBefore = new HashSet<>();
   private boolean steps;
   private boolean stepsMoving;
   private boolean clipSteps;
   private Map<String, Double> gaitWeights = Map.of();
   private Set<String> limbsOff = Set.of();

   public Drive(DriveSpec spec, String prefix, Function<String, Clip> clips, IntUnaryOperator random, Consumer<String> events) {
      this(spec, prefix, clips, random, events, name -> {});
   }

   public Drive(DriveSpec spec, String prefix, Function<String, Clip> clips, IntUnaryOperator random, Consumer<String> events, Consumer<String> wakes) {
      this.spec = spec;
      this.events = events;
      this.wakes = wakes;
      this.clips = resolve(spec, prefix, clips);
      List<List<ClipBlend.Source>> lists = new ArrayList<>();
      List<double[]> targets = new ArrayList<>();
      List<boolean[]> awake = new ArrayList<>();
      int at = 0;

      for (DriveSpec.Medium medium : spec.mediums()) {
         for (DriveSpec.Group group : medium.groups()) {
            List<ClipBlend.Source> list = new ArrayList<>();

            for (Entry<String, DriveSpec.Entry> e : group.entries().entrySet()) {
               DriveSpec.Entry entry = e.getValue();
               List<Clip> pool = new ArrayList<>();

               for (int n = entry.clips(e.getKey()).size(); n > 0; n--) {
                  Clip clip = this.clips[at++];
                  if (clip != null) {
                     pool.add(clip);
                  }
               }

               Double beat = medium.beat().get(e.getKey());
               ClipBlend.Clock clock = beat != null ? ClipBlend.Clock.BEAT : (entry.speed() > 0.0 ? ClipBlend.Clock.SPEED : ClipBlend.Clock.WALL);
               list.add(
                  new ClipBlend.Source(
                     e.getKey(),
                     pool,
                     clock,
                     beat == null ? 0.0 : beat,
                     entry.speed(),
                     entry.max(),
                     entry.reverse(),
                     entry.hold() ? ClipBlend.Behavior.HOLD : ClipBlend.Behavior.LOOP,
                     entry.rise(),
                     entry.fall(),
                     entry.smooth(),
                     entry.curve()
                  )
               );
            }

            lists.add(list);
            targets.add(new double[list.size()]);
            awake.add(new boolean[list.size()]);
         }
      }

      this.blend = new ClipBlend(lists, random);
      this.random = random;
      this.medium = new double[spec.mediums().size()];
      this.targets = targets.toArray(new double[0][]);
      this.awake = awake.toArray(new boolean[0][]);
      this.spellLeft = new double[this.targets.length][];
      this.spellWait = new double[this.targets.length][];
      this.spellPlayed = new boolean[this.targets.length][];

      for (int k = 0; k < this.targets.length; k++) {
         this.spellPlayed[k] = new boolean[this.targets[k].length];
         this.spellLeft[k] = new double[this.targets[k].length];
         this.spellWait[k] = new double[this.targets[k].length];
         Arrays.fill(this.spellWait[k], Double.NaN);
      }
   }

   private static Clip[] resolve(DriveSpec spec, String prefix, Function<String, Clip> clips) {
      List<Clip> out = new ArrayList<>();

      for (DriveSpec.Medium medium : spec.mediums()) {
         for (DriveSpec.Group group : medium.groups()) {
            for (Entry<String, DriveSpec.Entry> e : group.entries().entrySet()) {
               for (String name : e.getValue().clips(e.getKey())) {
                  out.add(clips.apply(prefix + name));
               }
            }
         }
      }

      return out.toArray(new Clip[0]);
   }

   public DriveSpec spec() {
      return this.spec;
   }

   public ClipBlend blend() {
      return this.blend;
   }

   public double mediumWeight(int medium) {
      return this.medium[medium];
   }

   public double target(int list, int entry) {
      return this.targets[list][entry];
   }

   public double weight(String name) {
      return this.blend.weight(name);
   }

   public boolean stepsAllowed() {
      return this.steps;
   }

   public boolean stepsMoving() {
      return this.stepsMoving;
   }

   public Map<String, Double> gaitWeights() {
      return this.gaitWeights;
   }

   public boolean clipSteps() {
      return this.clipSteps;
   }

   public Set<String> limbsOff() {
      return this.limbsOff;
   }

   public void apply(double dt, double wallSeconds, Skeleton skeleton, Drive.Base memory) {
      double tempo = 1.0;
      int k = 0;

      for (int m = 0; m < this.spec.mediums().size(); m++) {
         DriveSpec.Medium med = this.spec.mediums().get(m);
         double want = clamp(med.when().eval(0.0));
         double was = this.medium[m];
         this.medium[m] = Ease.step(this.medium[m], want, 1.0, dt / Math.max(1.0E-4, med.rise()), dt / Math.max(1.0E-4, med.fall()));
         if (was <= 1.0E-4 && this.medium[m] > 1.0E-4) {
            this.wakes.accept(med.name());
         }

         if (this.medium[m] > 1.0E-4) {
            tempo = med.tempo().eval(1.0);
         }

         for (DriveSpec.Group group : med.groups()) {
            double gate = this.medium[m] <= 1.0E-4 ? 0.0 : clamp(group.when().eval(0.0));
            int i = 0;

            for (Entry<String, DriveSpec.Entry> e : group.entries().entrySet()) {
               DriveSpec.Entry entry = e.getValue();
               double g = entry.silent() ? this.medium[m] : this.medium[m] * gate;
               double target = g <= 1.0E-4 ? 0.0 : g * clamp(entry.when().eval(0.0));
               if (entry.spells()) {
                  target = this.spell(k, i, e.getKey(), entry, target, dt);
               }

               this.targets[k][i++] = target;
            }

            k++;
         }
      }

      this.endedBefore.clear();
      this.endedBefore.addAll(this.ended);
      this.ended.clear();
      this.blend.step(dt, this.targets, tempo, Math.max(0.0, SPEED.eval(0.0)));
      this.legs();
      boolean any = false;

      for (double w : this.medium) {
         any |= w > 1.0E-4;
      }

      if (any && skeleton != null && memory != null) {
         this.blend.pose(wallSeconds, (name, c, value, cover) -> {
            Bone bone = skeleton.getBoneOrNull(name);
            if (bone != null) {
               write(bone, memory, c, value, cover);
            }
         });
      }
   }

   private double spell(int k, int i, String name, DriveSpec.Entry entry, double target, double dt) {
      if (target <= 1.0E-4) {
         if (this.spellPlayed[k][i]) {
            this.ended.add(name);
         }

         this.spellPlayed[k][i] = false;
         this.spellLeft[k][i] = 0.0;
         this.spellWait[k][i] = Double.NaN;
         return 0.0;
      } else {
         if (Double.isNaN(this.spellWait[k][i])) {
            this.spellWait[k][i] = this.draw();
         }

         if (this.spellLeft[k][i] > 0.0) {
            this.spellLeft[k][i] = this.spellLeft[k][i] - dt;
            if (this.spellLeft[k][i] <= 0.0) {
               this.spellWait[k][i] = this.draw();
            }

            return target;
         } else {
            String after = entry.spellAfter();
            if (after == null || !this.ended.contains(after) && !this.endedBefore.contains(after)) {
               this.spellWait[k][i] = this.spellWait[k][i] - dt / Math.max(1.0, entry.spellGap().eval(0.0));
            } else {
               this.spellWait[k][i] = 0.0;
            }

            if (this.spellWait[k][i] <= 1.0E-9) {
               this.spellLeft[k][i] = Math.max(dt, entry.spellOn().eval(0.0));
               this.spellPlayed[k][i] = true;
            }

            return 0.0;
         }
      }
   }

   private double draw() {
      return 0.5 + this.random.applyAsInt(1000) / 1000.0;
   }

   private static String entryName(DriveSpec.Group group, int index) {
      int i = 0;

      for (String name : group.entries().keySet()) {
         if (i++ == index) {
            return name;
         }
      }

      return "?";
   }

   private static double clamp(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   private static void write(Bone bone, Drive.Base memory, int c, double value, double cover) {
      int i = bone.index();
      float w = (float)Math.min(1.0, cover);
      switch (c) {
         case 0:
            bone.setRotX(bone.restX() + (float)value * w);
            break;
         case 1:
            bone.setRotY(bone.restY() + (float)value * w);
            break;
         case 2:
            bone.setRotZ(bone.restZ() + (float)value * w);
            break;
         case 3:
            bone.setPosX((float)value * w);
            break;
         case 4:
            bone.setPosY((float)value * w);
            break;
         case 5:
            bone.setPosZ((float)value * w);
            break;
         case 6:
            bone.setScaleX(1.0F + ((float)value - 1.0F) * w);
            break;
         case 7:
            bone.setScaleY(1.0F + ((float)value - 1.0F) * w);
            break;
         default:
            bone.setScaleZ(1.0F + ((float)value - 1.0F) * w);
      }

      if (c < 3) {
         memory.rotation(i, bone.getRotX(), bone.getRotY(), bone.getRotZ());
      } else if (c < 6) {
         memory.position(i, bone.getPosX(), bone.getPosY(), bone.getPosZ());
      } else {
         memory.scale(i, bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
      }
   }

   private void legs() {
      double standing = 0.0;
      double striding = 0.0;
      Map<String, Double> gaits = null;
      boolean planting = false;
      boolean strafing = false;
      Set<String> off = null;
      int k = 0;

      for (DriveSpec.Medium medium : this.spec.mediums()) {
         for (DriveSpec.Group group : medium.groups()) {
            double clips = 0.0;
            int i = 0;

            for (DriveSpec.Entry entry : group.entries().values()) {
               if (!entry.silent()) {
                  clips += this.blend.weight(k, i);
               }

               i++;
            }

            boolean playing = clips >= 0.5;
            i = 0;

            for (DriveSpec.Entry entry : group.entries().values()) {
               double w = this.blend.weight(k, i);
               boolean on = w > 1.0E-4;
               if (on && !this.awake[k][i]) {
                  if (entry.onEnter() != null) {
                     this.events.accept(entry.onEnter());
                  }

                  this.wakes.accept(medium.name() + "." + group.name() + "." + entryName(group, i));
               }

               this.awake[k][i] = on;
               if (entry.steps() && !playing) {
                  if (entry.stepsMoving()) {
                     striding += w;
                  } else {
                     standing += w;
                  }

                  if (entry.gait() != null && w > 1.0E-4) {
                     if (gaits == null) {
                        gaits = new HashMap<>();
                     }

                     gaits.merge(entry.gait(), w, Double::sum);
                  }

                  if (entry.stepsMoving() && this.targets[k][i] > 1.0E-4) {
                     strafing = true;
                  }
               }

               if (on && entry.clipSteps()) {
                  planting = true;
               }

               if (w > 0.5 && !entry.limbsOff().isEmpty()) {
                  if (off == null) {
                     off = new HashSet<>();
                  }

                  off.addAll(entry.limbsOff());
               }

               i++;
            }

            k++;
         }
      }

      this.steps = standing + striding >= 0.5;
      this.stepsMoving = strafing;
      this.clipSteps = planting;
      this.gaitWeights = gaits == null ? Map.of() : Map.copyOf(gaits);
      this.limbsOff = off == null ? Set.of() : Set.copyOf(off);
   }

   public interface Base {
      void rotation(int var1, float var2, float var3, float var4);

      void position(int var1, float var2, float var3, float var4);

      void scale(int var1, float var2, float var3, float var4);
   }
}
