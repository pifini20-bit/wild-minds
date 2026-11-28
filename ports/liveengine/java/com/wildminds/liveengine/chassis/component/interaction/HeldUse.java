package com.wildminds.liveengine.chassis.component.interaction;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class HeldUse {
   private static final Map<Class<?>, Boolean> KNOWN = new ConcurrentHashMap<>();

   private HeldUse() {
   }

   public static boolean onCreatures(ItemStack stack) {
      return !stack.isEmpty() && KNOWN.computeIfAbsent(stack.getItem().getClass(), HeldUse::overrides);
   }

   private static boolean overrides(Class<?> type) {
      for (Class<?> c = type; c != null && c != Item.class; c = c.getSuperclass()) {
         for (Method method : c.getDeclaredMethods()) {
            Class<?>[] p = method.getParameterTypes();
            if (p.length == 4 && p[0] == ItemStack.class && p[1] == Player.class && p[2] == LivingEntity.class && p[3] == InteractionHand.class) {
               return true;
            }
         }
      }

      return false;
   }
}
