package com.wildminds.port.neoforged.neoforge.client.extensions;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/** NeoForge's AbstractContainerScreen getters (injected into it). */
public interface ContainerScreenExtension {
    private AbstractContainerScreen<?> self() {
        return (AbstractContainerScreen<?>) this;
    }

    default int getGuiLeft() {
        return self().leftPos;
    }

    default int getGuiTop() {
        return self().topPos;
    }

    default int getLeftPos() {
        return self().leftPos;
    }

    default int getTopPos() {
        return self().topPos;
    }

    default int getImageWidth() {
        return self().imageWidth;
    }

    default int getImageHeight() {
        return self().imageHeight;
    }

    default int getXSize() {
        return self().imageWidth;
    }

    default int getYSize() {
        return self().imageHeight;
    }
}
