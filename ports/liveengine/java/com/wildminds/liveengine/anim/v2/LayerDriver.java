package com.wildminds.liveengine.anim.v2;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.IntUnaryOperator;
import com.wildminds.liveengine.anim.clip.ClipPlayer;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.Easing;
import com.wildminds.liveengine.anim.core.molang.SignalView;
import com.wildminds.liveengine.body.anim.binding.PlayBehavior;

public final class LayerDriver {
   private final Map<String, String> lastKey = new HashMap<>();
   private final Map<String, String> interrupts = new HashMap<>();
   private final Map<String, Long> feetTaken = new HashMap<>();
   private boolean feetHeld;
   private static final int WAKE_TICKS = 5;
   private int wake;
   private final Map<String, Float> weights = new HashMap<>();
   private final Map<String, Float> lastWeights = new HashMap<>();
   private final Map<String, StateSpec> lastWeighted = new HashMap<>();
   private final Map<String, ControllerMachine> machines = new HashMap<>();
   private BindingsV2 machineTable;
   private final Set<String> suppressedLayers = new HashSet<>();
   private String machinePrefix;
   private static final float WEIGHT_EPSILON = 0.005F;
   private static final float ANIM_SPEED_SMOOTHING = 0.2F;

   public void woke() {
      this.wake = 5;
   }

   public void ticked() {
      if (this.wake > 0) {
         this.wake--;
      }
   }

   public void leave(String mode, String next, BindingsV2 table, LayerDriver.Host host) {
      for (Entry<String, ControllerSpec> entry : table.controllers().entrySet()) {
         Set<String> choices = entry.getValue().activeWhen().enumChoices("transport");
         if (choices != null && choices.contains(mode) && !choices.contains(next)) {
            host.cancel(entry.getKey());
            this.clearSlotState(entry.getKey());
            this.weights.remove(entry.getKey());
            this.lastWeights.remove(entry.getKey());
         }
      }
   }

