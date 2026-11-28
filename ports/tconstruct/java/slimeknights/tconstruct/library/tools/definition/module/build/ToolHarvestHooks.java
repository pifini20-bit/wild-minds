package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class ToolHarvestHooks {
   private static final CopyOnWriteArrayList<ToolHarvestHooks.Hook> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolHarvestHooks() {
   }

   public static void register(ToolHarvestHooks.Hook hook) {
      ToolHarvestHooks.Hook value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void onSuccessfulHarvest(ServerPlayer player, ToolStack tool, ItemStack stack) {
      for (ToolHarvestHooks.Hook hook : EXTERNAL_HOOKS) {
         hook.onSuccessfulHarvest(player, tool, stack);
      }

      tool.updateStack(stack);
   }

   @FunctionalInterface
   public interface Hook {
      void onSuccessfulHarvest(ServerPlayer var1, ToolStack var2, ItemStack var3);
   }
}
