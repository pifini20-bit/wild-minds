package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

public interface ToolStatsModifierHook {
   void addToolStats(IToolContext var1, ModifierEntry var2, ModifierStatsBuilder var3);

   public record AllMerger(Collection<ToolStatsModifierHook> modules) implements ToolStatsModifierHook {
      @Override
      public void addToolStats(IToolContext context, ModifierEntry modifier, ModifierStatsBuilder builder) {
         for (ToolStatsModifierHook module : this.modules) {
            module.addToolStats(context, modifier, builder);
         }
      }
   }
}
