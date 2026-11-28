package com.wildminds.liveengine.body;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public final class CompiledFiles {
   private static final List<Function<String, String>> RULES = new CopyOnWriteArrayList<>();

   private CompiledFiles() {
   }

   public static void folders(Function<String, String> rule) {
      RULES.add(rule);
   }

   public static String rig(String key) {
      return "fauna/" + folder(key) + key + ".frig";
   }

   public static String model(String key) {
      return "fauna/" + folder(key) + key + ".fmdl";
   }

   static String folder(String key) {
      for (Function<String, String> rule : RULES) {
         String folder = rule.apply(key);
         if (folder != null) {
            return folder;
         }
      }

      return "";
   }
}
