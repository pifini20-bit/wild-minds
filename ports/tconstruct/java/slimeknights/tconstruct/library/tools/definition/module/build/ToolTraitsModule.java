package slimeknights.tconstruct.library.tools.definition.module.build;

import com.google.common.collect.ImmutableList;
import java.util.List;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.util.LazyModifier;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.helper.ModifierBuilder;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

public record ToolTraitsModule(List<ModifierEntry> traits) implements ToolTraitHook, ToolModule {
   public static final RecordLoadable<ToolTraitsModule> LOADER = RecordLoadable.create(
      ModifierEntry.OPTIONAL_LOADABLE.list(1).requiredField("traits", ToolTraitsModule::traits), ToolTraitsModule::new
   );
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ToolHooks.TOOL_TRAITS);

   public static ToolTraitsModule.Builder builder() {
      return new ToolTraitsModule.Builder();
   }

   @Override
   public RecordLoadable<ToolTraitsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public void addTraits(ToolDefinition definition, MaterialNBT materials, ModifierBuilder builder) {
      builder.add(this.traits);
   }

   public static class Builder {
      private final com.google.common.collect.ImmutableList.Builder<ModifierEntry> traits = ImmutableList.builder();

      private Builder() {
      }

      public ToolTraitsModule.Builder trait(ModifierId modifier, int level) {
         this.traits.add(new ModifierEntry(modifier, level));
         return this;
      }

      public ToolTraitsModule.Builder trait(LazyModifier modifier, int level) {
         return this.trait(modifier.getId(), level);
      }

      public ToolTraitsModule.Builder trait(ModifierId modifier) {
         return this.trait(modifier, 1);
      }

      public ToolTraitsModule.Builder trait(LazyModifier modifier) {
         return this.trait(modifier, 1);
      }

      public ToolTraitsModule.Builder copy() {
         ToolTraitsModule.Builder copy = new ToolTraitsModule.Builder();
         copy.traits.addAll(this.traits.build());
         return copy;
      }

      public ToolTraitsModule build() {
         List<ModifierEntry> traits = this.traits.build();
         if (traits.isEmpty()) {
            throw new IllegalStateException("Must have at least 1 trait");
         } else {
            return new ToolTraitsModule(traits);
         }
      }
   }
}
