package slimeknights.tconstruct.library.modifiers.modules.build;

import java.util.List;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.json.LevelingValue;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ToolStatsModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModuleBuilder.Context;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.INumericToolStat;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

public record StatCopyModule(INumericToolStat<?> target, INumericToolStat<?> source, LevelingValue percentage, ModifierCondition<IToolContext> condition)
   implements ToolStatsModifierHook,
   ModifierModule,
   ConditionalModule<IToolContext> {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.TOOL_STATS);
   public static RecordLoadable<StatCopyModule> LOADER = RecordLoadable.create(
      ToolStats.NUMERIC_LOADER.requiredField("target", StatCopyModule::target),
      ToolStats.NUMERIC_LOADER.requiredField("source", StatCopyModule::source),
      LevelingValue.LOADABLE.directField(StatCopyModule::percentage),
      ModifierCondition.CONTEXT_FIELD,
      StatCopyModule::new
   );

   @Internal
   public StatCopyModule(INumericToolStat<?> target, INumericToolStat<?> source, LevelingValue percentage, ModifierCondition<IToolContext> condition) {
      this.target = target;
      this.source = source;
      this.percentage = percentage;
      this.condition = condition;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public RecordLoadable<StatCopyModule> getLoader() {
      return LOADER;
   }

   @Override
   public Integer getPriority() {
      return 50;
   }

   @Override
   public void addToolStats(IToolContext context, ModifierEntry modifier, ModifierStatsBuilder builder) {
      if (this.condition.matches(context, modifier)) {
         this.target
            .add(
               builder,
               builder.getStat((IToolStat<Number>)this.source).floatValue()
                  * this.percentage.compute(modifier.getEffectiveLevel())
                  / builder.getMultiplier(this.source)
            );
      }
   }

   public static StatCopyModule.Builder builder(INumericToolStat<?> target, INumericToolStat<?> source) {
      return new StatCopyModule.Builder(target, source);
   }

   public static class Builder extends Context<StatCopyModule.Builder> implements LevelingValue.Builder<StatCopyModule> {
      private final INumericToolStat<?> target;
      private final INumericToolStat<?> source;

      public StatCopyModule amount(float flat, float eachLevel) {
         return new StatCopyModule(this.target, this.source, new LevelingValue(flat, eachLevel), this.condition);
      }

      private Builder(INumericToolStat<?> target, INumericToolStat<?> source) {
         this.target = target;
         this.source = source;
      }
   }
}
