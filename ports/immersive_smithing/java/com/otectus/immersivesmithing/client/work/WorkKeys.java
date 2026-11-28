package com.otectus.immersivesmithing.client.work;

import java.util.List;
import com.otectus.immersivesmithing.ImmersiveSmithing;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Remappable station controls. Primary and secondary actions are the player's own attack and use bindings; these add the
 * focus key, keyboard part selection, turning the piece over and the heavy-blow modifier. Prompts always show the
 * player's actual bindings ({@link #name}).
 */
public final class WorkKeys {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(ImmersiveSmithing.id("keys"));

    public static final KeyMapping FOCUS = new KeyMapping("key.immersive_smithing.focus", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping NEXT = new KeyMapping("key.immersive_smithing.next_part", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT, CATEGORY);
    public static final KeyMapping PREVIOUS = new KeyMapping("key.immersive_smithing.previous_part", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT, CATEGORY);
    public static final KeyMapping ACT = new KeyMapping("key.immersive_smithing.act", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_SPACE, CATEGORY);
    public static final KeyMapping FLIP = new KeyMapping("key.immersive_smithing.flip", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping HEAVY = new KeyMapping("key.immersive_smithing.heavy", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, CATEGORY);
    public static final KeyMapping CAMERA = new KeyMapping("key.immersive_smithing.camera_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);

    public static void register() {
        for (KeyMapping k : List.of(FOCUS, NEXT, PREVIOUS, ACT, FLIP, HEAVY, CAMERA)) {
            net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(k);
        }
    }

    /** Whether a key mapping is physically held right now (works inside screens, where mappings do not update). */
    public static boolean held(KeyMapping mapping) {
        if (mapping.isUnbound()) return false;
        InputConstants.Key key = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(mapping);
        var window = Minecraft.getInstance().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE) return GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
        return key.getValue() > 0 && InputConstants.isKeyDown(window, key.getValue());
    }

    /** The binding's key name, for prompts. */
    public static Component name(KeyMapping mapping) {
        return mapping.getTranslatedKeyMessage();
    }

    private WorkKeys() {}
}