   public void drive(BindingsV2 table, SignalView snapshot, String prefix, LayerDriver.Host host) {
      if (!table.controllers().isEmpty()) {
         if (this.machineTable != table) {
            this.machines.clear();
            this.machineTable = table;
            applyLayerProperties(table, host);
         }

         this.machinePrefix = prefix;
         this.suppressedLayers.clear();
         this.feetHeld = false;
         long now = host.tick();
         Iterator<Entry<String, Long>> it = this.feetTaken.entrySet().iterator();

         while (it.hasNext()) {
            Entry<String, Long> taken = it.next();
            boolean playing = this.interrupts.containsKey(taken.getKey()) && (now - taken.getValue() <= 1L || !isSilent(taken.getKey(), host));
            if (playing) {
               this.feetHeld = true;
            } else {
               it.remove();
            }
         }

         LinkedHashMap<String, ControllerMachine.Step> steps = new LinkedHashMap<>();

         for (String layer : table.controllers().keySet()) {
            ControllerMachine machine = this.machines.computeIfAbsent(layer, name -> new ControllerMachine(table.controller(name)));
            Ambit ambit = new Ambit(now, host.random(), prefix, host::hasClip, isDone(layer, host));
            steps.put(layer, machine.tick(snapshot, ambit));
            this.suppressedLayers.addAll(machine.suppressed());
         }

         LinkedHashMap<String, LayerDriver.Play> plays = new LinkedHashMap<>();
         HashSet<String> starting = new HashSet<>();

         for (Entry<String, ControllerMachine.Step> entry : steps.entrySet()) {
            String layer = entry.getKey();
            ControllerMachine machine = this.machines.get(layer);
            StateSpec state = entry.getValue().state() == null ? null : machine.spec().state(entry.getValue().state());
            String clip = state != null && !this.suppressedLayers.contains(layer) ? machine.currentClip(prefix) : null;
            if (clip != null) {
               PlayBehavior behavior = PlayBehavior.parse(state.behavior(), PlayBehavior.LOOP);
               String key = clip + "\u0000" + behavior.name();
               plays.put(layer, new LayerDriver.Play(state, clip, behavior, key));
               boolean fresh = !key.equals(this.lastKey.get(layer)) || isSilent(layer, host);
               if (fresh && host.hasClip(clip)) {
                  starting.add(layer);
               }
            }
         }

         for (Entry<String, LayerDriver.Play> play : plays.entrySet()) {
            String layer = play.getKey();
            StateSpec state = play.getValue().state();
            if (state.resyncing()) {
               boolean resyncing = !starting.contains(layer) && starting.contains(state.syncTo()) && host.hasClip(play.getValue().clip());
               if (!resyncing) {
                  this.restoreTransitionLength(layer, host);
               } else {
                  matchTransitionLength(layer, state.syncTo(), host);
                  host.cancel(layer);
                  this.clearSlotState(layer);
                  starting.add(layer);
               }
            }
         }

         HashMap<String, Float> rates = new HashMap<>();

         for (Entry<String, LayerDriver.Play> playx : plays.entrySet()) {
            if (!playx.getValue().state().borrowsSpeed()) {
               Float rate = this.applyAnimSpeed(playx.getKey(), playx.getValue().state(), host);
               if (rate != null) {
                  rates.put(playx.getKey(), rate);
               }
            }
         }

         for (Entry<String, LayerDriver.Play> playxx : plays.entrySet()) {
            StateSpec state = playxx.getValue().state();
            if (state.borrowsSpeed()) {
               Float rate = rates.get(state.speedFrom());
               this.pushAnimSpeed(playxx.getKey(), rate == null ? 1.0F : rate, host);
            }
         }

         for (LayerSpec layerSpec : table.layers()) {
            if (layerSpec.mode() == LayerSpec.Mode.WEIGHTED) {
               String layer = layerSpec.name();
               LayerDriver.Play playxxx = plays.get(layer);
               StateSpec state = playxxx == null ? null : playxxx.state();
               float current = this.weights.getOrDefault(layer, 0.0F);
               float next;
               if (state != null && state.weighted()) {
                  this.lastWeighted.put(layer, state);
                  float target = (float)Math.max(0.0, Math.min(1.0, state.animWeight().eval(0.0)));
                  next = this.wake > 0 && state.weightOnWake()
                     ? target
                     : (
                        target >= current
                           ? current + (target - current) * (float)state.weightIn()
                           : Math.max(target, current - 1.0F / Math.max(1, this.lastWeighted.get(layer).weightOutTicks()))
                     );
               } else {
                  StateSpec was = this.lastWeighted.get(layer);
                  next = was == null ? 0.0F : Math.max(0.0F, current - 1.0F / Math.max(1, was.weightOutTicks()));
               }

               if (next < 0.005F) {
                  next = 0.0F;
               }

               this.lastWeights.put(layer, current);
               this.weights.put(layer, next);
               this.pushWeight(layer, next, host);
            }
         }

         for (Entry<String, ControllerMachine.Step> entryx : steps.entrySet()) {
            String layerx = entryx.getKey();
            ControllerMachine machine = this.machines.get(layerx);
            ControllerMachine.Step step = entryx.getValue();
            if (step.exited() != null) {
               fireStateEvent(machine.spec().state(step.exited()), false, host);
            }

            if (step.entered() != null) {
               fireStateEvent(machine.spec().state(step.entered()), true, host);
            }

            if (this.interrupts.containsKey(layerx)) {
               boolean moved = step.entered() != null;
               if (!moved && !isSilent(layerx, host)) {
                  continue;
               }

               this.interrupts.remove(layerx);
            }

            LayerDriver.Play playxxxx = plays.get(layerx);
            if (playxxxx == null) {
               if (!(this.weights.getOrDefault(layerx, 0.0F) > 0.0F) || !this.lastKey.containsKey(layerx)) {
                  if (this.lastKey.containsKey(layerx)) {
                     host.cancel(layerx);
                  }

                  this.clearSlotState(layerx);
               }
            } else if (starting.contains(layerx) && host.hasClip(playxxxx.clip())) {
               play(layerx, playxxxx.clip(), playxxxx.behavior(), host);
               this.lastKey.put(layerx, playxxxx.key());
            }
         }
      }
   }

