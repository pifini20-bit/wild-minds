package com.wildminds.liveengine.anim.core.model.codec;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class ByteSink {
   private byte[] bytes = new byte[256];
   private int size;

   private void ensure(int more) {
      if (this.size + more > this.bytes.length) {
         this.bytes = Arrays.copyOf(this.bytes, Math.max(this.bytes.length * 2, this.size + more));
      }
   }

   void u8(int v) {
      this.ensure(1);
      this.bytes[this.size++] = (byte)v;
   }

   void u16(int v) {
      this.u8(v);
      this.u8(v >>> 8);
   }

   void u32(int v) {
      this.u16(v);
      this.u16(v >>> 16);
   }

   void u64(long v) {
      this.u32((int)v);
      this.u32((int)(v >>> 32));
   }

   void f32(float v) {
      this.u32(Float.floatToRawIntBits(v));
   }

   void f64(double v) {
      this.u64(Double.doubleToRawLongBits(v));
   }

   void varint(int v) {
      while ((v & -128) != 0) {
         this.u8(v & 127 | 128);
         v >>>= 7;
      }

      this.u8(v);
   }

   void zigzag(int v) {
      this.varint(v << 1 ^ v >> 31);
   }

   void text(String s) {
      byte[] utf = s.getBytes(StandardCharsets.UTF_8);
      this.varint(utf.length);
      this.bytes(utf);
   }

   void bytes(byte[] b) {
      this.ensure(b.length);
      System.arraycopy(b, 0, this.bytes, this.size, b.length);
      this.size += b.length;
   }

   void section(String id, ByteSink body) {
      for (int i = 0; i < 4; i++) {
         this.u8(id.charAt(i));
      }

      this.u32(body.size);
      this.ensure(body.size);
      System.arraycopy(body.bytes, 0, this.bytes, this.size, body.size);
      this.size = this.size + body.size;
   }

   int size() {
      return this.size;
   }

   byte[] toArray() {
      return Arrays.copyOf(this.bytes, this.size);
   }
}
