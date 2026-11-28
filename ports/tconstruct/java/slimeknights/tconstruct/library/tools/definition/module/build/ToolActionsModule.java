package slimeknights.tconstruct.library.tools.definition.module.build;

import com.google.common.collect.ImmutableSet;
import com.wildminds.port.neoforged.neoforge.common.ItemAbility;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public record ToolActionsModule(Set<ItemAbility> actions) implements ToolActionToolHook, ToolModule {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ToolHooks.TOOL_ACTION);
   public static final RecordLoadable<ToolActionsModule> LOADER = RecordLoadable.create(
      Loadables.TOOL_ACTION.set().requiredField("tool_actions", module -> module.actions().stream().map(ItemAbility::name).collect(Collectors.toSet())),
      actions -> new ToolActionsModule(actions.stream().map(ItemAbility::get).collect(Collectors.toSet()))
   );

   public static ToolActionsModule of(ItemAbility... actions) {
      return new ToolActionsModule(ImmutableSet.copyOf(actions));
   }

   @Override
   public RecordLoadable<ToolActionsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public boolean canPerformAction(IToolStackView tool, ItemAbility itemAbility) {
      return this.actions.contains(itemAbility);
   }
}
