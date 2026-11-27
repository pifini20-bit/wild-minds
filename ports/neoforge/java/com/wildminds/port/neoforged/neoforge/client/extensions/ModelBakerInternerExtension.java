/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.client.extensions;

import com.wildminds.port.neoforged.neoforge.client.model.quad.BakedColors;
import com.wildminds.port.neoforged.neoforge.client.model.quad.BakedNormals;

public interface ModelBakerInternerExtension {
    default BakedNormals normals(BakedNormals normals) {
        return normals;
    }

    default BakedColors colors(BakedColors colors) {
        return colors;
    }
}
