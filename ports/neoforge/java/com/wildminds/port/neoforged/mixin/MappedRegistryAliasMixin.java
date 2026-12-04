package com.wildminds.port.neoforged.mixin;

import com.wildminds.port.neoforged.neoforge.registries.IRegistryExtension;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * NeoForge's registry aliases (MappedRegistry patch): a name added with addAlias stands for another, so what was saved
 * under an old name (a renamed entity or item) is read as the new one. Lookups by name or key follow the aliases.
 */
@Mixin(MappedRegistry.class)
public abstract class MappedRegistryAliasMixin<T> implements IRegistryExtension<T> {
    @Unique
    private final Map<Identifier, Identifier> neoport$aliases = new HashMap<>();

    @Override
    public void addAlias(Identifier from, Identifier to) {
        if (from.equals(to)) {
            throw new IllegalArgumentException("An alias must name something else: " + from);
        }
        this.neoport$aliases.put(from, to);
    }

    @Override
    public Identifier resolve(Identifier name) {
        if (this.neoport$aliases.isEmpty()) {
            return name;
        }
        Identifier now = name;
        Set<Identifier> seen = new HashSet<>();
        for (Identifier next; (next = this.neoport$aliases.get(now)) != null; now = next) {
            if (!seen.add(now)) {
                throw new IllegalStateException("Registry aliases loop at " + now);
            }
        }
        return now;
    }

    @Override
    @SuppressWarnings("unchecked")
    public ResourceKey<T> resolve(ResourceKey<T> key) {
        if (this.neoport$aliases.isEmpty()) {
            return key;
        }
        Identifier now = this.resolve(key.identifier());
        return now == key.identifier() ? key : ResourceKey.create((ResourceKey<? extends net.minecraft.core.Registry<T>>) key.registryKey(), now);
    }

    @ModifyVariable(method = {"getValue(Lnet/minecraft/resources/Identifier;)Ljava/lang/Object;",
            "get(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;",
            "containsKey(Lnet/minecraft/resources/Identifier;)Z"}, at = @At("HEAD"), argsOnly = true)
    private Identifier neoport$aliasName(Identifier name) {
        return name == null ? null : this.resolve(name);
    }

    @ModifyVariable(method = {"getValue(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;",
            "get(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;",
            "containsKey(Lnet/minecraft/resources/ResourceKey;)Z"}, at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> neoport$aliasKey(ResourceKey<T> key) {
        return key == null ? null : this.resolve(key);
    }
}
