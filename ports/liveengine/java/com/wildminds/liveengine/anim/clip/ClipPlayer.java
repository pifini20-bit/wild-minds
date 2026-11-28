package com.wildminds.liveengine.anim.clip;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.clip.Channel;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Easing;
import com.wildminds.liveengine.anim.core.clip.Track;
import com.wildminds.liveengine.anim.core.molang.Molang;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.anim.core.rig.Skeleton;
import com.wildminds.liveengine.anim.v2.LayerSpec;
import com.wildminds.liveengine.body.anim.binding.PlayBehavior;

public final class ClipPlayer {
   private static final Molang.Variable ANIM_TIME = Molang.variable("query.anim_time");
   private final Map<String, ClipPlayer.Layer> layers = new LinkedHashMap<>();

   public ClipPlayer.Layer add(String name, float transitionTicks, Easing easing) {
      ClipPlayer.Layer layer = new ClipPlayer.Layer(name, transitionTicks, easing);
      this.layers.put(name, layer);
      return layer;
   }

   public ClipPlayer.Layer layer(String name) {
      return this.layers.get(name);
   }

   public Iterable<ClipPlayer.Layer> layers() {
      return this.layers.values();
   }

   public void claim(List<LayerSpec> declared, Function<String, com.wildminds.liveengine.anim.mask.BoneMask> maskFor, Set<String> bones) {
      for (LayerSpec spec : declared) {
         ClipPlayer.Layer controller = this.layer(spec.name());
         if (controller != null) {
            if (spec.mode() == LayerSpec.Mode.ADDITIVE) {
               controller.additive(true);
            }

            com.wildminds.liveengine.anim.mask.BoneMask mask = maskFor.apply(spec.name());
            if (mask.filters()) {
               List<String> named = new ArrayList<>();
               boolean allowList = !mask.patterns().isEmpty();

               for (String bone : bones) {
                  if (mask.allows(bone) == allowList) {
                     named.add(bone);
                  }
               }

               controller.mask(allowList ? BoneMask.only(named) : BoneMask.except(named));
            }
         }
      }
   }

   public void update(BoneMemory memory, double animTime, Consumer<String> voice) {
      Skeleton skeleton = memory.skeleton();
      if (skeleton.rig().size() != 0) {
         for (ClipPlayer.Layer layer : this.layers.values()) {
            layer.enter(skeleton, memory, animTime);
         }

         for (ClipPlayer.Layer layer : this.layers.values()) {
            layer.update(skeleton, memory, animTime, voice);
         }
      }
   }

   public List<Clip> playing() {
      List<Clip> out = new ArrayList<>();

      for (ClipPlayer.Layer layer : this.layers.values()) {
         if (!layer.stopped() && layer.clip() != null) {
            out.add(layer.clip());
         }
      }

      return out;
   }

   public static final class Layer {
      private final String name;
      private float transitionTicks;
      private Easing easing;
      private boolean additive;
      private BoneMask mask = BoneMask.ALL;
      private double weight = 1.0;
      private double speed = 1.0;
      private ClipPlayer.Layer.State state = ClipPlayer.Layer.State.STOP;
      private Clip clip;
      private PlayBehavior behavior;
      private Clip pending;
      private PlayBehavior pendingBehavior;
      private double tick;
      private double lastAnimTime = Double.NaN;
      private boolean entered;
      private final Map<String, float[]> from = new LinkedHashMap<>();
      private final Set<Clip.Sound> voiced = new HashSet<>();
      private final float[] values = new float[9];
      private final boolean[] keyed = new boolean[3];

      private Layer(String name, float transitionTicks, Easing easing) {
         this.name = name;
         this.transitionTicks = transitionTicks;
         this.easing = easing;
      }

      public String name() {
         return this.name;
      }

      public void additive(boolean additive) {
         this.additive = additive;
      }

      public void mask(BoneMask mask) {
         this.mask = mask == null ? BoneMask.ALL : mask;
      }

      public void weight(double weight) {
         this.weight = Double.isNaN(weight) ? 0.0 : Math.max(0.0, Math.min(1.0, weight));
      }

      public void speed(double speed) {
         this.speed = speed;
      }

      public float transitionTicks() {
         return this.transitionTicks;
      }

      public void transitionTicks(float ticks) {
         this.transitionTicks = ticks;
      }

      public Easing easing() {
         return this.easing;
      }

      public void easing(Easing easing) {
         this.easing = easing;
      }

      public Clip clip() {
         return this.clip;
      }

      public boolean stopped() {
         return this.state == ClipPlayer.Layer.State.STOP;
      }

      public boolean silent() {
         return this.clip == null && this.pending == null;
      }

