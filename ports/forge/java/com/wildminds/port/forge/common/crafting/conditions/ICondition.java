package com.wildminds.port.forge.common.crafting.conditions;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

/** Forge's ICondition: a load condition of a data file. */
public interface ICondition {
    Identifier getID();

    boolean test(IContext context);

    interface IContext {
        IContext EMPTY = new IContext() {
            @Override
            public <T> Map<Identifier, Collection<Holder<T>>> getAllTags(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> registry) {
                return Collections.emptyMap();
            }
        };

        /** Tags are not loaded yet: conditions that need them pass. */
        IContext TAGS_INVALID = EMPTY;

        default <T> Collection<Holder<T>> getTag(TagKey<T> key) {
            return getAllTags(key.registry()).getOrDefault(key.location(), Collections.emptySet());
        }

        <T> Map<Identifier, Collection<Holder<T>>> getAllTags(net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> registry);
    }
}
