package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class ToolElytraHooks {
   private static final CopyOnWriteArrayList<ToolElytraHooks.FlightHook> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolElytraHooks() {
   }

   public static void register(ToolElytraHooks.FlightHook hook) {
      ToolElytraHooks.FlightHook value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void unregister(ToolElytraHooks.FlightHook hook) {
      EXTERNAL_HOOKS.remove(hook);
   }

   public static void onFlightTick(ToolStack tool, ItemStack chestplate, LivingEntity entity, int flightTicks) {
      for (ToolElytraHooks.FlightHook hook : EXTERNAL_HOOKS) {
         hook.onFlightTick(tool, chestplate, entity, flightTicks);
      }

      tool.updateStack(chestplate);
   }

   @FunctionalInterface
   public interface FlightHook {
      void onFlightTick(ToolStack var1, ItemStack var2, LivingEntity var3, int var4);
   }
}
