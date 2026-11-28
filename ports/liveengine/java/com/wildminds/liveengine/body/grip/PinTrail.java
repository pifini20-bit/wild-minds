package com.wildminds.liveengine.body.grip;

public final class PinTrail {
   private final double[] x;
   private final double[] y;
   private final double[] z;
   private int next;
   private int count;

   public PinTrail(int ticks) {
      this.x = new double[ticks];
      this.y = new double[ticks];
      this.z = new double[ticks];
   }

   public void add(double px, double py, double pz) {
      this.x[this.next] = px;
      this.y[this.next] = py;
      this.z[this.next] = pz;
      this.next = (this.next + 1) % this.x.length;
      this.count = Math.min(this.count + 1, this.x.length);
   }

   public double nearest(double px, double py, double pz) {
      double best = Double.POSITIVE_INFINITY;

      for (int i = 0; i < this.count; i++) {
         double dx = this.x[i] - px;
         double dy = this.y[i] - py;
         double dz = this.z[i] - pz;
         best = Math.min(best, dx * dx + dy * dy + dz * dz);
      }

      return Math.sqrt(best);
   }

   public void clear() {
      this.next = 0;
      this.count = 0;
   }
}
