package com.otectus.immersivesmithing.port.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** 1.20.1's sprite coordinates, which took 0..16 (26.2 takes 0..1). */
public final class LegacySprites {
    public static float u(TextureAtlasSprite sprite, double u16) {
        return sprite.getU((float) (u16 / 16.0));
    }

    public static float v(TextureAtlasSprite sprite, double v16) {
        return sprite.getV((float) (v16 / 16.0));
    }

    private LegacySprites() {}
}
