package com.otectus.immersivesmithing.quality;

import com.otectus.immersivesmithing.port.Nbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Per-stack smithing quality, stored in the namespaced {@code immersive_smithing} compound so other mods' NBT is
 * left alone. Stacks without it behave exactly like ordinary items (Standard baseline).
 */
public record QualityData(int forgeScore, int anvilScore, boolean faulty) {
    public static final String ROOT = "immersive_smithing";
    public static final int VERSION = 1;
    public static final String CARRY = "DurabilityCarry";

    public QualityData {
        forgeScore = Mth.clamp(forgeScore, 0, 100);
        anvilScore = Mth.clamp(anvilScore, 0, 100);
    }

    public SmithingQuality quality() {
        return SmithingQuality.overall(forgeScore, anvilScore, faulty);
    }

    public int overallScore() {
        return SmithingQuality.overallScore(forgeScore, anvilScore);
    }

    public SmithingQuality durabilityQuality() {
        return faulty ? SmithingQuality.FAULTY : SmithingQuality.fromScore(forgeScore);
    }

    public SmithingQuality efficacyQuality() {
        return faulty ? SmithingQuality.FAULTY : SmithingQuality.fromScore(anvilScore);
    }

    public QualityData withForgeScore(int score) {
        return new QualityData(score, anvilScore, faulty);
    }

    public QualityData withAnvilScore(int score) {
        return new QualityData(forgeScore, score, faulty);
    }

    public static boolean has(ItemStack stack) {
        CompoundTag tag = Nbt.tag(stack);
        return tag != null && tag.contains(ROOT) && tag.getCompoundOrEmpty(ROOT).getBooleanOr("Forged", false);
    }

    public static Optional<QualityData> get(ItemStack stack) {
        if (!has(stack)) return Optional.empty();
        CompoundTag root = Nbt.tag(stack).getCompoundOrEmpty(ROOT);
        return Optional.of(new QualityData(root.getIntOr("ForgeScore", 0), root.getIntOr("AnvilScore", 0), root.getBooleanOr("Faulty", false)));
    }

    /** Writes this quality onto the stack, keeping any durability carry already accumulated. */
    public void apply(ItemStack stack) {
        Nbt.update(stack, tag -> {
            CompoundTag root = tag.getCompoundOrEmpty(ROOT);
            root.putInt("Version", VERSION);
            root.putBoolean("Forged", true);
            root.putInt("ForgeScore", forgeScore);
            root.putInt("AnvilScore", anvilScore);
            root.putBoolean("Faulty", faulty);
            root.putString("Quality", quality().id());
            tag.put(ROOT, root);
        });
    }

    /** Removes quality (used when equipment is melted down). */
    public static void clear(ItemStack stack) {
        Nbt.removeElement(stack, ROOT);
    }
}
