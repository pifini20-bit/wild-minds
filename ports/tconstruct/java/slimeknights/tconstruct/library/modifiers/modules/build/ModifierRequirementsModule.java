package slimeknights.tconstruct.library.modifiers.modules.build;

import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.data.loadable.primitive.StringLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.tconstruct.library.json.IntRange;
import slimeknights.tconstruct.library.json.predicate.modifier.ModifierPredicate;
import slimeknights.tconstruct.library.json.predicate.tool.HasModifierPredicate;
import slimeknights.tconstruct.library.json.predicate.tool.ToolContextPredicate;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.display.RequirementsModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.util.LazyModifier;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.utils.RomanNumeralHelper;
import slimeknights.tconstruct.library.utils.Util;

public class ModifierRequirementsModule implements ValidateModifierHook, ModifierModule, RequirementsModifierHook {
   public static final RecordLoadable<ModifierRequirementsModule> LOADER = RecordLoadable.create(
      ToolContextPredicate.LOADER.requiredField("requirement", m -> m.requirement),
      ModifierEntry.VALID_LEVEL.defaultField("modifier_level", m -> m.level),
      StringLoadable.DEFAULT.requiredField("translation_key", m -> m.translationKey),
      ModifierEntry.LOADABLE.list(0).defaultField("display_modifiers", List.of(), m -> m.display),
      ModifierRequirementsModule::new
   );
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.VALIDATE_UPGRADE, ModifierHooks.REQUIREMENTS);
   private final IJsonPredicate<IToolContext> requirement;
   private final IntRange level;
   private final String translationKey;
   private final List<ModifierEntry> display;

   private ModifierRequirementsModule(IJsonPredicate<IToolContext> requirement, IntRange level, String translationKey, List<ModifierEntry> display) {
      this.requirement = requirement;
      this.level = level;
      this.translationKey = translationKey;
      this.display = display;
   }

   private Component errorMessage(int modifierLevel) {
      return Component.translatable(this.translationKey, RomanNumeralHelper.getNumeral(this.level.min()), modifierLevel, this.level.min(), this.level.max());
   }

   @Nullable
   @Override
   public Component validate(IToolStackView tool, ModifierEntry modifier) {
      return this.level.test(modifier.getLevel()) && !this.requirement.matches(tool) ? this.errorMessage(modifier.getLevel()) : null;
   }

   @Nullable
   @Override
   public Component requirementsError(ModifierEntry entry) {
      return this.level.test(entry.getLevel()) ? this.errorMessage(entry.getLevel()) : null;
   }

   @Override
   public List<ModifierEntry> displayModifiers(ModifierEntry entry) {
      return this.level.test(entry.getLevel()) ? this.display : List.of();
   }

   @Override
   public RecordLoadable<ModifierRequirementsModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   public static ModifierRequirementsModule.Builder builder() {
      return new ModifierRequirementsModule.Builder();
   }

   public static class Builder {
      private final com.google.common.collect.ImmutableList.Builder<IJsonPredicate<IToolContext>> requirements = ImmutableList.builder();
      private final com.google.common.collect.ImmutableList.Builder<ModifierEntry> displayModifiers = ImmutableList.builder();
      private int minLevel = 1;
      private int maxLevel = ModifierEntry.VALID_LEVEL.max();
      private String translationKey;

      private Builder() {
      }

      public ModifierRequirementsModule.Builder modifierKey(ModifierId id) {
         this.translationKey = Util.makeTranslationKey("modifier", id.getId()) + ".requirements";
         return this;
      }

      public ModifierRequirementsModule.Builder modifierKey(LazyModifier id) {
         this.translationKey = Util.makeTranslationKey("modifier", id.getId().getId()) + ".requirements";
         return this;
      }

      @CanIgnoreReturnValue
      public ModifierRequirementsModule.Builder displayModifier(ModifierId id, int level) {
         this.displayModifiers.add(new ModifierEntry(id, level));
         return this;
      }

      public ModifierRequirementsModule.Builder requirement(IJsonPredicate<IToolContext> requirement) {
         this.requirements.add(requirement);
         return this;
      }

      public ModifierRequirementsModule.Builder requireUpgrade(ModifierId id, int level) {
         this.displayModifier(id, level);
         this.requirements.add(HasModifierPredicate.hasUpgrade(id, level));
         return this;
      }

      public ModifierRequirementsModule.Builder requireModifier(ModifierId id, int level) {
         this.displayModifier(id, level);
         this.requirements.add(HasModifierPredicate.hasModifier(id, level));
         return this;
      }

      public ModifierRequirementsModule.Builder requireUpgrade(TagKey<Modifier> tag, int level) {
         this.requirements.add(HasModifierPredicate.hasUpgrade(ModifierPredicate.tag(tag), level));
         return this;
      }

      public ModifierRequirementsModule.Builder requireModifier(TagKey<Modifier> tag, int level) {
         this.requirements.add(HasModifierPredicate.hasModifier(ModifierPredicate.tag(tag), level));
         return this;
      }

      public ModifierRequirementsModule build() {
         if (this.translationKey == null) {
            throw new IllegalStateException("Must set translation key");
         } else {
            List<IJsonPredicate<IToolContext>> predicates = this.requirements.build();
            if (predicates.isEmpty()) {
               throw new IllegalStateException("Must have at least one requirement");
            } else {
               IntRange range = ModifierEntry.VALID_LEVEL.range(this.minLevel, this.maxLevel);
               List<ModifierEntry> display = this.displayModifiers.build();
               return predicates.size() == 1
                  ? new ModifierRequirementsModule(predicates.get(0), range, this.translationKey, display)
                  : new ModifierRequirementsModule(ToolContextPredicate.LOADER.and(predicates), range, this.translationKey, display);
            }
         }
      }

      public ModifierRequirementsModule.Builder minLevel(int minLevel) {
         this.minLevel = minLevel;
         return this;
      }

      public ModifierRequirementsModule.Builder maxLevel(int maxLevel) {
         this.maxLevel = maxLevel;
         return this;
      }

      public ModifierRequirementsModule.Builder translationKey(String translationKey) {
         this.translationKey = translationKey;
         return this;
      }
   }
}
