package slimeknights.tconstruct.library.tools.definition.module.build;

import com.wildminds.port.neoforged.neoforge.common.ItemAbility;
import java.util.Collection;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public interface ToolActionToolHook {
   boolean canPerformAction(IToolStackView var1, ItemAbility var2);

   public record AnyMerger(Collection<ToolActionToolHook> modules) implements ToolActionToolHook {
      @Override
      public boolean canPerformAction(IToolStackView tool, ItemAbility itemAbility) {
         for (ToolActionToolHook module : this.modules) {
            if (module.canPerformAction(tool, itemAbility)) {
               return true;
            }
         }

         return false;
      }
   }
}
