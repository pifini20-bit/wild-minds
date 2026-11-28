package com.wildminds.port.neoforged.neoforge.client.extensions;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** NeoForge's TextureAtlasSprite#getPixelRGBA (injected into it): a pixel of one animation frame. */
public interface TextureAtlasSpriteExtension {
    default int getPixelRGBA(int frameIndex, int x, int y) {
        SpriteContents contents = ((TextureAtlasSprite) this).contents();
        if (contents.animatedTexture != null) {
            x += contents.animatedTexture.getFrameX(frameIndex) * contents.width();
            y += contents.animatedTexture.getFrameY(frameIndex) * contents.height();
        }
        return contents.originalImage.getPixel(x, y);
    }
}
