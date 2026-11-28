package com.wildminds.liveengine.platform.forge;

import java.nio.file.Path;
import com.wildminds.port.forge.api.distmarker.Dist;
import com.wildminds.port.forge.fml.loading.FMLEnvironment;
import com.wildminds.port.forge.fml.loading.FMLPaths;
import com.wildminds.liveengine.platform.Platform;

final class ForgePlatform implements Platform {
   @Override
   public boolean isClient() {
      return FMLEnvironment.dist == Dist.CLIENT;
   }

   @Override
   public boolean isProduction() {
      return FMLEnvironment.production;
   }

   @Override
   public Path configDir() {
      return FMLPaths.CONFIGDIR.get();
   }

   @Override
   public Path gameDir() {
      return FMLPaths.GAMEDIR.get();
   }
}
