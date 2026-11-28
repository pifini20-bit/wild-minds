package com.wildminds.port.neoforged.neoforge.resource;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.wildminds.port.neoforged.neoforge.common.conditions.ConditionalOps;
import com.wildminds.port.neoforged.neoforge.common.conditions.ICondition;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;

/**
 * NeoForge makes vanilla's SimplePreparableReloadListener extend {@link ContextAwareReloadListener}; a superclass can't
 * be injected on Fabric, so this interface (injected into SimplePreparableReloadListener) carries the same methods, with
 * each listener's context kept in a weak map that {@code ReloadableServerResourcesMixin} fills on every reload.
 */
public interface ContextAwareListenerExtension {
    record Context(ICondition.IContext condition, HolderLookup.Provider registries) {}

    Map<Object, Context> CONTEXTS = Collections.synchronizedMap(new WeakHashMap<>());

    default void injectContext(ICondition.IContext context, HolderLookup.Provider registryLookup) {
        CONTEXTS.put(this, new Context(context, registryLookup));
    }

    default ICondition.IContext getContext() {
        Context c = CONTEXTS.get(this);
        return c == null ? ICondition.IContext.EMPTY : c.condition();
    }

    default HolderLookup.Provider getRegistryLookup() {
        Context c = CONTEXTS.get(this);
        return c == null ? RegistryAccess.EMPTY : c.registries();
    }

    default ConditionalOps<JsonElement> makeConditionalOps() {
        return new ConditionalOps<>(getRegistryLookup().createSerializationContext(JsonOps.INSTANCE), getContext());
    }

    default ConditionalOps<JsonElement> makeConditionalOps(DynamicOps<JsonElement> ops) {
        if (ops instanceof ConditionalOps<JsonElement> conditionalOps) return conditionalOps;
        if (ops instanceof RegistryOps<JsonElement> registryOps) return new ConditionalOps<>(registryOps, getContext());
        return makeConditionalOps();
    }
}
