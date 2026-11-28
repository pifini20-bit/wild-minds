package slimeknights.tconstruct.library.modifiers.modules.build;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.VolatileDataModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolDataNBT;

public record VolatileFlagModule(Identifier flag, ModifierCondition<IToolContext> condition)
   implements VolatileDataModifierHook,
   ProjectileLaunchModifierHook,
   ModifierModule,
   ConditionalModule<IToolContext> {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.VOLATILE_DATA);
   public static final RecordLoadable<VolatileFlagModule> LOADER = RecordLoadable.create(
      Loadables.RESOURCE_LOCATION.requiredField("flag", VolatileFlagModule::flag), ModifierCondition.CONTEXT_FIELD, VolatileFlagModule::new
   );

   public VolatileFlagModule(Identifier flag) {
      this(flag, ModifierCondition.ANY_CONTEXT);
   }

   @Override
   public void addVolatileData(IToolContext context, ModifierEntry modifier, ToolDataNBT volatileData) {
      if (this.condition.matches(context, modifier)) {
         volatileData.putBoolean(this.flag, true);
      }
   }

   @Override
   public void onProjectileLaunch(
      IToolStackView tool,
      ModifierEntry modifier,
      LivingEntity shooter,
      Projectile projectile,
      @Nullable AbstractArrow arrow,
      ModDataNBT persistentData,
      boolean primary
   ) {
      if (this.condition.matches(tool, modifier)) {
         persistentData.putBoolean(this.flag, true);
      }
   }

   @Override
   public RecordLoadable<VolatileFlagModule> getLoader() {
      return LOADER;
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }
}
