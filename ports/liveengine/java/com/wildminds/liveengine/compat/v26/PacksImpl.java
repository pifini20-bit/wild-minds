package com.wildminds.liveengine.compat.v26;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.server.packs.repository.Pack.ResourcesSupplier;
import net.minecraft.world.level.validation.DirectoryValidator;

public final class PacksImpl {
   private PacksImpl() {
   }

   public static ResourcesSupplier fixed(Supplier<PackResources> open) {
      return new ResourcesSupplier() {
         @Override
         public PackResources openPrimary(PackLocationInfo location) {
            return open.get();
         }

         @Override
         public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
            return open.get();
         }
      };
   }

   @Nullable
   public static Pack create(String id, Component title, boolean required, ResourcesSupplier resources, PackType type, Position position, PackSource source) {
      // a built-in pack of the engine's own: its metadata is known, not read from a pack.mcmeta
      return new Pack(new PackLocationInfo(id, title, source, Optional.empty()), resources,
         new Pack.Metadata(title, net.minecraft.server.packs.repository.PackCompatibility.COMPATIBLE, net.minecraft.world.flag.FeatureFlagSet.of(), java.util.List.of()),
         new PackSelectionConfig(required, position, false));
   }

   public static void discover(Path folder, BiConsumer<Path, ResourcesSupplier> found) throws IOException {
      FolderRepositorySource.discoverPacks(folder, new DirectoryValidator(path -> true), found);
   }
}
