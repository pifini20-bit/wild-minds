package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Collection;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

public interface ToolStatsHook {
   void addToolStats(IToolContext var1, ModifierStatsBuilder var2);

   public record AllMerger(Collection<ToolStatsHook> modules) implements ToolStatsHook {
      @Override
      public void addToolStats(IToolContext context, ModifierStatsBuilder builder) {
         for (ToolStatsHook module : this.modules) {
            module.addToolStats(context, builder);
         }
      }
   }
}
