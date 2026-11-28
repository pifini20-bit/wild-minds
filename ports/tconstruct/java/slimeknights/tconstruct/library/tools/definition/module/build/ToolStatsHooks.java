package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

public final class ToolStatsHooks {
   private static final CopyOnWriteArrayList<ToolStatsHook> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolStatsHooks() {
   }

   public static void register(ToolStatsHook hook) {
      ToolStatsHook value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void unregister(ToolStatsHook hook) {
      EXTERNAL_HOOKS.remove(hook);
   }

   public static void apply(IToolContext context, ModifierStatsBuilder builder) {
      for (ToolStatsHook hook : EXTERNAL_HOOKS) {
         hook.addToolStats(context, builder);
      }
   }
}
