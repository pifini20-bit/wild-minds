package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.List;
import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.MultiplierNBT;
import slimeknights.tconstruct.library.tools.nbt.MultiplierNBT.Builder;
import slimeknights.tconstruct.library.tools.stat.INumericToolStat;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.tools.modules.ArmorModuleBuilder;

public record MultiplyStatsModule(MultiplierNBT multipliers) implements ToolStatsHook, ToolModule {
   public static final RecordLoadable<MultiplyStatsModule> LOADER = RecordLoadable.create(
      MultiplierNBT.LOADABLE.requiredField("multipliers", MultiplyStatsModule::multipliers), MultiplyStatsModule::new
   );
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ToolHooks.TOOL_STATS);

   @Override
   public RecordLoadable<MultiplyStatsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public void addToolStats(IToolContext context, ModifierStatsBuilder builder) {
      for (INumericToolStat<?> stat : this.multipliers.getContainedStats()) {
         stat.multiplyAll(builder, this.multipliers.get(stat));
      }
   }

   public static MultiplyStatsModule.ArmorBuilder armor(List<ArmorType> slots) {
      return new MultiplyStatsModule.ArmorBuilder(slots);
   }

   public static class ArmorBuilder implements ArmorModuleBuilder<MultiplyStatsModule> {
      private final List<ArmorType> slotTypes;
      private final Builder[] builders = new Builder[4];

      private ArmorBuilder(List<ArmorType> slotTypes) {
         this.slotTypes = slotTypes;

         for (ArmorType slotType : slotTypes) {
            this.builders[slotType.ordinal()] = MultiplierNBT.builder();
         }
      }

      protected Builder getBuilder(ArmorType slotType) {
         Builder builder = this.builders[slotType.ordinal()];
         if (builder == null) {
            throw new IllegalArgumentException("Unsupported slot type " + slotType);
         } else {
            return builder;
         }
      }

      public MultiplyStatsModule.ArmorBuilder set(ArmorType slotType, INumericToolStat<?> stat, float value) {
         this.getBuilder(slotType).set(stat, value);
         return this;
      }

      public MultiplyStatsModule.ArmorBuilder setAll(INumericToolStat<?> stat, float value) {
         for (ArmorType slotType : this.slotTypes) {
            this.set(slotType, stat, value);
         }

         return this;
      }

      public final MultiplyStatsModule.ArmorBuilder setInOrder(INumericToolStat<?> stat, float... values) {
         if (values.length != this.slotTypes.size()) {
            throw new IllegalStateException("Wrong number of stats set");
         } else {
            for (int i = 0; i < values.length; i++) {
               this.set(this.slotTypes.get(i), stat, values[i]);
            }

            return this;
         }
      }

      public MultiplyStatsModule build(ArmorType slot) {
         return new MultiplyStatsModule(this.getBuilder(slot).build());
      }
   }
}