      public void play(Clip next, PlayBehavior how) {
         if (this.state == ClipPlayer.Layer.State.STOP || next != this.clip || how != this.behavior || this.pending != null) {
            this.pending = next;
            this.pendingBehavior = how;
            this.state = ClipPlayer.Layer.State.TRANSITION;
            this.entered = false;
         }
      }

      public void cancel() {
         this.clip = null;
         this.behavior = null;
         this.pending = null;
      }

      private void enter(Skeleton skeleton, BoneMemory memory, double animTime) {
         if (Double.isNaN(this.lastAnimTime)) {
            this.lastAnimTime = animTime;
         }

         if (this.state == ClipPlayer.Layer.State.TRANSITION && !this.entered) {
            this.enterTransition(skeleton, memory, this.lastAnimTime);
         }
      }

      private void update(Skeleton skeleton, BoneMemory memory, double animTime, Consumer<String> voice) {
         this.advance(animTime);
         switch (this.state) {
            case STOP:
            default:
               break;
            case TRANSITION:
               if (this.tick >= this.transitionTicks) {
                  this.state = ClipPlayer.Layer.State.PLAY;
                  this.restart(animTime);
                  this.play(skeleton, memory, animTime, voice);
               } else if (this.clip != null) {
                  this.transition(skeleton, memory);
               }
               break;
            case PLAY:
            case HOLD:
               this.play(skeleton, memory, animTime, voice);
         }
      }

      private void advance(double animTime) {
         double delta = Math.max(0.0, animTime - this.lastAnimTime);
         double rate = this.state == ClipPlayer.Layer.State.TRANSITION ? Math.abs(this.speed) : this.speed;
         this.tick += rate * delta;
         if (this.tick < 0.0 && this.state != ClipPlayer.Layer.State.TRANSITION) {
            double length = this.clip == null ? 0.0 : this.clip.length();
            this.tick = this.clip != null && length > 0.0 && this.behavior == PlayBehavior.LOOP ? this.tick % length + length : 0.0;
         }

         this.lastAnimTime = animTime;
      }

      private void restart(double animTime) {
         this.tick = 0.0;
         this.lastAnimTime = animTime;
      }

      private void enterTransition(Skeleton skeleton, BoneMemory memory, double animTime) {
         this.entered = true;
         this.restart(animTime);
         this.voiced.clear();
         if (this.pending != null) {
            this.clip = this.pending;
            this.behavior = this.pendingBehavior;
            this.pending = null;
            this.from.clear();

            for (Track track : this.clip.tracks()) {
               Bone bone = skeleton.getBoneOrNull(track.bone());
               if (bone != null) {
                  int i = bone.index();
                  float[] start = new float[9];

                  for (int c = 0; c < 9; c++) {
                     start[c] = memory.saved(i, c);
                  }

                  this.from.put(track.bone(), start);
               }
            }
         }
      }

      private void play(Skeleton skeleton, BoneMemory memory, double animTime, Consumer<String> voice) {
         if (this.clip == null) {
            this.voiced.clear();
            this.state = ClipPlayer.Layer.State.STOP;
         } else {
            if (this.tick >= this.clip.length()) {
               switch (this.behavior) {
                  case LOOP:
                     this.restart(animTime);
                     this.voiced.clear();
                     break;
                  case HOLD_ON_LAST_FRAME:
                     this.state = ClipPlayer.Layer.State.HOLD;
                     break;
                  default:
                     this.state = ClipPlayer.Layer.State.STOP;
                     return;
               }
            }

            double at = Math.max(0.0, Math.min(this.tick, this.clip.length()));
            ClipPlayer.ANIM_TIME.set(at / 20.0);

            for (Track track : this.clip.tracks()) {
               Bone bone = skeleton.getBoneOrNull(track.bone());
               if (bone != null && this.mask.includes(bone)) {
                  this.keyed[0] = this.sample(track, 0, at);
                  this.keyed[1] = this.sample(track, 3, at);
                  this.keyed[2] = this.sample(track, 6, at);
                  this.write(bone, memory);
               }
            }

            for (Clip.Sound sound : this.clip.sounds()) {
               if (at >= sound.tick() && this.voiced.add(sound)) {
                  voice.accept(sound.effect());
               }
            }
         }
      }

