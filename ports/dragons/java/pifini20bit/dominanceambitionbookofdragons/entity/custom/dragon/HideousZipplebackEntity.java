package pifini20bit.dominanceambitionbookofdragons.entity.custom.dragon;

import com.wildminds.liveengine.body.stats.FaunaProfile;
import com.wildminds.liveengine.chassis.component.FaunaComponentRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.entity.ability.GasIgniteAbility;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;

public class HideousZipplebackEntity extends DragonBase {
   public HideousZipplebackEntity(EntityType<? extends TamableAnimal> pEntityType, Level pLevel) {
      super(pEntityType, pLevel);
   }

   public static Builder setAttributes() {
      return DragonBase.createFaunaAttributes();
   }

   protected FaunaProfile buildProfile() {
      return dragonProfile().build();
   }

   protected void registerSpeciesComponents(FaunaComponentRegistry registry) {
      this.registerJawsAndBreath(registry);
      this.setSecondaryAbility(new GasIgniteAbility());
   }

   @Override
   public DragonType getDragonType() {
      return DragonType.HIDEOUS_ZIPPLEBACK;
   }

   @Override
   public ItemStack getScaleItem() {
      return new ItemStack((ItemLike)ModItems.ZIPPLEBACK_SCALES.get());
   }
}
