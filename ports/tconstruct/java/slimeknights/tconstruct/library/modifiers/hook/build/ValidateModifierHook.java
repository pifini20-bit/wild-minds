package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public interface ValidateModifierHook {
   @Nullable
   Component validate(IToolStackView var1, ModifierEntry var2);

   public record AllMerger(Collection<ValidateModifierHook> modules) implements ValidateModifierHook {
      @Nullable
      @Override
      public Component validate(IToolStackView tool, ModifierEntry modifier) {
         for (ValidateModifierHook module : this.modules) {
            Component error = module.validate(tool, modifier);
            if (error != null) {
               return error;
            }
         }

         return null;
      }
   }
}