   private Float applyAnimSpeed(String layer, StateSpec state, LayerDriver.Host host) {
      if (state != null && state.animSpeed() != null && state.animSpeed().present()) {
         float target = (float)state.animSpeed().eval(1.0);
         if (Float.isFinite(target) && target != 0.0F) {
            float prev = host.speedRead(layer, target);
            float smoothed = prev + (target - prev) * 0.2F;
            this.pushAnimSpeed(layer, smoothed, host);
            return smoothed;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private void pushWeight(String layer, float weight, LayerDriver.Host host) {
      host.weightWritten(layer, weight);
      ClipPlayer.Layer ctrl = host.layer(layer);
      if (ctrl != null) {
         ctrl.weight(weight);
      }
   }

   public void frameWeights(float partialTicks, LayerDriver.Host host) {
      if (!this.weights.isEmpty()) {
         float share = Math.max(0.0F, Math.min(1.0F, partialTicks));

         for (Entry<String, Float> entry : this.weights.entrySet()) {
            ClipPlayer.Layer ctrl = host.layer(entry.getKey());
            if (ctrl != null) {
               float from = this.lastWeights.getOrDefault(entry.getKey(), entry.getValue());
               float weight = from + (entry.getValue() - from) * share;
               ctrl.weight(weight);
               host.weightWritten(entry.getKey(), weight);
            }
         }
      }
   }

   private void pushAnimSpeed(String layer, float rate, LayerDriver.Host host) {
      host.speedWritten(layer, rate);
      ClipPlayer.Layer ctrl = host.layer(layer);
      if (ctrl != null) {
         ctrl.speed(rate);
      }
   }

   private static void play(String layer, String clip, PlayBehavior behavior, LayerDriver.Host host) {
      ClipPlayer.Layer ctrl = host.layer(layer);
      if (ctrl != null) {
         Clip baked = host.clip(clip);
         if (baked != null) {
            ctrl.play(baked, behavior);
         }
      }
   }

   private static void fireStateEvent(StateSpec state, boolean entering, LayerDriver.Host host) {
      if (state != null) {
         String key = entering ? state.onEnterEvent() : state.onExitEvent();
         if (key != null) {
            host.fire(key);
         }
      }
   }

   private void clearSlotState(String slotName) {
      this.lastKey.remove(slotName);
      this.interrupts.remove(slotName);
   }

   private static void matchTransitionLength(String follower, String leader, LayerDriver.Host host) {
      ClipPlayer.Layer lead = host.layer(leader);
      ClipPlayer.Layer follow = host.layer(follower);
      if (lead != null && follow != null) {
         follow.transitionTicks(lead.transitionTicks());
      }
   }

   private void restoreTransitionLength(String layer, LayerDriver.Host host) {
      LayerSpec spec = this.machineTable == null ? null : this.machineTable.layer(layer);
      if (spec != null) {
         ClipPlayer.Layer ctrl = host.layer(layer);
         if (ctrl != null) {
            ctrl.transitionTicks(spec.transition());
         }
      }
   }

   private static void applyLayerProperties(BindingsV2 table, LayerDriver.Host host) {
      for (LayerSpec layer : table.layers()) {
         ClipPlayer.Layer ctrl = host.layer(layer.name());
         if (ctrl != null) {
            ctrl.transitionTicks(layer.transition());
            Easing easing = host.easing(layer);
            if (easing != null) {
               ctrl.easing(easing);
            }
         }
      }
   }

   private static boolean isDone(String layer, LayerDriver.Host host) {
      if (isSilent(layer, host)) {
         return true;
      } else {
         ClipPlayer.Layer ctrl = host.layer(layer);
         return ctrl != null && ctrl.stopped();
      }
   }

   private static boolean isSilent(String layer, LayerDriver.Host host) {
      ClipPlayer.Layer ctrl = host.layer(layer);
      return ctrl != null && ctrl.silent();
   }

   public void interrupt(String layer, String fullClip, LayerDriver.Host host) {
      play(layer, fullClip, PlayBehavior.PLAY_ONCE, host);
      this.lastKey.put(layer, fullClip + "\u0000" + PlayBehavior.PLAY_ONCE.name());
      this.interrupts.put(layer, fullClip);
      if (host.movesSteppingLegs(layer, fullClip)) {
         this.feetTaken.put(layer, host.tick());
      } else {
         this.feetTaken.remove(layer);
      }
   }

   public String activeClip(String layer) {
      ControllerMachine machine = this.machines.get(layer);
      if (machine != null && this.machinePrefix != null) {
         String clip = machine.currentClip(this.machinePrefix);
         if (clip == null) {
            return null;
         } else {
            return clip.startsWith(this.machinePrefix) ? clip.substring(this.machinePrefix.length()) : clip;
         }
      } else {
         return null;
      }
   }

   public Map<String, String> states() {
      Map<String, String> out = new LinkedHashMap<>();
      if (this.machineTable == null) {
         return out;
      } else {
         for (String layer : this.machineTable.controllers().keySet()) {
            ControllerMachine m = this.machines.get(layer);
            out.put(layer, m == null ? null : m.current());
         }

         return out;
      }
   }

   public float weight(String layer) {
      return this.weights.getOrDefault(layer, 0.0F);
   }

   public boolean suppressed(String layer) {
      return this.suppressedLayers.contains(layer);
   }

   public boolean feetHeld() {
      return this.feetHeld;
   }

   public boolean stepsAllowed() {
      return this.heldSteps(false);
   }

   public boolean stepsMoving() {
      return this.heldSteps(true);
   }

   public Set<String> limbsOff() {
      Set<String> off = null;

      for (Entry<String, ControllerMachine> entry : this.machines.entrySet()) {
         String current = entry.getValue().current();
         if (current != null && !this.suppressedLayers.contains(entry.getKey())) {
            StateSpec state = entry.getValue().spec().state(current);
            if (state != null && !state.limbsOff().isEmpty()) {
               if (off == null) {
                  off = new HashSet<>();
               }

               off.addAll(state.limbsOff());
            }
         }
      }

      return off == null ? Set.of() : off;
   }

   private boolean heldSteps(boolean moving) {
      for (Entry<String, ControllerMachine> entry : this.machines.entrySet()) {
         ControllerMachine machine = entry.getValue();
         String current = machine.current();
         if (current != null) {
            StateSpec state = machine.spec().state(current);
            if (state != null
               && state.steps()
               && !this.suppressedLayers.contains(entry.getKey())
               && (!moving || state.stepsMoving())
               && !(this.weights.getOrDefault(entry.getKey(), 0.0F) > 0.0F)) {
               return !this.feetHeld;
            }
         }
      }

      return false;
   }

   public interface Host {
      long tick();

      IntUnaryOperator random();

      boolean hasClip(String var1);

      Clip clip(String var1);

      ClipPlayer.Layer layer(String var1);

      void cancel(String var1);

      float speedRead(String var1, float var2);

      void speedWritten(String var1, float var2);

      void weightWritten(String var1, float var2);

      void fire(String var1);

      Easing easing(LayerSpec var1);

      boolean movesSteppingLegs(String var1, String var2);
   }

   private record Play(StateSpec state, String clip, PlayBehavior behavior, String key) {
   }
}
