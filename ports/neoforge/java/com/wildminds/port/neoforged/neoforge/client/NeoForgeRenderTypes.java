/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.client;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * NeoForge's extra render types, reduced to the two the ported mods use. NeoForge draws these unlit with its own
 * pipelines; 26.2 pipelines are built differently, so these are vanilla's item render types for now (to do: an unlit
 * pipeline, for glowing fluids in containers).
 */
public final class NeoForgeRenderTypes {
    public static RenderType getItemCutoutUnlit(Identifier texture) {
        return RenderTypes.itemCutout(texture);
    }

    public static RenderType getItemTranslucentUnlit(Identifier texture) {
        return RenderTypes.itemTranslucent(texture);
    }

    private NeoForgeRenderTypes() {}
}
