package pifini20bit.dominanceambitionbookofdragons.item.custom;

import com.wildminds.liveengine.compat.StackData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.entity.projectile.PaintballEntity;

public class PaintballItem extends Item implements DyeableLeatherItem {
   private static final int UNDYED = 16383998;
   private final boolean glow;

   public PaintballItem(boolean glow, Properties properties) {
      super(properties);
      this.glow = glow;
   }

   public boolean glow() {
      return this.glow;
   }

   public static int rgb(ItemStack stack) {
      return StackData.dyeTint(stack, 16383998) & 16777215;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      level.playSound(
         null,
         player.getX(),
         player.getY(),
         player.getZ(),
         SoundEvents.SNOWBALL_THROW,
         SoundSource.NEUTRAL,
         0.5F,
         0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F)
      );
      if (!level.isClientSide()) {
         PaintballEntity ball = new PaintballEntity(level, player);
         ball.setItem(stack.copyWithCount(1));
         ball.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
         level.addFreshEntity(ball);
      }

      player.awardStat(Stats.ITEM_USED.get(this));
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
   }
}
