package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.utils.RestrictedCompoundTag;

public interface RawDataModifierHook {
   void addRawData(IToolStackView var1, ModifierEntry var2, RestrictedCompoundTag var3);

   void removeRawData(IToolStackView var1, Modifier var2, RestrictedCompoundTag var3);

   public record AllMerger(Collection<RawDataModifierHook> modules) implements RawDataModifierHook {
      @Override
      public void addRawData(IToolStackView tool, ModifierEntry modifier, RestrictedCompoundTag tag) {
         for (RawDataModifierHook module : this.modules) {
            module.addRawData(tool, modifier, tag);
         }
      }

      @Override
      public void removeRawData(IToolStackView tool, Modifier modifier, RestrictedCompoundTag tag) {
         for (RawDataModifierHook module : this.modules) {
            module.removeRawData(tool, modifier, tag);
         }
      }
   }
}
