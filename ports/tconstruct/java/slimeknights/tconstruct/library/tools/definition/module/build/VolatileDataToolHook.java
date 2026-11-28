package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Collection;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public interface VolatileDataToolHook {
   void addVolatileData(IToolContext var1, ToolDataNBT var2);

   public record AllMerger(Collection<VolatileDataToolHook> modules) implements VolatileDataToolHook {
      @Override
      public void addVolatileData(IToolContext context, ToolDataNBT volatileData) {
         for (VolatileDataToolHook module : this.modules) {
            module.addVolatileData(context, volatileData);
         }
      }
   }
}
