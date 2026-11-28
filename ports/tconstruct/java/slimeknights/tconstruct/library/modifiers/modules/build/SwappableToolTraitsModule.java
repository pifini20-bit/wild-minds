package slimeknights.tconstruct.library.modifiers.modules.build;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.data.loadable.primitive.StringLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ModifierRemovalHook;
import slimeknights.tconstruct.library.modifiers.hook.build.ModifierTraitHook;
import slimeknights.tconstruct.library.modifiers.hook.display.DisplayNameModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.util.ModuleWithKey;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.build.ToolTraitHook;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public class SwappableToolTraitsModule implements ModifierModule, ModifierTraitHook, DisplayNameModifierHook, ModifierRemovalHook, ModuleWithKey {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(
      ModifierHooks.MODIFIER_TRAITS, ModifierHooks.DISPLAY_NAME, ModifierHooks.REMOVE
   );
   public static final RecordLoadable<SwappableToolTraitsModule> LOADER = RecordLoadable.create(
      ModuleWithKey.FIELD, StringLoadable.DEFAULT.defaultField("match", "", false, (SwappableToolTraitsModule m) -> m.match), ToolHooks.LOADER.comapFlatMap((hook, error) -> {
         if (!hook.supportsHook(ToolTraitHook.class)) {
            throw error.create("Hook " + hook.getId() + " is not valid for ToolTraitHook");
         } else {
            @SuppressWarnings("unchecked")
            ModuleHook<ToolTraitHook> traits = (ModuleHook<ToolTraitHook>)hook;
            return traits;
         }
      }, hook -> hook).requiredField("hook", (SwappableToolTraitsModule m) -> m.hook), SwappableToolTraitsModule::new
   );
   @Nullable
   private final Identifier key;
   private final String match;
   private final ModuleHook<ToolTraitHook> hook;
   private final Component component;

   public SwappableToolTraitsModule(@Nullable Identifier key, String match, ModuleHook<ToolTraitHook> hook) {
      this.key = key;
      this.match = match;
      this.hook = hook;
      this.component = Component.translatable(SlotType.KEY_DISPLAY + match);
   }

   @Override
   public RecordLoadable<? extends SwappableToolTraitsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public Component getDisplayName(IToolStackView tool, ModifierEntry entry, Component name, @Nullable RegistryAccess access) {
      return (Component)(!this.match.isEmpty() && this.match.equals(tool.getPersistentData().getString(this.getKey(entry.getModifier())))
         ? Component.translatable(SwappableSlotModule.FORMAT, name.plainCopy(), this.component).withStyle(name.getStyle())
         : name);
   }

   @Override
   public void addTraits(IToolContext context, ModifierEntry modifier, ModifierTraitHook.TraitBuilder builder, boolean firstEncounter) {
      if (this.match.isEmpty() || this.match.equals(context.getPersistentData().getString(this.getKey(modifier.getModifier())))) {
         ToolDefinition definition = context.getDefinition();
         definition.getHook(this.hook).addTraits(definition, context.getMaterials(), builder);
      }
   }

   @Nullable
   @Override
   public Component onRemoved(IToolStackView tool, Modifier modifier) {
      if (!this.match.isEmpty()) {
         tool.getPersistentData().remove(this.getKey(modifier));
      }

      return null;
   }

   @Nullable
   @Override
   public Identifier key() {
      return this.key;
   }
}
