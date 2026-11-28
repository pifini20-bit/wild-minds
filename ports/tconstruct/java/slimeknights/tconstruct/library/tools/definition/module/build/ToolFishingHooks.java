package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class ToolFishingHooks {
   private static final CopyOnWriteArrayList<BiConsumer<ServerPlayer, ToolStack>> EXTERNAL_HOOKS = new CopyOnWriteArrayList<>();

   private ToolFishingHooks() {
   }

   public static void register(BiConsumer<ServerPlayer, ToolStack> hook) {
      BiConsumer<ServerPlayer, ToolStack> value = Objects.requireNonNull(hook, "hook");
      if (!EXTERNAL_HOOKS.contains(value)) {
         EXTERNAL_HOOKS.add(value);
      }
   }

   public static void unregister(BiConsumer<ServerPlayer, ToolStack> hook) {
      EXTERNAL_HOOKS.remove(hook);
   }

   public static void onSuccessfulCatch(ServerPlayer player, ToolStack tool) {
      for (BiConsumer<ServerPlayer, ToolStack> hook : EXTERNAL_HOOKS) {
         hook.accept(player, tool);
      }
   }
}
