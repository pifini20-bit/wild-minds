package com.wildminds.port.neoforged.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.DynamicOps;
import com.wildminds.port.neoforged.neoforge.common.conditions.ConditionContext;
import com.wildminds.port.neoforged.neoforge.common.conditions.ConditionalOps;
import com.wildminds.port.neoforged.neoforge.common.conditions.ICondition;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.StrictJsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NeoForge's data conditions ({@code "neoforge:conditions"}) for JSON data loaded through vanilla's
 * SimpleJsonResourceReloadListener#scanDirectory (recipes, Mantle's and Tinkers' data, and others): files whose
 * conditions are not met are left out before vanilla parses them, as NeoForge's patch does.
 */
@Mixin(SimpleJsonResourceReloadListener.class)
public abstract class SimpleJsonResourceReloadListenerMixin {
    @Unique private static int neoport$reported;
    @Unique private static final Logger NEOPORT_LOGGER = LoggerFactory.getLogger("NeoForgePort");

    @org.spongepowered.asm.mixin.injection.Inject(method = "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V", at = @At("HEAD"))
    private static void neoport$setLoadingOps(ResourceManager manager, FileToIdConverter lister, DynamicOps<JsonElement> ops, com.mojang.serialization.Codec<?> codec, Map<Identifier, ?> result, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.wildminds.port.neoforged.compat.LoadingOps.set(ops);
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V", at = @At("RETURN"))
    private static void neoport$clearLoadingOps(ResourceManager manager, FileToIdConverter lister, DynamicOps<JsonElement> ops, com.mojang.serialization.Codec<?> codec, Map<Identifier, ?> result, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        com.wildminds.port.neoforged.compat.LoadingOps.set(null);
    }

    @WrapOperation(method = "scanDirectory(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/FileToIdConverter;Lcom/mojang/serialization/DynamicOps;Lcom/mojang/serialization/Codec;Ljava/util/Map;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/FileToIdConverter;listMatchingResources(Lnet/minecraft/server/packs/resources/ResourceManager;)Ljava/util/Map;"))
    private static Map<Identifier, Resource> neoport$filterConditions(FileToIdConverter lister, ResourceManager manager, Operation<Map<Identifier, Resource>> original,
                                                                      @Local(argsOnly = true) DynamicOps<JsonElement> ops) {
        Map<Identifier, Resource> resources = original.call(lister, manager);
        DynamicOps<JsonElement> conditionalOps = ops instanceof ConditionalOps<JsonElement> c ? c
                : ops instanceof RegistryOps<JsonElement> registryOps ? new ConditionalOps<>(registryOps, ConditionContext.current) : null;
        if (conditionalOps == null) return resources;
        Map<Identifier, Resource> kept = new LinkedHashMap<>();
        int skipped = 0;
        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = StrictJsonParser.parse(reader);
                if (json instanceof JsonObject object && object.has(ConditionalOps.DEFAULT_CONDITIONS_KEY) && !ICondition.conditionsMatched(conditionalOps, json)) {
                    skipped++;
                    continue;
                }
            } catch (Exception e) {
                // let vanilla read it and report the problem
                if (neoport$reported++ < 5) NEOPORT_LOGGER.warn("Could not check the conditions of {}", entry.getKey(), e);
            }
            kept.put(entry.getKey(), entry.getValue());
        }
        if (skipped > 0) NEOPORT_LOGGER.debug("Skipped {} data files whose conditions were not met", skipped);
        return kept;
    }
}
