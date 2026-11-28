package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public interface ModifierRemovalHook {
   @Nullable
   Component onRemoved(IToolStackView var1, Modifier var2);

   @Nullable
   static Component onRemoved(IToolStackView original, IToolStackView updated) {
      for (ModifierEntry entry : original.getModifierList()) {
         ModifierRemovalHook hook = entry.getModifier().getHooks().getOrNull(ModifierHooks.REMOVE);
         if (hook != null && updated.getModifierLevel(entry.getId()) == 0) {
            Component error = hook.onRemoved(updated, entry.getModifier());
            if (error != null) {
               return error;
            }
         }
      }

      return null;
   }

   public record FirstMerger(Collection<ModifierRemovalHook> modules) implements ModifierRemovalHook {
      @Override
      public Component onRemoved(IToolStackView tool, Modifier modifier) {
         for (ModifierRemovalHook module : this.modules) {
            Component error = module.onRemoved(tool, modifier);
            if (error != null) {
               return error;
            }
         }

         return null;
      }
   }
}
