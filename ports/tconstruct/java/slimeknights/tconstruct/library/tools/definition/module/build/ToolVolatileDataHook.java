package slimeknights.tconstruct.library.tools.definition.module.build;

import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

@FunctionalInterface
public interface ToolVolatileDataHook {
   void addVolatileData(IToolContext var1, ToolDataNBT var2);
}
