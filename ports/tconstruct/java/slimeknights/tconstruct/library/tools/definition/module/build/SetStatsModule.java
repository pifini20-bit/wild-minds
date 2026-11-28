package slimeknights.tconstruct.library.tools.definition.module.build;

import java.util.List;
import net.minecraft.world.item.equipment.ArmorType;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.StatsNBT;
import slimeknights.tconstruct.library.tools.nbt.StatsNBT.Builder;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.modules.ArmorModuleBuilder;

public record SetStatsModule(StatsNBT stats) implements ToolStatsHook, ToolModule {
   public static final RecordLoadable<SetStatsModule> LOADER = RecordLoadable.create(
      StatsNBT.LOADABLE.requiredField("stats", SetStatsModule::stats), SetStatsModule::new
   );
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ToolHooks.TOOL_STATS);

   @Override
   public RecordLoadable<SetStatsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   private <T> void setStat(IToolStat<T> stat, ModifierStatsBuilder builder) {
      stat.update(builder, this.stats.get(stat));
   }

   @Override
   public void addToolStats(IToolContext context, ModifierStatsBuilder builder) {
      for (IToolStat<?> stat : this.stats.getContainedStats()) {
         this.setStat(stat, builder);
      }
   }

   public static SetStatsModule.ArmorBuilder armor(List<ArmorType> slots) {
      return new SetStatsModule.ArmorBuilder(slots);
   }

   public static class ArmorBuilder implements ArmorModuleBuilder<SetStatsModule> {
      private final List<ArmorType> slotTypes;
      private final Builder[] builders = new Builder[4];

      private ArmorBuilder(List<ArmorType> slotTypes) {
         this.slotTypes = slotTypes;

         for (ArmorType slotType : slotTypes) {
            this.builders[slotType.ordinal()] = StatsNBT.builder();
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

      public <T> SetStatsModule.ArmorBuilder set(ArmorType slotType, IToolStat<T> stat, T value) {
         this.getBuilder(slotType).set(stat, value);
         return this;
      }

      public SetStatsModule.ArmorBuilder set(ArmorType slotType, IToolStat<Float> stat, float value) {
         return this.set(slotType, stat, Float.valueOf(value));
      }

      public <T> SetStatsModule.ArmorBuilder setAll(IToolStat<T> stat, T value) {
         for (ArmorType slotType : this.slotTypes) {
            this.set(slotType, stat, value);
         }

         return this;
      }

      public SetStatsModule.ArmorBuilder setAll(IToolStat<Float> stat, float value) {
         return this.setAll(stat, Float.valueOf(value));
      }

      public final SetStatsModule.ArmorBuilder setInOrder(IToolStat<Float> stat, float... values) {
         if (values.length != this.slotTypes.size()) {
            throw new IllegalStateException("Wrong number of stats set");
         } else {
            for (int i = 0; i < values.length; i++) {
               this.set(this.slotTypes.get(i), stat, values[i]);
            }

            return this;
         }
      }

      public SetStatsModule.ArmorBuilder durabilityFactor(float maxDamageFactor) {
         for (ArmorType slotType : this.slotTypes) {
            this.set(slotType, ToolStats.DURABILITY, ArmorModuleBuilder.MAX_DAMAGE_ARRAY[slotType.ordinal()] * maxDamageFactor);
         }

         return this;
      }

      public SetStatsModule build(ArmorType slot) {
         return new SetStatsModule(this.getBuilder(slot).build());
      }
   }
}
