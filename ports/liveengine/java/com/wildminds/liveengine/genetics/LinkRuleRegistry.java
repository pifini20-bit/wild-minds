package com.wildminds.liveengine.genetics;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class LinkRuleRegistry {
   private static final Map<Identifier, LinkRule> REGISTRY = new HashMap<>();

   private LinkRuleRegistry() {
   }

   public static void register(Identifier id, LinkRule rule) {
      REGISTRY.put(id, rule);
   }

   public static LinkRule get(Identifier id) {
      return REGISTRY.get(id);
   }

   public static void clear() {
      REGISTRY.clear();
   }

   public static int size() {
      return REGISTRY.size();
   }
}
