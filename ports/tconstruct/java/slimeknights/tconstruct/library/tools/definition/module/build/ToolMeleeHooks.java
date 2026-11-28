package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class ToolMeleeHooks {
   private static final CopyOnWriteArrayList<ToolMeleeHooks.Hook> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolMeleeHooks() {
   }

   public static void register(ToolMeleeHooks.Hook hook) {
      ToolMeleeHooks.Hook value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void onSuccessfulHit(ToolStack tool, ToolAttackContext context, float damageDealt) {
      for (ToolMeleeHooks.Hook hook : EXTERNAL_HOOKS) {
         hook.onSuccessfulHit(tool, context, damageDealt);
      }
   }

   @FunctionalInterface
   public interface Hook {
      void onSuccessfulHit(ToolStack var1, ToolAttackContext var2, float var3);
   }
}
