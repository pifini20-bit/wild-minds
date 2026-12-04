package com.wildminds.liveengine.mixin.fabric;

import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.wildminds.liveengine.platform.fabric.FabricCommonBridge;

/**
 * Forge's AddPackFindersEvent (the engine's CommonEvents.PACK_SOURCES): the game's two pack repositories, the server's
 * data packs (made with vanilla's packs) and the client's resource packs (made with the client's), get the sources the
 * mods add for that kind of pack.
 */
@Mixin(PackRepository.class)
public abstract class PackRepositorySourcesMixin {
   @Shadow
   @Final
   @Mutable
   private Set<RepositorySource> sources;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void liveengine$sources(RepositorySource[] given, CallbackInfo ci) {
      PackType type = null;
      for (RepositorySource source : given) {
         if (source instanceof ServerPacksSource) {
            type = PackType.SERVER_DATA;
         } else if ("net.minecraft.client.resources.ClientPackSource".equals(source.getClass().getName())) {
            type = PackType.CLIENT_RESOURCES;
         }
      }
      if (type != null) {
         List<RepositorySource> added = FabricCommonBridge.packSources(type);
         if (!added.isEmpty()) {
            this.sources = ImmutableSet.<RepositorySource>builder().addAll(this.sources).addAll(added).build();
         }
      }
   }
}
