package com.wildminds.port.neoforged.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.neoforge.common.conditions.ConditionContext;
import com.wildminds.port.neoforged.neoforge.common.conditions.ICondition;
import com.wildminds.port.neoforged.neoforge.common.extensions.ReloadableServerResourcesExtension;
import com.wildminds.port.neoforged.neoforge.event.EventHooks;
import com.wildminds.port.neoforged.neoforge.event.TagsUpdatedEvent;
import com.wildminds.port.neoforged.neoforge.resource.ContextAwareReloadListener;
import com.wildminds.port.neoforged.neoforge.resource.ListenerKey;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge's patch on ReloadableServerResources: keeps the reload's registries and condition context, and replaces the
 * vanilla listener list with the one AddServerReloadListenersEvent builds (handing context-aware listeners the context).
 */
@Mixin(ReloadableServerResources.class)
public abstract class ReloadableServerResourcesMixin implements ReloadableServerResourcesExtension {
    @Shadow @Final private List<Registry.PendingTags<?>> postponedTags;

    @Unique private RegistryAccess neoport$registryAccess;
    @Unique private HolderLookup.Provider neoport$loadingContext;
    @Unique private ConditionContext neoport$context;
    @Unique private final Map<ListenerKey<?>, PreparableReloadListener> neoport$retainedListeners = new IdentityHashMap<>();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void neoport$storeContext(LayeredRegistryAccess<RegistryLayer> fullLayers, HolderLookup.Provider loadingContext, FeatureFlagSet enabledFeatures,
                                      Commands.CommandSelection commandSelection, List<Registry.PendingTags<?>> postponedTags, PermissionSet permissions,
                                      List<DataComponentInitializers.PendingComponents<?>> newComponents, CallbackInfo ci) {
        this.neoport$registryAccess = fullLayers.compositeAccess();
        this.neoport$loadingContext = loadingContext;
        this.neoport$context = new ConditionContext(this.postponedTags, this.neoport$registryAccess, enabledFeatures);
        ConditionContext.current = this.neoport$context;
    }

    @WrapOperation(method = "lambda$loadResources$2", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/ReloadableServerResources;listeners()Ljava/util/List;"))
    private static List<PreparableReloadListener> neoport$postReloadEvent(ReloadableServerResources result, Operation<List<PreparableReloadListener>> original) {
        ReloadableServerResourcesMixin self = (ReloadableServerResourcesMixin) (Object) result;
        List<PreparableReloadListener> listeners = EventHooks.onResourceReload(result, self.neoport$registryAccess, self.neoport$retainedListeners);
        for (PreparableReloadListener listener : listeners) {
            if (listener instanceof ContextAwareReloadListener aware) aware.injectContext(self.neoport$context, self.neoport$loadingContext);
            else if (listener instanceof com.wildminds.port.neoforged.neoforge.resource.ContextAwareListenerExtension aware) aware.injectContext(self.neoport$context, self.neoport$loadingContext);
        }
        return listeners;
    }

    @Inject(method = "updateComponentsAndStaticRegistryTags", at = @At("TAIL"))
    private void neoport$tagsUpdated(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new TagsUpdatedEvent.ServerDataLoad((ReloadableServerResources) (Object) this, this.neoport$registryAccess));
    }

    @Override
    public ICondition.IContext getConditionContext() {
        return neoport$context;
    }

    @Override
    public HolderLookup.Provider getRegistryLookup() {
        return neoport$loadingContext;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends PreparableReloadListener> T getListener(ListenerKey<T> key) {
        PreparableReloadListener listener = neoport$retainedListeners.get(key);
        if (listener == null) throw new IllegalArgumentException("No listener registered for key " + key);
        return (T) listener;
    }
}
