package com.wildminds.liveengine.platform.fabric;

import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import com.wildminds.liveengine.platform.Platform;

final class FabricPlatform implements Platform {
   @Override
   public boolean isClient() {
      return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
   }

   @Override
   public boolean isProduction() {
      return !FabricLoader.getInstance().isDevelopmentEnvironment();
   }

   @Override
   public Path configDir() {
      return FabricLoader.getInstance().getConfigDir();
   }

   @Override
   public Path gameDir() {
      return FabricLoader.getInstance().getGameDir();
   }
}
