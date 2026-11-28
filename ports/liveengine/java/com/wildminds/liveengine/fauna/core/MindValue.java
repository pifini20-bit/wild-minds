package com.wildminds.liveengine.fauna.core;

import java.util.function.DoubleSupplier;

public final class MindValue {
   final String key;
   final int index;
   private final DoubleSupplier supplier;
   private volatile MindSheet.Entry fallback;
   volatile MindSheet.Entry central;

   MindValue(String key, int index, DoubleSupplier supplier) {
      this(key, index, supplier, null);
   }

   MindValue(String key, int index, DoubleSupplier supplier, MindSheet.Entry line) {
      this.key = key;
      this.index = index;
      this.supplier = supplier;
      this.fallback = line;
   }

   public static MindValue of(String key, double fallback) {
      return MindSheet.register(key, () -> fallback);
   }

   public static MindValue of(String key, DoubleSupplier fallback) {
      return MindSheet.register(key, fallback);
   }

   public static MindValue line(String key, String by, double lo, double hi) {
      return MindSheet.line(key, by, lo, hi);
   }

   public float at(float input) {
      return (float)MindSheet.readAt(this, input);
   }

   public float lo() {
      return (float)MindSheet.end(this, false);
   }

   public float hi() {
      return (float)MindSheet.end(this, true);
   }

   public static MindValue derived(DoubleSupplier formula) {
      return new MindValue(null, -1, formula);
   }

   boolean isDerived() {
      return this.key == null;
   }

   double formula() {
      return this.supplier.getAsDouble();
   }

   MindSheet.Entry fallback() {
      MindSheet.Entry known = this.fallback;
      if (known == null) {
         known = MindSheet.Entry.of(this.supplier.getAsDouble());
         this.fallback = known;
      }

      return known;
   }

   MindSheet.Entry current() {
      MindSheet.Entry sheet = this.central;
      return sheet != null ? sheet : this.fallback();
   }

   public float f() {
      return (float)MindSheet.read(this);
   }

   public double d() {
      return MindSheet.read(this);
   }

   public int i() {
      return (int)Math.round(MindSheet.read(this));
   }

   public long l() {
      return Math.round(MindSheet.read(this));
   }

   public String key() {
      return this.key;
   }

   @Override
   public String toString() {
      return (this.key == null ? "derived" : this.key) + "=" + this.f();
   }
}
