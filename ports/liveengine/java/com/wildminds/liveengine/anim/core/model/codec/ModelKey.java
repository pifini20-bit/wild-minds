package com.wildminds.liveengine.anim.core.model.codec;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class ModelKey {
   private static final byte[] ROOT = HexFormat.of().parseHex("02a3361865ff77e00d340a4a69e6ea011e40418a60ae301bd25b400dcd9de487");

   private ModelKey() {
   }

   static SecretKeySpec cipher(int magic) throws GeneralSecurityException {
      return new SecretKeySpec(derive("cipher", magic), "AES");
   }

   static byte[] nonce(int magic, long seed, byte[] plain, int length) throws GeneralSecurityException {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(derive("nonce", magic), "HmacSHA256"));
      mac.update(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(seed).array());
      mac.update(plain);
      return Arrays.copyOf(mac.doFinal(), length);
   }

   private static byte[] derive(String use, int magic) throws GeneralSecurityException {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(ROOT, "HmacSHA256"));
      return mac.doFinal((use + ":" + Integer.toHexString(magic)).getBytes(StandardCharsets.UTF_8));
   }
}
