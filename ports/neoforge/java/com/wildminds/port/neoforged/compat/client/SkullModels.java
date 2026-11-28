package com.wildminds.port.neoforged.compat.client;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.world.level.block.SkullBlock;

/** The skull models mods register through NeoForge's {@code EntityRenderersEvent.CreateSkullModels} (Tinkers' heads). */
public final class SkullModels {
    public static final Map<SkullBlock.Type, Function<EntityModelSet, SkullModelBase>> MODELS = new HashMap<>();

    private SkullModels() {}
}
