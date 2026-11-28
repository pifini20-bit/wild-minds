package slimeknights.tconstruct.library.modifiers.modules.build;

import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.commons.lang3.mutable.MutableFloat;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.mantle.data.predicate.block.BlockPredicate;
import slimeknights.mantle.data.predicate.entity.LivingEntityPredicate;
import slimeknights.tconstruct.library.json.LevelingInt;
import slimeknights.tconstruct.library.json.TinkerEnchantmentLoadable;
import slimeknights.tconstruct.library.json.TinkerLoadables;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ProtectionModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.behavior.EnchantmentModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.mining.BlockHarvestModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.mining.HarvestEnchantmentsModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.LevelingIntModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModuleBuilder.Stack;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

public interface EnchantmentModule extends ModifierModule, LevelingIntModule, ConditionalModule<IToolStackView> {
   LoadableField<Enchantment, EnchantmentModule> ENCHANTMENT = TinkerEnchantmentLoadable.INSTANCE.requiredField("name", EnchantmentModule::enchantment);
   LoadableField<IJsonPredicate<BlockState>, EnchantmentModule> BLOCK = BlockPredicate.LOADER.defaultField("block", EnchantmentModule::block);
   LoadableField<IJsonPredicate<LivingEntity>, EnchantmentModule> HOLDER = LivingEntityPredicate.LOADER.defaultField("holder", EnchantmentModule::holder);

   Enchantment enchantment();

   default IJsonPredicate<BlockState> block() {
      return BlockPredicate.ANY;
   }

   default IJsonPredicate<LivingEntity> holder() {
      return LivingEntityPredicate.ANY;
   }

   static EnchantmentModule.Builder builder(Enchantment enchantment) {
      return new EnchantmentModule.Builder(enchantment);
   }

   public record ArmorHarvest(
      Enchantment enchantment,
      LevelingInt level,
      ModifierCondition<IToolStackView> condition,
      Set<EquipmentSlot> slots,
      IJsonPredicate<BlockState> block,
      IJsonPredicate<LivingEntity> holder
   ) implements EnchantmentModule, HarvestEnchantmentsModifierHook {
      private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.HARVEST_ENCHANTMENTS);
      public static final RecordLoadable<EnchantmentModule.ArmorHarvest> LOADER = RecordLoadable.create(
         ENCHANTMENT,
         LevelingIntModule.FIELD,
         ModifierCondition.TOOL_FIELD,
         TinkerLoadables.EQUIPMENT_SLOT_SET.requiredField("slots", EnchantmentModule.ArmorHarvest::slots),
         BLOCK,
         HOLDER,
         EnchantmentModule.ArmorHarvest::new
      );

      @Internal
      public ArmorHarvest(
         Enchantment enchantment,
         LevelingInt level,
         ModifierCondition<IToolStackView> condition,
         Set<EquipmentSlot> slots,
         IJsonPredicate<BlockState> block,
         IJsonPredicate<LivingEntity> holder
      ) {
         this.enchantment = enchantment;
         this.level = level;
         this.condition = condition;
         this.slots = slots;
         this.block = block;
         this.holder = holder;
      }

      @Deprecated(
         forRemoval = true
      )
      public ArmorHarvest(
         Enchantment enchantment,
         int level,
         ModifierCondition<IToolStackView> condition,
         Set<EquipmentSlot> slots,
         IJsonPredicate<BlockState> block,
         IJsonPredicate<LivingEntity> holder
      ) {
         this(enchantment, LevelingInt.eachLevel(level), condition, slots, block, holder);
      }

      @Override
      public void updateHarvestEnchantments(
         IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context, EquipmentContext equipment, EquipmentSlot slot, Map<Enchantment, Integer> map
      ) {
         if (this.slots.contains(slot)
            && this.condition.matches(tool, modifier)
            && this.block.matches(context.getState())
            && this.holder.matches(context.getLiving())) {
            EnchantmentModifierHook.addEnchantment(map, this.enchantment, this.getLevel(modifier));
         }
      }

      @Override
      public List<ModuleHook<?>> getDefaultHooks() {
         return DEFAULT_HOOKS;
      }

