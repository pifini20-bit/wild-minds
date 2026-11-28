package com.wildminds.liveengine.client;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import com.wildminds.liveengine.body.BodyPlans;
import com.wildminds.liveengine.body.SpeciesAssets;
import com.wildminds.liveengine.body.anim.binding.AnimationBindingLoader;
import com.wildminds.liveengine.genetics.client.GeneticsTextureCache;
import com.wildminds.liveengine.genetics.client.PaletteRecolorer;
import com.wildminds.liveengine.render.FaunaRenderer;

public class FaunaResourceReloadListener implements ResourceManagerReloadListener {
   public void onResourceManagerReload(ResourceManager resourceManager) {
      PaletteRecolorer.clearCache();
      FaunaRenderer.clearAllCaches();
      GeneticsTextureCache.INSTANCE.clear();
      AnimationBindingLoader.invalidate();
      BodyPlans.invalidate();
      SpeciesAssets.invalidate();
   }
}
