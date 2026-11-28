package com.wildminds.liveengine.anim.core.model.codec;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

final class ByteSource {
   private final byte[] bytes;
   private int at;
   private final int end;

   ByteSource(byte[] bytes) {
      this(bytes, 0, bytes.length);
   }

   private ByteSource(byte[] bytes, int from, int to) {
      this.bytes = bytes;
      this.at = from;
      this.end = to;
   }

   private void need(int n) {
      if (this.at + n > this.end) {
         throw new IllegalArgumentException("the file ends early");
      }
   }

   int u8() {
      this.need(1);
      return this.bytes[this.at++] & 0xFF;
   }

   int u16() {
      return this.u8() | this.u8() << 8;
   }

   int u32() {
      return this.u16() | this.u16() << 16;
   }

   long u64() {
      return this.u32() & 4294967295L | (long)this.u32() << 32;
   }

   float f32() {
      return Float.intBitsToFloat(this.u32());
   }

   double f64() {
      return Double.longBitsToDouble(this.u64());
   }

   int varint() {
      int v = 0;

      for (int shift = 0; shift < 35; shift += 7) {
         int b = this.u8();
         v |= (b & 127) << shift;
         if ((b & 128) == 0) {
            return v;
         }
      }

      throw new IllegalArgumentException("a bad number");
   }

   int zigzag() {
      int v = this.varint();
      return v >>> 1 ^ -(v & 1);
   }

   String text() {
      int n = this.varint();
      this.need(n);
      String s = new String(this.bytes, this.at, n, StandardCharsets.UTF_8);
      this.at += n;
      return s;
   }

   byte[] bytes(int n) {
      this.need(n);
      byte[] out = Arrays.copyOfRange(this.bytes, this.at, this.at + n);
      this.at += n;
      return out;
   }

   boolean done() {
      return this.at >= this.end;
   }

   Map<String, ByteSource> sections() {
      Map<String, ByteSource> out = new LinkedHashMap<>();

      while (!this.done()) {
         char[] id = new char[4];

         for (int i = 0; i < 4; i++) {
            id[i] = (char)this.u8();
         }

         int length = this.u32();
         this.need(length);
         out.put(new String(id), new ByteSource(this.bytes, this.at, this.at + length));
         this.at += length;
      }

      return out;
   }
}