      @Override
      public RecordLoadable<EnchantmentModule.ArmorHarvest> getLoader() {
         return LOADER;
      }
   }

   public static class Builder extends Stack<EnchantmentModule.Builder> {
      private final Enchantment enchantment;
      private LevelingInt lootingLevel = LevelingInt.LEVEL;
      private IJsonPredicate<BlockState> block = BlockPredicate.ANY;
      private IJsonPredicate<LivingEntity> holder = LivingEntityPredicate.ANY;

      @Deprecated(
         forRemoval = true
      )
      public EnchantmentModule.Builder level(int level) {
         return this.lootingLevel(LevelingInt.eachLevel(level));
      }

      public EnchantmentModule.Constant constant() {
         if (this.block == BlockPredicate.ANY && this.holder == LivingEntityPredicate.ANY) {
            return new EnchantmentModule.Constant(this.enchantment, this.lootingLevel, this.condition);
         } else {
            throw new IllegalStateException("Cannot build a constant enchantment module with block or holder conditions");
         }
      }

      public EnchantmentModule.Protection protection() {
         if (this.block == BlockPredicate.ANY && this.holder == LivingEntityPredicate.ANY) {
            return new EnchantmentModule.Protection(this.enchantment, this.lootingLevel, this.condition);
         } else {
            throw new IllegalStateException("Cannot build a constant enchantment module with block or holder conditions");
         }
      }

      public EnchantmentModule.MainHandHarvest mainHandHarvest(Identifier key) {
         return new EnchantmentModule.MainHandHarvest(this.enchantment, this.lootingLevel, this.condition, key, this.block, this.holder);
      }

      public EnchantmentModule.ArmorHarvest armorHarvest(EquipmentSlot... slots) {
         if (slots.length == 0) {
            throw new IllegalArgumentException("Must have at least 1 slot");
         } else {
            Set<EquipmentSlot> set = ImmutableSet.copyOf(slots);
            if (set.contains(EquipmentSlot.MAINHAND)) {
               throw new IllegalArgumentException("Cannot create armor harvest for the main hand slot");
            } else {
               return new EnchantmentModule.ArmorHarvest(this.enchantment, this.lootingLevel, this.condition, set, this.block, this.holder);
            }
         }
      }

      public EnchantmentModule.ArmorHarvest armorHarvest() {
         return this.armorHarvest(HarvestEnchantmentsModifierHook.APPLICABLE_SLOTS);
      }

      public EnchantmentModule.Builder lootingLevel(LevelingInt lootingLevel) {
         this.lootingLevel = lootingLevel;
         return this;
      }

      public EnchantmentModule.Builder block(IJsonPredicate<BlockState> block) {
         this.block = block;
         return this;
      }

      public EnchantmentModule.Builder holder(IJsonPredicate<LivingEntity> holder) {
         this.holder = holder;
         return this;
      }

      private Builder(Enchantment enchantment) {
         this.enchantment = enchantment;
      }
   }

   public static class Constant implements EnchantmentModule, EnchantmentModifierHook {
      private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.ENCHANTMENTS);
      public static final RecordLoadable<EnchantmentModule.Constant> LOADER = RecordLoadable.create(
         ENCHANTMENT, LevelingIntModule.FIELD, ModifierCondition.TOOL_FIELD, EnchantmentModule.Constant::new
      );
      private final Enchantment enchantment;
      private final LevelingInt level;
      private final ModifierCondition<IToolStackView> condition;

      @Deprecated(
         forRemoval = true
      )
      public Constant(Enchantment enchantment, int level, ModifierCondition<IToolStackView> condition) {
         this(enchantment, LevelingInt.eachLevel(level), condition);
      }

      @Deprecated(
         forRemoval = true
      )
      public Constant(Enchantment enchantment, int level) {
         this(enchantment, level, ModifierCondition.ANY_TOOL);
      }

      @Override
      public int updateEnchantmentLevel(IToolStackView tool, ModifierEntry modifier, Enchantment enchantment, int level) {
         if (EnchantmentModifierHook.matches(enchantment, this.enchantment()) && this.condition().matches(tool, modifier)) {
            level += this.getLevel(modifier);
         }

         return level;
      }

      @Override
      public void updateEnchantments(IToolStackView tool, ModifierEntry modifier, Map<Enchantment, Integer> map) {
         if (this.condition().matches(tool, modifier)) {
            EnchantmentModifierHook.addEnchantment(map, this.enchantment(), this.getLevel(modifier));
         }
      }

      @Override
      public List<ModuleHook<?>> getDefaultHooks() {
         return DEFAULT_HOOKS;
      }

      @Override
      public RecordLoadable<EnchantmentModule.Constant> getLoader() {
         return LOADER;
      }

      @Override
      public Enchantment enchantment() {
         return this.enchantment;
      }

      @Override
      public LevelingInt level() {
         return this.level;
      }

      @Override
      public ModifierCondition<IToolStackView> condition() {
         return this.condition;
      }

      protected Constant(Enchantment enchantment, LevelingInt level, ModifierCondition<IToolStackView> condition) {
         this.enchantment = enchantment;
         this.level = level;
         this.condition = condition;
      }
   }

   public record MainHandHarvest(
      Enchantment enchantment,
      LevelingInt level,
      ModifierCondition<IToolStackView> condition,
      Identifier conditionFlag,
      IJsonPredicate<BlockState> block,
      IJsonPredicate<LivingEntity> holder
   ) implements EnchantmentModule, EnchantmentModifierHook, BlockHarvestModifierHook {
      private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.ENCHANTMENTS, ModifierHooks.BLOCK_HARVEST);
      public static final RecordLoadable<EnchantmentModule.MainHandHarvest> LOADER = RecordLoadable.create(
         ENCHANTMENT,
         LevelingIntModule.FIELD,
         ModifierCondition.TOOL_FIELD,
         Loadables.RESOURCE_LOCATION.requiredField("condition_flag", EnchantmentModule.MainHandHarvest::conditionFlag),
         BLOCK,
         HOLDER,
         EnchantmentModule.MainHandHarvest::new
      );

      @Internal
      public MainHandHarvest(
         Enchantment enchantment,
         LevelingInt level,
         ModifierCondition<IToolStackView> condition,
         Identifier conditionFlag,
         IJsonPredicate<BlockState> block,
         IJsonPredicate<LivingEntity> holder
      ) {
         this.enchantment = enchantment;
         this.level = level;
         this.condition = condition;
         this.conditionFlag = conditionFlag;
         this.block = block;
         this.holder = holder;
      }

      @Deprecated(
         forRemoval = true
      )
      public MainHandHarvest(
         Enchantment enchantment,
         int level,
         ModifierCondition<IToolStackView> condition,
         Identifier conditionFlag,
         IJsonPredicate<BlockState> block,
         IJsonPredicate<LivingEntity> holder
      ) {
         this(enchantment, LevelingInt.eachLevel(level), condition, conditionFlag, block, holder);
      }

      @Override
      public void startHarvest(IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context) {
         if (this.condition.matches(tool, modifier) && this.block.matches(context.getState()) && this.holder.matches(context.getLiving())) {
            tool.getPersistentData().putBoolean(this.conditionFlag, true);
         }

         BlockHarvestModifierHook.super.startHarvest(tool, modifier, context);
      }

      @Override
      public void finishHarvest(IToolStackView tool, ModifierEntry modifier, ToolHarvestContext context, int harvested) {
         tool.getPersistentData().remove(this.conditionFlag);
      }

      @Override
      public int updateEnchantmentLevel(IToolStackView tool, ModifierEntry modifier, Enchantment enchantment, int level) {
         if (EnchantmentModifierHook.matches(enchantment, this.enchantment()) && tool.getPersistentData().getBoolean(this.conditionFlag)) {
            level += this.getLevel(modifier);
         }

         return level;
      }

      @Override
      public void updateEnchantments(IToolStackView tool, ModifierEntry modifier, Map<Enchantment, Integer> map) {
         if (tool.getPersistentData().getBoolean(this.conditionFlag)) {
            EnchantmentModifierHook.addEnchantment(map, this.enchantment(), this.getLevel(modifier));
         }
      }

      @Override
      public List<ModuleHook<?>> getDefaultHooks() {
         return DEFAULT_HOOKS;
      }

      @Override
      public RecordLoadable<EnchantmentModule.MainHandHarvest> getLoader() {
         return LOADER;
      }
   }

   public static class Protection extends EnchantmentModule.Constant implements ProtectionModifierHook {
      private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.ENCHANTMENTS, ModifierHooks.PROTECTION);
      public static final RecordLoadable<EnchantmentModule.Constant> LOADER = RecordLoadable.create(
         ENCHANTMENT, LevelingIntModule.FIELD, ModifierCondition.TOOL_FIELD, EnchantmentModule.Protection::new
      );

      protected Protection(Enchantment enchantment, LevelingInt level, ModifierCondition<IToolStackView> condition) {
         super(enchantment, level, condition);
      }

      @Deprecated(
         forRemoval = true
      )
      public Protection(Enchantment enchantment, int level, ModifierCondition<IToolStackView> condition) {
         super(enchantment, level, condition);
      }

      @Override
      public List<ModuleHook<?>> getDefaultHooks() {
         return DEFAULT_HOOKS;
      }

      @Override
      public RecordLoadable<EnchantmentModule.Constant> getLoader() {
         return LOADER;
      }

      @Override
      public float getProtectionModifier(
         IToolStackView tool, ModifierEntry modifier, EquipmentContext context, EquipmentSlot slotType, DamageSource source, float modifierValue
      ) {
         if (this.condition().matches(tool, modifier)) {
            int subtractLevel = this.getLevel(modifier);
            Enchantment enchantment = this.enchantment();
            if (subtractLevel > 0
               && enchantment.matchingSlot(slotType)
               && !source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)
               && context.getLevel() instanceof ServerLevel serverLevel) {
               MutableFloat protection = new MutableFloat(0.0F);
               enchantment.modifyDamageProtection(
                  serverLevel, subtractLevel, context.getEntity().getItemBySlot(slotType), context.getEntity(), source, protection
               );
               modifierValue -= protection.floatValue();
            }
         }

         return modifierValue;
      }
   }
}
