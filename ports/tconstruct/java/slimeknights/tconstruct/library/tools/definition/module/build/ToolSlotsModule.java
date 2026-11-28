package slimeknights.tconstruct.library.tools.definition.module.build;

import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public record ToolSlotsModule(Map<SlotType, Integer> slots) implements VolatileDataToolHook, ToolModule {
   public static final RecordLoadable<ToolSlotsModule> LOADER = RecordLoadable.create(
      SlotType.LOADABLE.mapWithValues(IntLoadable.FROM_ONE).requiredField("slots", ToolSlotsModule::slots), ToolSlotsModule::new
   );
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ToolHooks.VOLATILE_DATA);

   public static ToolSlotsModule.Builder builder() {
      return new ToolSlotsModule.Builder();
   }

   @Override
   public RecordLoadable<ToolSlotsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public void addVolatileData(IToolContext context, ToolDataNBT volatileData) {
      for (Entry<SlotType, Integer> entry : this.slots.entrySet()) {
         volatileData.addSlots(entry.getKey(), entry.getValue());
      }
   }

   public static class Builder {
      private final com.google.common.collect.ImmutableMap.Builder<SlotType, Integer> builder = ImmutableMap.builder();

      private Builder() {
      }

      public ToolSlotsModule.Builder slots(SlotType slotType, int count) {
         this.builder.put(slotType, count);
         return this;
      }

      public ToolSlotsModule build() {
         return new ToolSlotsModule(this.builder.build());
      }
   }
}
