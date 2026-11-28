package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public interface CraftCountModifierHook {
   float modifyCraftCount(IToolStackView var1, ModifierEntry var2, float var3);

   public record ComposeMerger(Collection<CraftCountModifierHook> modules) implements CraftCountModifierHook {
      @Override
      public float modifyCraftCount(IToolStackView tool, ModifierEntry entry, float amount) {
         for (CraftCountModifierHook module : this.modules) {
            amount = module.modifyCraftCount(tool, entry, amount);
            if (amount <= 0.0F) {
               return 0.0F;
            }
         }

         return amount;
      }
   }
}
