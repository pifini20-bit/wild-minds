package com.otectus.immersivesmithing.item;

import com.otectus.immersivesmithing.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.otectus.immersivesmithing.port.Dist;
import com.otectus.immersivesmithing.port.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The in-game Smithing Guide. Opens a client-only book screen; no guide-book mod is required. */
public class SmithingGuideItem extends Item {

    public SmithingGuideItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.openGuide(-1));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.immersive_smithing.guide").withStyle(ChatFormatting.GRAY));
    }
}
