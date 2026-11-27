package slimeknights.tconstruct.tools.modifiers.ability.interaction;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.modifiers.modules.behavior.ShowOffhandModule;
import slimeknights.tconstruct.library.module.ModuleHookMap.Builder;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.modules.interaction.HarvestModule;
import javax.annotation.Nullable;

/**
 * @deprecated use {@link HarvestModule}
 */
@Deprecated(forRemoval = true)
public class HarvestAbilityModifier extends NoLevelsModifier {
  private final int priority;

  @Override
  protected void registerHooks(Builder hookBuilder) {
    hookBuilder.addModule(ShowOffhandModule.DISALLOW_BROKEN);
    hookBuilder.addModule(HarvestModule.INSTANCE);
  }

  @Override
  public boolean shouldDisplay(boolean advanced) {
    return priority > Short.MIN_VALUE;
  }

  @Override
  public Component getDisplayName(IToolStackView tool, ModifierEntry entry, @Nullable RegistryAccess access) {
    return InteractionSource.formatModifierName(tool, this, super.getDisplayName(tool, entry, access));
  }

  public HarvestAbilityModifier(final int priority) {
    this.priority = priority;
  }

  public int getPriority() {
    return this.priority;
  }
}
