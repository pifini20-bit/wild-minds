package com.wildminds.liveengine.anim.core.model;

import java.nio.charset.StandardCharsets;

public final class Names {
   private Names() {
   }

   public static long hash(String name) {
      long h = -3750763034362895579L;

      for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
         h ^= b & 255;
         h *= 1099511628211L;
      }

      return h;
   }
}
