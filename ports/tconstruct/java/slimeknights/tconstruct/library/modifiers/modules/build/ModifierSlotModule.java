package slimeknights.tconstruct.library.modifiers.modules.build;

import java.util.List;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.field.LegacyField;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.json.LevelingInt;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.VolatileDataModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModuleBuilder.Context;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public record ModifierSlotModule(SlotType type, LevelingInt count, ModifierCondition<IToolContext> condition)
   implements VolatileDataModifierHook,
   ModifierModule,
   ConditionalModule<IToolContext> {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.VOLATILE_DATA);
   public static final RecordLoadable<ModifierSlotModule> LOADER = RecordLoadable.create(
      SlotType.LOADABLE.requiredField("name", ModifierSlotModule::type),
      IntLoadable.ANY_SHORT.defaultField("flat", 0, m -> m.count.flat()),
      new LegacyField<>(IntLoadable.ANY_SHORT.defaultField("each_level", 0, m -> m.count.eachLevel()), "count"),
      ModifierCondition.CONTEXT_FIELD,
      (type, flat, leveling, condition) -> new ModifierSlotModule(type, new LevelingInt(flat, leveling), condition)
   );

   @Internal
   public ModifierSlotModule(SlotType type, LevelingInt count, ModifierCondition<IToolContext> condition) {
      this.type = type;
      this.count = count;
      this.condition = condition;
   }

   @Deprecated(
      forRemoval = true
   )
   public ModifierSlotModule(SlotType type, int count, ModifierCondition<IToolContext> condition) {
      this(type, LevelingInt.eachLevel(count), condition);
   }

   @Deprecated(
      forRemoval = true
   )
   public ModifierSlotModule(SlotType type, int count) {
      this(type, count, ModifierCondition.ANY_CONTEXT);
   }

   @Deprecated(
      forRemoval = true
   )
   public ModifierSlotModule(SlotType type) {
      this(type, 1);
   }

   @Override
   public Integer getPriority() {
      return 50;
   }

   @Override
   public void addVolatileData(IToolContext context, ModifierEntry modifier, ToolDataNBT volatileData) {
      if (this.condition.matches(context, modifier)) {
         volatileData.addSlots(this.type, this.count.computeForLevel(modifier.getEffectiveLevel()));
      }
   }

   @Override
   public RecordLoadable<ModifierSlotModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   public static ModifierSlotModule.Builder slot(SlotType slotType) {
      return new ModifierSlotModule.Builder(slotType);
   }

   public static class Builder extends Context<ModifierSlotModule.Builder> implements LevelingInt.Builder<ModifierSlotModule> {
      private final SlotType slotType;

      public ModifierSlotModule amount(int flat, int eachLevel) {
         return new ModifierSlotModule(this.slotType, new LevelingInt(flat, eachLevel), this.condition);
      }

      private Builder(SlotType slotType) {
         this.slotType = slotType;
      }
   }
}