      private void transition(Skeleton skeleton, BoneMemory memory) {
         double at = Math.min(this.tick, (double)this.transitionTicks);
         ClipPlayer.ANIM_TIME.set(0.0);

         for (Track track : this.clip.tracks()) {
            Bone bone = skeleton.getBoneOrNull(track.bone());
            float[] start = this.from.get(track.bone());
            if (bone != null && start != null && this.mask.includes(bone)) {
               this.keyed[0] = track.rotates();
               if (this.keyed[0]) {
                  this.values[0] = this.eased(at, start[0] - bone.restX(), this.first(track.channel(0)));
                  this.values[1] = this.eased(at, start[1] - bone.restY(), this.first(track.channel(1)));
                  this.values[2] = this.eased(at, start[2] - bone.restZ(), this.first(track.channel(2)));
               }

               this.keyed[1] = true;
               this.values[3] = this.eased(at, start[3], this.first(track.channel(3)));
               this.values[4] = this.eased(at, start[4], this.first(track.channel(4)));
               this.values[5] = this.eased(at, start[5], this.first(track.channel(5)));
               this.keyed[2] = track.scales();
               if (this.keyed[2]) {
                  this.values[6] = this.eased(at, start[6], this.first(track.channel(6)));
                  this.values[7] = this.eased(at, start[7], this.first(track.channel(7)));
                  this.values[8] = this.eased(at, start[8], this.first(track.channel(8)));
               }

               this.write(bone, memory);
            }
         }
      }

      private float eased(double at, double start, double end) {
         return (float)Easing.lerp(null, at, this.transitionTicks, start, end, this.easing);
      }

      private double first(Channel channel) {
         return channel.isEmpty() ? 0.0 : channel.value(0.0, this.easing);
      }

      private boolean sample(Track track, int at, double t) {
         if (track.channel(at).isEmpty()) {
            return false;
         } else {
            this.values[at] = (float)track.channel(at).value(t, this.easing);
            this.values[at + 1] = (float)track.channel(at + 1).value(t, this.easing);
            this.values[at + 2] = (float)track.channel(at + 2).value(t, this.easing);
            return true;
         }
      }

      private void write(Bone bone, BoneMemory memory) {
         if (!(this.weight <= 0.0)) {
            int i = bone.index();
            float w = (float)this.weight;
            boolean blend = this.additive || this.weight < 1.0;
            if (this.keyed[0]) {
               float x = this.values[0] + bone.restX();
               float y = this.values[1] + bone.restY();
               float z = this.values[2] + bone.restZ();
               if (blend) {
                  boolean layered = memory.writtenThisFrame(i, 0);
                  float bx = layered ? bone.getRotX() : bone.restX();
                  float by = layered ? bone.getRotY() : bone.restY();
                  float bz = layered ? bone.getRotZ() : bone.restZ();
                  if (this.additive) {
                     x = bx + (x - bone.restX()) * w;
                     y = by + (y - bone.restY()) * w;
                     z = bz + (z - bone.restZ()) * w;
                  } else {
                     x = bx + (x - bx) * w;
                     y = by + (y - by) * w;
                     z = bz + (z - bz) * w;
                  }
               }

               bone.setRotX(x);
               bone.setRotY(y);
               bone.setRotZ(z);
               memory.wrote(i, 0, x, y, z);
            }

            if (this.keyed[1]) {
               float x = this.values[3];
               float y = this.values[4];
               float z = this.values[5];
               if (blend) {
                  boolean layered = memory.writtenThisFrame(i, 1);
                  float bx = layered ? bone.getPosX() : 0.0F;
                  float by = layered ? bone.getPosY() : 0.0F;
                  float bz = layered ? bone.getPosZ() : 0.0F;
                  if (this.additive) {
                     x = bx + x * w;
                     y = by + y * w;
                     z = bz + z * w;
                  } else {
                     x = bx + (x - bx) * w;
                     y = by + (y - by) * w;
                     z = bz + (z - bz) * w;
                  }
               }

               bone.setPosX(x);
               bone.setPosY(y);
               bone.setPosZ(z);
               memory.wrote(i, 1, x, y, z);
            }

            if (this.keyed[2]) {
               float x = this.values[6];
               float y = this.values[7];
               float z = this.values[8];
               if (blend) {
                  boolean layered = memory.writtenThisFrame(i, 2);
                  float bx = layered ? bone.getScaleX() : 1.0F;
                  float by = layered ? bone.getScaleY() : 1.0F;
                  float bz = layered ? bone.getScaleZ() : 1.0F;
                  if (this.additive) {
                     x = bx * (1.0F + (x - 1.0F) * w);
                     y = by * (1.0F + (y - 1.0F) * w);
                     z = bz * (1.0F + (z - 1.0F) * w);
                  } else {
                     x = bx + (x - bx) * w;
                     y = by + (y - by) * w;
                     z = bz + (z - bz) * w;
                  }
               }

               bone.setScaleX(x);
               bone.setScaleY(y);
               bone.setScaleZ(z);
               memory.wrote(i, 2, x, y, z);
            }
         }
      }

      private static enum State {
         STOP,
         TRANSITION,
         PLAY,
         HOLD;
      }
   }
}
