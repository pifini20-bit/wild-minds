package com.wildminds.liveengine.anim.core.math;

public final class Vec3 {
   public static final Vec3 ZERO = new Vec3(0.0, 0.0, 0.0);
   public final double x;
   public final double y;
   public final double z;

   public Vec3(double x, double y, double z) {
      this.x = x;
      this.y = y;
      this.z = z;
   }

   public Vec3 add(Vec3 o) {
      return new Vec3(this.x + o.x, this.y + o.y, this.z + o.z);
   }

   public Vec3 add(double dx, double dy, double dz) {
      return new Vec3(this.x + dx, this.y + dy, this.z + dz);
   }

   public Vec3 subtract(Vec3 o) {
      return new Vec3(this.x - o.x, this.y - o.y, this.z - o.z);
   }

   public Vec3 scale(double s) {
      return new Vec3(this.x * s, this.y * s, this.z * s);
   }

   public double dot(Vec3 o) {
      return this.x * o.x + this.y * o.y + this.z * o.z;
   }

   public Vec3 cross(Vec3 o) {
      return new Vec3(this.y * o.z - this.z * o.y, this.z * o.x - this.x * o.z, this.x * o.y - this.y * o.x);
   }

   public double lengthSqr() {
      return this.x * this.x + this.y * this.y + this.z * this.z;
   }

   public double length() {
      return Math.sqrt(this.lengthSqr());
   }

   public double distanceTo(Vec3 o) {
      double dx = this.x - o.x;
      double dy = this.y - o.y;
      double dz = this.z - o.z;
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   public double distanceToSqr(Vec3 o) {
      double dx = this.x - o.x;
      double dy = this.y - o.y;
      double dz = this.z - o.z;
      return dx * dx + dy * dy + dz * dz;
   }

   public double horizontalDistance() {
      return Math.sqrt(this.x * this.x + this.z * this.z);
   }

   public double horizontalDistanceSqr() {
      return this.x * this.x + this.z * this.z;
   }

   public Vec3 lerp(Vec3 o, double delta) {
      return new Vec3(this.x + delta * (o.x - this.x), this.y + delta * (o.y - this.y), this.z + delta * (o.z - this.z));
   }

   public Vec3 normalize() {
      double d = Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      return d < 1.0E-5F ? ZERO : new Vec3(this.x / d, this.y / d, this.z / d);
   }

   public Vec3 yRot(float yaw) {
      float c = Trig.cos(yaw);
      float s = Trig.sin(yaw);
      return new Vec3(this.x * c + this.z * s, this.y, this.z * c - this.x * s);
   }

   @Override
   public boolean equals(Object o) {
      return o instanceof Vec3 v && Double.compare(v.x, this.x) == 0 && Double.compare(v.y, this.y) == 0 && Double.compare(v.z, this.z) == 0;
   }

   @Override
   public int hashCode() {
      long h = Double.doubleToLongBits(this.x);
      int r = (int)(h ^ h >>> 32);
      h = Double.doubleToLongBits(this.y);
      r = 31 * r + (int)(h ^ h >>> 32);
      h = Double.doubleToLongBits(this.z);
      return 31 * r + (int)(h ^ h >>> 32);
   }

   @Override
   public String toString() {
      return "(" + this.x + ", " + this.y + ", " + this.z + ")";
   }
}
