package com.wildminds.liveengine.body.anim.data;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.anim.core.rig.Bone;
import com.wildminds.liveengine.attack.runtime.MuzzleAnchor;
import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.render.BonePalettes;

public class PerEntityHeadMatrixExtractor {
   private static final Map<Integer, PerEntityHeadMatrixExtractor.HeadPositionData> headPositionCache = new ConcurrentHashMap<>();
   private static long lastCleanupTime = 0L;
   private static final long CLEANUP_INTERVAL = 200L;
   private static final long MAX_CACHE_AGE = 100L;

   public static void extractAndStore(FaunaBase body, Bone headBone, @Nullable Bone secondHeadBone) {
      long currentTime = body.level().getGameTime();
      Vec3 primaryHeadPos = extractBoneWorldPosition(body, headBone);
      if (primaryHeadPos != null) {
         Vec3 secondaryHeadPos = secondHeadBone == null ? null : extractBoneWorldPosition(body, secondHeadBone);
         PerEntityHeadMatrixExtractor.HeadPositionData previous = headPositionCache.get(body.getId());
         Vec3 carriedMouth = previous != null && previous.isValid(currentTime) ? previous.mouthOffset : null;
         Vec3 at = body.position();
         PerEntityHeadMatrixExtractor.HeadPositionData data = new PerEntityHeadMatrixExtractor.HeadPositionData(
            body.getId(), primaryHeadPos.subtract(at), secondaryHeadPos == null ? null : secondaryHeadPos.subtract(at), carriedMouth, false, currentTime
         );
         headPositionCache.put(body.getId(), data);
         performCacheCleanupIfNeeded(currentTime);
      }
   }

   public static void storeMouthPosition(FaunaBase body, Vec3 mouthPosition, boolean exact, long currentTime) {
      PerEntityHeadMatrixExtractor.HeadPositionData existing = headPositionCache.get(body.getId());
      if (existing != null) {
         boolean sameFrame = existing.extractionTime == currentTime;
         if (!sameFrame || existing.mouthOffset == null || existing.mouthExact || exact) {
            if (!sameFrame || !existing.mouthExact || exact) {
               headPositionCache.put(
                  body.getId(),
                  new PerEntityHeadMatrixExtractor.HeadPositionData(
                     body.getId(),
                     existing.primaryHeadOffset,
                     existing.secondaryHeadOffset,
                     mouthPosition.subtract(body.position()),
                     exact,
                     existing.extractionTime
                  )
               );
            }
         }
      }
   }

   @Nullable
   public static PerEntityHeadMatrixExtractor.HeadPositionData getHeadPositionData(int entityId, long currentTime) {
      PerEntityHeadMatrixExtractor.HeadPositionData data = headPositionCache.get(entityId);
      if (data == null) {
         return null;
      } else if (!data.isValid(currentTime)) {
         headPositionCache.remove(entityId);
         return null;
      } else {
         return data;
      }
   }

   @Nullable
   public static Vec3 resolveHeadPosition(FaunaBase body) {
      PerEntityHeadMatrixExtractor.HeadPositionData data = drawn(body);
      if (data != null && data.primaryHeadOffset != null) {
         return data.head(body);
      } else {
         List<FaunaPartEntity> heads = body.headParts();
         return heads.isEmpty() ? null : heads.get(0).centre();
      }
   }

   @Nullable
   public static Vec3 mouthPositionOrNull(FaunaBase body) {
      PerEntityHeadMatrixExtractor.HeadPositionData data = drawn(body);
      return data != null && data.mouthOffset != null ? data.mouth(body) : body.trackedMouth();
   }

   @Nullable
   private static PerEntityHeadMatrixExtractor.HeadPositionData drawn(FaunaBase body) {
      return body.level().isClientSide() ? getHeadPositionData(body.getId(), body.level().getGameTime()) : null;
   }

   public static Vec3 resolveMouthPosition(FaunaBase body) {
      Vec3 resolved = MuzzleAnchor.resolve(() -> mouthPositionOrNull(body), () -> resolveHeadPosition(body), body::getEyePosition);
      return resolved != null ? resolved : body.getEyePosition();
   }

   public static String mouthSource(FaunaBase body) {
      return MuzzleAnchor.source(mouthPositionOrNull(body), resolveHeadPosition(body));
   }

   @Nullable
   public static Vec3 extractBoneWorldPosition(FaunaBase body, Bone bone) {
      return bone == null ? null : BonePalettes.worldPosition(body.getId(), bone.getName(), body.position());
   }

   private static void performCacheCleanupIfNeeded(long currentTime) {
      if (currentTime - lastCleanupTime >= 200L) {
         lastCleanupTime = currentTime;

         for (Entry<Integer, PerEntityHeadMatrixExtractor.HeadPositionData> entry : headPositionCache.entrySet()) {
            if (currentTime - entry.getValue().extractionTime > 100L) {
               headPositionCache.remove(entry.getKey());
            }
         }
      }
   }

   public static void clearCache() {
      headPositionCache.clear();
   }

   public static int getCacheSize() {
      return headPositionCache.size();
   }

   public static boolean hasDataFor(int entityId) {
      return headPositionCache.containsKey(entityId);
   }

   public static class HeadPositionData {
      public final int entityId;
      public final Vec3 primaryHeadOffset;
      public final Vec3 secondaryHeadOffset;
      public final Vec3 mouthOffset;
      public final boolean mouthExact;
      public final long extractionTime;

      public HeadPositionData(int entityId, Vec3 primaryHeadOffset, Vec3 secondaryHeadOffset, Vec3 mouthOffset, boolean mouthExact, long extractionTime) {
         this.entityId = entityId;
         this.primaryHeadOffset = primaryHeadOffset;
         this.secondaryHeadOffset = secondaryHeadOffset;
         this.mouthOffset = mouthOffset;
         this.mouthExact = mouthExact;
         this.extractionTime = extractionTime;
      }

      @Nullable
      public Vec3 mouth(Entity body) {
         return this.mouthOffset == null ? null : body.position().add(this.mouthOffset);
      }

      @Nullable
      public Vec3 head(Entity body) {
         return this.primaryHeadOffset == null ? null : body.position().add(this.primaryHeadOffset);
      }

      public boolean isValid(long currentTime) {
         return currentTime - this.extractionTime < 10L;
      }
   }
}
