package com.wildminds.liveengine.genetics.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import com.wildminds.liveengine.genetics.GeneticsNBT;
import com.wildminds.liveengine.genetics.Genotype;
import com.wildminds.liveengine.genetics.PaletteDraws;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfig;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfigRegistry;
import com.wildminds.liveengine.platform.Logs;

public class GeneticsTextureCache {
   private static final Logger LOGGER = Logs.get("GeneticsCache");
   public static final GeneticsTextureCache INSTANCE = new GeneticsTextureCache();
   private static final int MAX_CACHE_SIZE = 64;
   private final GeneticsTextureCompositor compositor;
   private final Map<String, GeneticsTextureCache.CachedTexture> cache;
   private final Set<Identifier> validTextures = ConcurrentHashMap.newKeySet();
   private Identifier fallbackTexture;
   @Nullable
   private GeneticsTextureCache.CachedTexture arriving;

   private GeneticsTextureCache() {
      this.compositor = new GeneticsTextureCompositor();
      this.cache = new LinkedHashMap<String, GeneticsTextureCache.CachedTexture>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, GeneticsTextureCache.CachedTexture> eldest) {
            if (this.size() > 64) {
               CacheEviction.evictOldestFree(this, t -> t.isInUse() || t == GeneticsTextureCache.this.arriving, target -> {
                  target.closeAndRelease();
                  GeneticsTextureCache.this.validTextures.remove(target.getResourceLocation());
               });
            }

            return false;
         }
      };
   }

   public synchronized Identifier getOrCompose(Genotype genotype, String speciesId, @Nullable Identifier saddleOverlay, PaletteDraws paletteDraws) {
      if (genotype == null) {
         return this.getFallbackTexture();
      } else {
         String cacheKey = this.buildCacheKey(genotype, speciesId, saddleOverlay, paletteDraws);
         GeneticsTextureCache.CachedTexture cached = this.cache.get(cacheKey);
         if (cached != null) {
            return cached.getResourceLocation();
         } else {
            SpeciesGeneticsConfig config = SpeciesGeneticsConfigRegistry.getConfig(speciesId);
            NativeImage composited = this.compositor.compose(genotype, config, speciesId, saddleOverlay, paletteDraws);
            if (composited == null) {
               LOGGER.warn("Composition failed for {}, using fallback", speciesId);
               return this.getFallbackTexture();
            } else {
               TextureManager textureManager = Minecraft.getInstance().getTextureManager();
               DynamicTexture dynamicTexture = new DynamicTexture(() -> "liveengine", composited);
               Identifier resourceLocation = net.minecraft.resources.Identifier.fromNamespaceAndPath("liveengine", ("genetics/" + cacheKey).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_"));
               textureManager.register(resourceLocation, dynamicTexture);
               this.store(cacheKey, new GeneticsTextureCache.CachedTexture(dynamicTexture, resourceLocation));
               LOGGER.debug("Composed and cached texture: {} ({} total in cache)", cacheKey, this.cache.size());
               return resourceLocation;
            }
         }
      }
   }

   public synchronized Identifier getOrComposeNametagSkin(Identifier baseTexture, @Nullable Identifier saddleOverlay) {
      if (saddleOverlay == null) {
         return baseTexture;
      } else {
         String cacheKey = "nametag_"
            + baseTexture.toString().replace(":", "_").replace("/", "_")
            + "_saddle_"
            + saddleOverlay.toString().replace(":", "_").replace("/", "_");
         GeneticsTextureCache.CachedTexture cached = this.cache.get(cacheKey);
         if (cached != null) {
            return cached.getResourceLocation();
         } else {
            NativeImage composited = this.compositor.composeSimpleOverlay(baseTexture, saddleOverlay);
            if (composited == null) {
               LOGGER.warn("Nametag composition failed, using base texture: {}", baseTexture);
               return baseTexture;
            } else {
               TextureManager textureManager = Minecraft.getInstance().getTextureManager();
               DynamicTexture dynamicTexture = new DynamicTexture(() -> "liveengine", composited);
               Identifier resourceLocation = net.minecraft.resources.Identifier.fromNamespaceAndPath("liveengine", ("genetics/" + cacheKey).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_"));
               textureManager.register(resourceLocation, dynamicTexture);
               this.store(cacheKey, new GeneticsTextureCache.CachedTexture(dynamicTexture, resourceLocation));
               LOGGER.debug("Composed and cached nametag texture: {} ({} total in cache)", cacheKey, this.cache.size());
               return resourceLocation;
            }
         }
      }
   }

   private void store(String cacheKey, GeneticsTextureCache.CachedTexture entry) {
      this.validTextures.add(entry.getResourceLocation());
      this.arriving = entry;

      try {
         this.cache.put(cacheKey, entry);
      } finally {
         this.arriving = null;
      }
   }

   public synchronized void addRef(String cacheKey) {
      GeneticsTextureCache.CachedTexture cached = this.cache.get(cacheKey);
      if (cached != null) {
         cached.addRef();
      }
   }

   public synchronized void releaseRef(String cacheKey) {
      GeneticsTextureCache.CachedTexture cached = this.cache.get(cacheKey);
      if (cached != null) {
         cached.release();
      }
   }

   public boolean isStillValid(Identifier resourceLocation) {
      return this.validTextures.contains(resourceLocation);
   }

   public String buildCacheKey(Genotype genotype, String speciesId, @Nullable Identifier saddleOverlay, PaletteDraws paletteDraws) {
      String cacheKey = GeneticsNBT.generateCacheKey(genotype, speciesId, paletteDraws);
      if (saddleOverlay != null) {
         cacheKey = cacheKey + "_" + saddleOverlay.toString().replace(":", "_").replace("/", "_");
      }

      return cacheKey;
   }

   public String buildNametagCacheKey(Identifier baseTexture, @Nullable Identifier saddleOverlay) {
      return saddleOverlay == null
         ? null
         : "nametag_" + baseTexture.toString().replace(":", "_").replace("/", "_") + "_saddle_" + saddleOverlay.toString().replace(":", "_").replace("/", "_");
   }

   public Identifier getFallbackTexture() {
      if (this.fallbackTexture == null) {
         this.fallbackTexture = Identifier.fromNamespaceAndPath("liveengine", "textures/entity/genetics/fallback.png");
      }

      return this.fallbackTexture;
   }

   public synchronized void evict(String cacheKey) {
      GeneticsTextureCache.CachedTexture removed = this.cache.remove(cacheKey);
      if (removed != null) {
         removed.closeAndRelease();
         this.validTextures.remove(removed.getResourceLocation());
         LOGGER.debug("Force-evicted texture: {}", cacheKey);
      }
   }

   public synchronized void evict(Genotype genotype, String speciesId, PaletteDraws paletteDraws) {
      if (genotype != null) {
         String cacheKey = GeneticsNBT.generateCacheKey(genotype, speciesId, paletteDraws);
         this.evict(cacheKey);
      }
   }

   public synchronized void clear() {
      for (GeneticsTextureCache.CachedTexture cached : this.cache.values()) {
         cached.closeAndRelease();
      }

      this.cache.clear();
      this.validTextures.clear();
      LOGGER.debug("Cleared genetics texture cache");
   }

   public int getCacheSize() {
      return this.cache.size();
   }

   private static class CachedTexture {
      private final DynamicTexture texture;
      private final Identifier resourceLocation;
      private int refCount;

      public CachedTexture(DynamicTexture texture, Identifier resourceLocation) {
         this.texture = texture;
         this.resourceLocation = resourceLocation;
         this.refCount = 0;
      }

      public Identifier getResourceLocation() {
         return this.resourceLocation;
      }

      public void addRef() {
         this.refCount++;
      }

      public int release() {
         if (this.refCount > 0) {
            this.refCount--;
         }

         return this.refCount;
      }

      public int getRefCount() {
         return this.refCount;
      }

      public boolean isInUse() {
         return this.refCount > 0;
      }

      public void closeAndRelease() {
         this.texture.close();
         Minecraft.getInstance().getTextureManager().release(this.resourceLocation);
      }
   }
}
