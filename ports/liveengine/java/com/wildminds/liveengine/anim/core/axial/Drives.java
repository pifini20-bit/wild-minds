package com.wildminds.liveengine.anim.core.axial;

import java.util.Arrays;

public final class Drives {
   private final Drives.Row[] rows;
   private final double[] now;
   private final double[] before;

   public Drives(Drives.Row[] rows) {
      this.rows = (Drives.Row[])rows.clone();
      this.now = new double[rows.length * 3];
      this.before = new double[rows.length * 3];
   }

   public int size() {
      return this.rows.length;
   }

   public void step(double omegaX, double omegaY, double omegaZ) {
      System.arraycopy(this.now, 0, this.before, 0, this.now.length);

      for (int i = 0; i < this.rows.length; i++) {
         Drives.Row row = this.rows[i];
         if (row != null) {
            double sign = row.lead() ? 1.0 : -1.0;
            int k = i * 3;
            this.now[k] = clamp(this.now[k] * row.decay() + omegaX * row.strength() * sign, row.max());
            this.now[k + 1] = clamp(this.now[k + 1] * row.decay() + omegaY * row.strength() * sign, row.max());
            this.now[k + 2] = clamp(this.now[k + 2] * row.decay() + omegaZ * row.strength() * sign, row.max());
         }
      }
   }

   private static double clamp(double x, double max) {
      return max > 0.0 ? Math.max(-max, Math.min(max, x)) : 0.0;
   }

   public void clear() {
      Arrays.fill(this.now, 0.0);
      Arrays.fill(this.before, 0.0);
   }

   public double[] bend(int i, float partialTick, double[] out) {
      int k = i * 3;

      for (int a = 0; a < 3; a++) {
         out[a] = this.before[k + a] + (this.now[k + a] - this.before[k + a]) * partialTick;
      }

      return out;
   }

   public record Row(double strength, double decay, double max, boolean lead) {
   }
}
