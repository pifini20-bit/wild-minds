package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public interface VolatileDataModifierHook {
   void addVolatileData(IToolContext var1, ModifierEntry var2, ToolDataNBT var3);

   public record AllMerger(Collection<VolatileDataModifierHook> modules) implements VolatileDataModifierHook {
      @Override
      public void addVolatileData(IToolContext context, ModifierEntry modifier, ToolDataNBT volatileData) {
         for (VolatileDataModifierHook module : this.modules) {
            module.addVolatileData(context, modifier, volatileData);
         }
      }
   }
}
