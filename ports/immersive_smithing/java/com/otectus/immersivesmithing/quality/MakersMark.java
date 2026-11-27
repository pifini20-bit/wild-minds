package com.otectus.immersivesmithing.quality;

import com.otectus.immersivesmithing.port.Nbt;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The smith's mark on a finished piece: who forged it (stamped at the quench, never editable) and whether they
 * signed it with a title and an inscription. Both live in the {@code immersive_smithing} compound next to the
 * quality scores; the title and inscription themselves are written as the vanilla display name and lore so every
 * tooltip mod shows them.
 */
public record MakersMark(String smithName, UUID smithId, boolean signed) {
    public static final String SMITH_NAME = "SmithName";
    public static final String SMITH_UUID = "SmithUUID";
    public static final String SIGNED = "Signed";

    public static Optional<MakersMark> get(ItemStack stack) {
        CompoundTag tag = Nbt.tag(stack);
        if (tag == null || !tag.contains(QualityData.ROOT)) return Optional.empty();
        CompoundTag root = tag.getCompoundOrEmpty(QualityData.ROOT);
        if (!Nbt.hasUUID(root, SMITH_UUID)) return Optional.empty();
        return Optional.of(new MakersMark(root.getStringOr(SMITH_NAME, ""), Nbt.getUUID(root, SMITH_UUID), root.getBooleanOr(SIGNED, false)));
    }

    /** Records who forged the piece. Called once, at the quench. */
    public static void stamp(ItemStack stack, Player smith) {
        Nbt.update(stack, tag -> {
            CompoundTag root = tag.getCompoundOrEmpty(QualityData.ROOT);
            root.putString(SMITH_NAME, smith.getGameProfile().name());
            Nbt.putUUID(root, SMITH_UUID, smith.getUUID());
            root.putBoolean(SIGNED, false);
            tag.put(QualityData.ROOT, root);
        });
    }

    /** Whether this player forged the piece and may sign or re-sign it. Faulty work is never signed. */
    public static boolean canSign(ItemStack stack, Player player, boolean allowRename) {
        Optional<MakersMark> mark = get(stack);
        Optional<QualityData> quality = QualityData.get(stack);
        if (mark.isEmpty() || quality.isEmpty() || quality.get().faulty()) return false;
        if (!mark.get().smithId().equals(player.getUUID())) return false;
        return allowRename || !mark.get().signed();
    }

    /**
     * Writes the title and inscription (26.2: the custom_name and lore components). An empty title restores the item's
     * own name; an empty inscription clears the lore. The strings must already be sanitised (see {@link #sanitise}).
     */
    public static void sign(ItemStack stack, String title, List<String> inscription) {
        SmithingQuality quality = QualityData.get(stack).map(QualityData::quality).orElse(SmithingQuality.STANDARD);
        if (title.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_NAME);
        } else {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(title).withStyle(s -> s.withItalic(false).withColor(quality.color())));
        }
        if (inscription.isEmpty()) {
            stack.remove(DataComponents.LORE);
        } else {
            List<Component> lore = new ArrayList<>();
            for (String line : inscription) {
                lore.add(Component.literal(line).withStyle(s -> s.withItalic(true).withColor(ChatFormatting.GRAY)));
            }
            stack.set(DataComponents.LORE, new ItemLore(lore));
        }
        Nbt.update(stack, tag -> {
            CompoundTag root = tag.getCompoundOrEmpty(QualityData.ROOT);
            root.putBoolean(SIGNED, true);
            tag.put(QualityData.ROOT, root);
        });
    }

    /** Copies the mark and, when signed, the title and inscription from one stack to another (upgrades, dyeing). */
    public static void copy(ItemStack from, ItemStack to) {
        Optional<MakersMark> mark = get(from);
        if (mark.isEmpty()) return;
        Nbt.update(to, tag -> {
            CompoundTag root = tag.getCompoundOrEmpty(QualityData.ROOT);
            root.putString(SMITH_NAME, mark.get().smithName());
            Nbt.putUUID(root, SMITH_UUID, mark.get().smithId());
            root.putBoolean(SIGNED, mark.get().signed());
            tag.put(QualityData.ROOT, root);
        });
        if (!mark.get().signed()) return;
        if (from.has(DataComponents.CUSTOM_NAME)) to.set(DataComponents.CUSTOM_NAME, from.get(DataComponents.CUSTOM_NAME));
        if (from.has(DataComponents.LORE)) to.set(DataComponents.LORE, from.get(DataComponents.LORE));
    }

    /** The current title (empty when the item shows its own name) and inscription lines, for editing. */
    public static String title(ItemStack stack) {
        return stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "";
    }

    public static List<String> inscription(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return lines;
        for (Component c : lore.lines()) lines.add(c.getString());
        return lines;
    }

    /** Strips formatting codes and control characters, collapses whitespace and caps the length. */
    public static String sanitise(String text, int maxLength) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        boolean space = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' || Character.isISOControl(c)) continue;
            if (Character.isWhitespace(c)) {
                space = true;
                continue;
            }
            if (space && !sb.isEmpty()) sb.append(' ');
            space = false;
            sb.append(c);
            if (sb.length() >= maxLength) break;
        }
        return sb.toString();
    }
}
