package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public final class ToolVolatileDataHooks {
   private static final CopyOnWriteArrayList<ToolVolatileDataHook> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolVolatileDataHooks() {
   }

   public static void register(ToolVolatileDataHook hook) {
      ToolVolatileDataHook value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void unregister(ToolVolatileDataHook hook) {
      EXTERNAL_HOOKS.remove(hook);
   }

   public static void apply(IToolContext context, ToolDataNBT volatileData) {
      for (ToolVolatileDataHook hook : EXTERNAL_HOOKS) {
         hook.addVolatileData(context, volatileData);
      }
   }
}
