package com.wildminds.liveengine.anim.core.molang;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class AnimQueries {
   public static final String PREFIX = "query.";
   private static volatile SignalView current;
   private static volatile List<String> installed = List.of();
   private static volatile Map<String, List<String>> installedChoices = Map.of();

   private AnimQueries() {
   }

   public static synchronized void install(List<String> signalNames, Map<String, List<String>> enums) {
      if (!enums.equals(installedChoices)) {
         for (Entry<String, List<String>> e : enums.entrySet()) {
            String signal = e.getKey();

            for (String choice : e.getValue()) {
               String key = "query." + (signal + "_" + choice).toLowerCase(Locale.ROOT);
               Molang.variable(key).set(() -> {
                  SignalView view = current;
                  if (view == null) {
                     return 0.0;
                  } else {
                     String value = view.enumValue(signal);
                     return value != null && value.equalsIgnoreCase(choice) ? 1.0 : 0.0;
                  }
               });
            }
         }

         installedChoices = Map.copyOf(enums);
      }

      install(signalNames);
   }

   public static synchronized void install(List<String> signalNames) {
      if (!signalNames.equals(installed)) {
         for (String name : signalNames) {
            String key = "query." + name.toLowerCase(Locale.ROOT);
            Molang.variable(key).set(() -> {
               SignalView view = current;
               if (view == null) {
                  return 0.0;
               } else {
                  Float value = view.scalarValue(name);
                  if (value != null) {
                     return value.doubleValue();
                  } else {
                     Boolean flag = view.boolValue(name);
                     return flag != null && flag ? 1.0 : 0.0;
                  }
               }
            });
         }

         installed = List.copyOf(signalNames);
      }
   }

   public static void bind(SignalView view) {
      current = view;
   }

   public static SignalView bound() {
      return current;
   }

   public static boolean isInstalled(String queryName) {
      String bare = queryName.startsWith("query.") ? queryName.substring("query.".length()) : queryName;

      for (String name : installed) {
         if (name.equalsIgnoreCase(bare)) {
            return true;
         }
      }

      return false;
   }

   public static List<String> installed() {
      return installed;
   }
}
