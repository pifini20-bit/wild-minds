package com.wildminds.liveengine.anim.core.math;

public final class Box {
   public final double minX;
   public final double minY;
   public final double minZ;
   public final double maxX;
   public final double maxY;
   public final double maxZ;

   public Box(double x1, double y1, double z1, double x2, double y2, double z2) {
      this.minX = Math.min(x1, x2);
      this.minY = Math.min(y1, y2);
      this.minZ = Math.min(z1, z2);
      this.maxX = Math.max(x1, x2);
      this.maxY = Math.max(y1, y2);
      this.maxZ = Math.max(z1, z2);
   }

   public Box(Vec3 start, Vec3 end) {
      this(start.x, start.y, start.z, end.x, end.y, end.z);
   }

   public Box expandTowards(Vec3 v) {
      return this.expandTowards(v.x, v.y, v.z);
   }

   public Box expandTowards(double x, double y, double z) {
      double x0 = this.minX;
      double y0 = this.minY;
      double z0 = this.minZ;
      double x1 = this.maxX;
      double y1 = this.maxY;
      double z1 = this.maxZ;
      if (x < 0.0) {
         x0 += x;
      } else if (x > 0.0) {
         x1 += x;
      }

      if (y < 0.0) {
         y0 += y;
      } else if (y > 0.0) {
         y1 += y;
      }

      if (z < 0.0) {
         z0 += z;
      } else if (z > 0.0) {
         z1 += z;
      }

      return new Box(x0, y0, z0, x1, y1, z1);
   }

   public Box inflate(double x, double y, double z) {
      return new Box(this.minX - x, this.minY - y, this.minZ - z, this.maxX + x, this.maxY + y, this.maxZ + z);
   }

   public Box inflate(double v) {
      return this.inflate(v, v, v);
   }

   public Box deflate(double v) {
      return this.inflate(-v);
   }

   public Box minmax(Box o) {
      return new Box(
         Math.min(this.minX, o.minX),
         Math.min(this.minY, o.minY),
         Math.min(this.minZ, o.minZ),
         Math.max(this.maxX, o.maxX),
         Math.max(this.maxY, o.maxY),
         Math.max(this.maxZ, o.maxZ)
      );
   }

   public boolean intersects(Box o) {
      return this.intersects(o.minX, o.minY, o.minZ, o.maxX, o.maxY, o.maxZ);
   }

   public boolean intersects(double x1, double y1, double z1, double x2, double y2, double z2) {
      return this.minX < x2 && this.maxX > x1 && this.minY < y2 && this.maxY > y1 && this.minZ < z2 && this.maxZ > z1;
   }

   public boolean contains(Vec3 v) {
      return this.contains(v.x, v.y, v.z);
   }

   public boolean contains(double x, double y, double z) {
      return x >= this.minX && x < this.maxX && y >= this.minY && y < this.maxY && z >= this.minZ && z < this.maxZ;
   }

   @Override
   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else {
         return !(o instanceof Box b)
            ? false
            : Double.compare(b.minX, this.minX) == 0
               && Double.compare(b.minY, this.minY) == 0
               && Double.compare(b.minZ, this.minZ) == 0
               && Double.compare(b.maxX, this.maxX) == 0
               && Double.compare(b.maxY, this.maxY) == 0
               && Double.compare(b.maxZ, this.maxZ) == 0;
      }
   }

   @Override
   public int hashCode() {
      long h = Double.doubleToLongBits(this.minX);
      h = 31L * h + Double.doubleToLongBits(this.minY);
      h = 31L * h + Double.doubleToLongBits(this.minZ);
      h = 31L * h + Double.doubleToLongBits(this.maxX);
      h = 31L * h + Double.doubleToLongBits(this.maxY);
      h = 31L * h + Double.doubleToLongBits(this.maxZ);
      return (int)(h ^ h >>> 32);
   }

   @Override
   public String toString() {
      return "Box[" + this.minX + ", " + this.minY + ", " + this.minZ + " -> " + this.maxX + ", " + this.maxY + ", " + this.maxZ + "]";
   }
}
