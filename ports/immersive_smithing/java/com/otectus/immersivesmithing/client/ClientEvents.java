package com.otectus.immersivesmithing.client;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.config.ClientConfig;
import com.otectus.immersivesmithing.quality.QualityCalculator;
import com.otectus.immersivesmithing.quality.MakersMark;
import com.otectus.immersivesmithing.quality.QualityData;
import com.otectus.immersivesmithing.quality.SmithingQuality;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import com.otectus.immersivesmithing.port.Dist;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Client gameplay events: the quality tooltip. */
public final class ClientEvents {

    /** Fabric 26.2 port: from Fabric's ItemTooltipCallback. */
    public static void onTooltip(net.minecraft.world.item.ItemStack stack, List<Component> toolTip) {
        if (com.otectus.immersivesmithing.compat.epicknights.LoadedEquipment.hasPayload(stack))
            toolTip.add(Component.translatable("tooltip.immersive_smithing.unload_first").withStyle(ChatFormatting.GRAY));
        Optional<QualityData> data = QualityData.get(stack);
        if (data.isEmpty()) return;
        if (com.otectus.immersivesmithing.compat.epicknights.ExternalWorkflow.owns(stack)) {
            toolTip.add(Component.translatable("tooltip.immersive_smithing.external_workflow").withStyle(ChatFormatting.GRAY));
            return;
        }
        var role = com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.role(stack);
        boolean neutral = com.otectus.immersivesmithing.quality.QualityHooks.isShield(stack)
                || role == com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.Role.HORSE_ARMOR
                || role == com.otectus.immersivesmithing.compat.epicknights.EpicEquipment.Role.DECORATION;
        QualityData q = data.get();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("tooltip.immersive_smithing.quality", q.quality().displayName()).withStyle(ChatFormatting.GOLD));
        if (q.faulty()) {
            lines.add(Component.translatable("tooltip.immersive_smithing.faulty").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        }
        Optional<MakersMark> mark = MakersMark.get(stack);
        mark.ifPresent(m -> lines.add(Component.translatable("tooltip.immersive_smithing.crafted_by", m.smithName())
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
        if (net.minecraft.client.Minecraft.getInstance().hasShiftDown()) {
            lines.add(detail("tooltip.immersive_smithing.durability_quality", q.durabilityQuality(), q.forgeScore(), QualityCalculator.durabilityMultiplier(q)));
            lines.add(Component.translatable("tooltip.immersive_smithing.durability_effect").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(detail("tooltip.immersive_smithing.efficacy_quality", q.efficacyQuality(), q.anvilScore(), neutral ? 1 : QualityCalculator.efficacyMultiplier(q)));
            lines.add(Component.translatable(neutral ? "tooltip.immersive_smithing.native_defence"
                    : "tooltip.immersive_smithing.efficacy_effect").withStyle(ChatFormatting.DARK_GRAY));
            if (q.faulty()) lines.add(Component.translatable("tooltip.immersive_smithing.faulty_next").withStyle(ChatFormatting.RED));
            if (mark.isEmpty()) lines.add(Component.translatable("tooltip.immersive_smithing.forged_by").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            lines.add(Component.translatable("tooltip.immersive_smithing.hold_shift").withStyle(ChatFormatting.DARK_GRAY));
        }
        List<Component> tooltip = toolTip;
        tooltip.addAll(Math.min(1, tooltip.size()), lines);
    }

    private static Component detail(String key, SmithingQuality quality, int score, double multiplier) {
        MutableComponent label = quality.displayName().copy();
        if (ClientConfig.get(ClientConfig.SHOW_NUMERIC_QUALITY_SCORES) && quality != SmithingQuality.FAULTY) {
            label = Component.translatable("tooltip.immersive_smithing.quality_with_score", label, score);
        }
        return Component.translatable(key, label, Math.round(multiplier * 100.0)).withStyle(ChatFormatting.GRAY);
    }

    private ClientEvents() {}
}
