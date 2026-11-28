package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.Collection;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.helper.ModifierBuilder;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT.Builder;

public interface ToolTraitHook {
   void addTraits(ToolDefinition var1, MaterialNBT var2, ModifierBuilder var3);

   static ModifierNBT getTraits(ToolDefinition definition, MaterialNBT materials) {
      Builder builder = ModifierNBT.builder();
      definition.getHook(ToolHooks.TOOL_TRAITS).addTraits(definition, materials, builder);
      return builder.build();
   }

   public record AllMerger(Collection<ToolTraitHook> hooks) implements ToolTraitHook {
      @Override
      public void addTraits(ToolDefinition definition, MaterialNBT materials, ModifierBuilder builder) {
         for (ToolTraitHook hook : this.hooks) {
            hook.addTraits(definition, materials, builder);
         }
      }
   }
}
