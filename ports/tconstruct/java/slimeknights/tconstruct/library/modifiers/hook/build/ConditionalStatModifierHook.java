package slimeknights.tconstruct.library.modifiers.hook.build;

import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.stat.FloatToolStat;

public interface ConditionalStatModifierHook {
   float modifyStat(IToolStackView var1, ModifierEntry var2, LivingEntity var3, FloatToolStat var4, float var5, float var6);

   static float getModifiedStat(IToolStackView tool, @Nullable LivingEntity living, FloatToolStat stat, float value) {
      if (living != null && stat.supports(tool.getItem())) {
         float multiplier = tool.getMultiplier(stat);

         for (ModifierEntry entry : tool.getModifierList()) {
            value = entry.getHook(ModifierHooks.CONDITIONAL_STAT).modifyStat(tool, entry, living, stat, value, multiplier);
         }
      }

      return stat.clamp(value);
   }

   static float getModifiedStat(IToolStackView tool, @Nullable LivingEntity living, FloatToolStat stat) {
      return getModifiedStat(tool, living, stat, tool.getStats().get(stat));
   }

   public record AllMerger(Collection<ConditionalStatModifierHook> modules) implements ConditionalStatModifierHook {
      @Override
      public float modifyStat(IToolStackView tool, ModifierEntry modifier, LivingEntity living, FloatToolStat stat, float baseValue, float multiplier) {
         for (ConditionalStatModifierHook hook : this.modules) {
            baseValue = hook.modifyStat(tool, modifier, living, stat, baseValue, multiplier);
         }

         return baseValue;
      }
   }
}
