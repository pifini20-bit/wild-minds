package com.wildminds.liveengine.platform.forge;

import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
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
