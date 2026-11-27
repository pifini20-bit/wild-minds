/*
 * Copyright (c) NeoForged and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.client;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** The parts of NeoForge's ClientHooks the shim uses; entity model layers go through Fabric's registry. */
public final class ClientHooks {
    public static void registerLayerDefinition(ModelLayerLocation layerLocation, Supplier<LayerDefinition> supplier) {
        ModelLayerRegistry.registerModelLayer(layerLocation, supplier::get);
    }

    public static void copyModelProperties(HumanoidModel<?> original, HumanoidModel<?> replacement) {
        copyModelPartProperties(original.head, replacement.head);
        copyModelPartProperties(original.hat, replacement.hat);
        copyModelPartProperties(original.body, replacement.body);
        copyModelPartProperties(original.rightArm, replacement.rightArm);
        copyModelPartProperties(original.leftArm, replacement.leftArm);
        copyModelPartProperties(original.rightLeg, replacement.rightLeg);
        copyModelPartProperties(original.leftLeg, replacement.leftLeg);
    }

    private static void copyModelPartProperties(ModelPart original, ModelPart replacement) {
        replacement.visible = original.visible;
        replacement.x = original.x;
        replacement.y = original.y;
        replacement.z = original.z;
        replacement.xRot = original.xRot;
        replacement.yRot = original.yRot;
        replacement.zRot = original.zRot;
        replacement.xScale = original.xScale;
        replacement.yScale = original.yScale;
        replacement.zScale = original.zScale;
    }

    private ClientHooks() {}
}
