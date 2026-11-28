package com.wildminds.liveengine.anim.core.limb;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import java.util.function.Function;
import com.wildminds.liveengine.anim.core.rig.BoneAxis;
import com.wildminds.liveengine.anim.core.rig.RigWrite;

public final class LegTurn {
   private final List<LegTurn.Leg> legs;
   private final double[] accum;
   private final double[] before;

   public LegTurn(List<LegTurn.Leg> legs) {
      this.legs = List.copyOf(legs);
      this.accum = new double[3 * legs.size()];
      this.before = new double[3 * legs.size()];
   }

   public List<LegTurn.Leg> legs() {
      return this.legs;
   }

   public static List<LegTurn.Leg> parse(JsonObject json) {
      List<LegTurn.Leg> legs = new ArrayList<>();
      if (json == null) {
         return legs;
      } else {
         for (Entry<String, JsonElement> entry : json.entrySet()) {
            if (entry.getValue().isJsonArray()) {
               JsonArray a = entry.getValue().getAsJsonArray();
               if (a.size() >= 4) {
                  legs.add(
                     new LegTurn.Leg(
                        entry.getKey(), "left".equalsIgnoreCase(a.get(0).getAsString()), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble()
                     )
                  );
               }
            }
         }

         return legs;
      }
   }

   public void step(double omegaX, double omegaY, double omegaZ, boolean grounded) {
      System.arraycopy(this.accum, 0, this.before, 0, this.accum.length);

      for (int i = 0; i < this.legs.size(); i++) {
         LegTurn.Leg leg = this.legs.get(i);
         int k = 3 * i;
         double y = this.accum[k + 1] * leg.decay();
         if (grounded) {
            double filtered = leg.left() ? Math.max(omegaY, 0.0) : Math.min(omegaY, 0.0);
            if (Math.abs(filtered) < 0.8) {
               filtered = 0.0;
            }

            y += filtered * leg.strength();
         }

         this.accum[k] = clamp(this.accum[k] * leg.decay(), leg.maxBend());
         this.accum[k + 1] = clamp(y, leg.maxBend());
         this.accum[k + 2] = clamp(this.accum[k + 2] * leg.decay(), leg.maxBend());
      }
   }

   public double[] bend(int i, float partialTick, double[] out) {
      int k = 3 * i;

      for (int a = 0; a < 3; a++) {
         out[a] = this.before[k + a] + partialTick * (this.accum[k + a] - this.before[k + a]);
      }

      return out;
   }

   private static double clamp(double v, double max) {
      return v < -max ? -max : Math.min(v, max);
   }

   public void write(RigWrite write, List<String> prefixes, float partialTick, Function<String, float[]> memo) {
      List<LegTurn.Leg> legs = this.legs();
      double[] bend = new double[3];

      for (String prefix : prefixes) {
         for (int i = 0; i < legs.size(); i++) {
            String bone = prefix + legs.get(i).bone();
            if (write.has(bone)) {
               this.bend(i, partialTick, bend);
               float[] m = memo.apply(bone);
               addOnce(write, bone, BoneAxis.ROT_X, (float)(bend[0] * (float) (Math.PI / 180.0)), m, 0);
               addOnce(write, bone, BoneAxis.ROT_Y, (float)(bend[1] * (float) (Math.PI / 180.0)), m, 1);
               addOnce(write, bone, BoneAxis.ROT_Z, (float)(bend[2] * (float) (Math.PI / 180.0)), m, 2);
            }
         }
      }
   }

   static void addOnce(RigWrite write, String bone, BoneAxis axis, float delta, float[] memo, int i) {
      float cur = write.read(bone, axis);
      boolean untouched = !Float.isNaN(memo[i]) && Math.abs(cur - memo[i]) < 1.0E-6F;
      float base = untouched ? cur - memo[3 + i] : cur;
      write.add(bone, axis, base + delta - cur);
      memo[i] = write.read(bone, axis);
      memo[3 + i] = delta;
   }

   public record Leg(String bone, boolean left, double strength, double decay, double maxBend) {
   }
}
