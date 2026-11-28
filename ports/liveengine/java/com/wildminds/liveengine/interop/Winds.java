package com.wildminds.liveengine.interop;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.config.WindSettings;

public final class Winds {
   private static final double AIR_SPEED = 0.12;
   private static boolean serverLooked;
   private static MethodHandle serverAt;
   private static MethodHandle snapshotX;
   private static MethodHandle snapshotZ;
   private static MethodHandle snapshotStrength;
   private static boolean clientLooked;
   private static MethodHandle clientReady;
   private static MethodHandle clientX;
   private static MethodHandle clientZ;
   private static MethodHandle clientStrength;
   private static Boolean present;

   private Winds() {
   }

   public static boolean present() {
      Boolean known = present;
      if (known == null) {
         try {
            Class.forName("com.macatmovie.livingwind.api.WindApi", false, Winds.class.getClassLoader());
            known = true;
         } catch (LinkageError | ClassNotFoundException var2) {
            known = false;
         }

         present = known;
      }

      return known;
   }

   public static Vec3 at(Level level, double x, double y, double z) {
      Vec3 raw = rawAt(level, x, y, z);
      return raw == Vec3.ZERO ? raw : raw.scale(WindSettings.share(raw.horizontalDistance()));
   }

   private static Vec3 rawAt(Level level, double x, double y, double z) {
      if (level == null) {
         return Vec3.ZERO;
      } else {
         try {
            if (level.isClientSide()) {
               if (!clientLooked) {
                  lookClient();
               }

               return clientX != null && (boolean)clientReady.invoke()
                  ? new Vec3((float)clientX.invoke((double)x, (double)y, (double)z), 0.0, (float)clientZ.invoke((double)x, (double)y, (double)z))
                  : Vec3.ZERO;
            } else if (level instanceof ServerLevel server) {
               if (!serverLooked) {
                  lookServer();
               }

               if (serverAt == null) {
                  return Vec3.ZERO;
               } else {
                  Object wind = (Object)serverAt.invoke((ServerLevel)server, (BlockPos)BlockPos.containing(x, y, z));
                  return new Vec3((float)snapshotX.invoke((Object)wind), 0.0, (float)snapshotZ.invoke((Object)wind));
               }
            } else {
               return Vec3.ZERO;
            }
         } catch (Throwable var9) {
            off(level.isClientSide());
            return Vec3.ZERO;
         }
      }
   }

   public static Vec3 air(Level level, double x, double y, double z) {
      return at(level, x, y, z).scale(0.12);
   }

   public static float strength(Level level, double x, double y, double z) {
      float raw = rawStrength(level, x, y, z);
      return raw > 0.0F ? (float)(raw * WindSettings.share(raw)) : 0.0F;
   }

   public static float rawStrength(Level level, double x, double y, double z) {
      if (level == null) {
         return 0.0F;
      } else {
         try {
            if (level.isClientSide()) {
               if (!clientLooked) {
                  lookClient();
               }

               return clientStrength != null && (boolean)clientReady.invoke() ? (float)clientStrength.invoke((double)x, (double)y, (double)z) : 0.0F;
            } else if (level instanceof ServerLevel server) {
               if (!serverLooked) {
                  lookServer();
               }

               return serverAt == null
                  ? 0.0F
                  : (float)snapshotStrength.invoke((Object)(Object)serverAt.invoke((ServerLevel)server, (BlockPos)BlockPos.containing(x, y, z)));
            } else {
               return 0.0F;
            }
         } catch (Throwable var8) {
            off(level.isClientSide());
            return 0.0F;
         }
      }
   }

   private static synchronized void lookServer() {
      if (!serverLooked) {
         try {
            Lookup lookup = MethodHandles.publicLookup();
            Class<?> api = Class.forName("com.macatmovie.livingwind.api.WindApi");
            Class<?> snapshot = Class.forName("com.macatmovie.livingwind.wind.WindSnapshot");
            serverAt = lookup.findStatic(api, "getAt", MethodType.methodType(snapshot, ServerLevel.class, BlockPos.class))
               .asType(MethodType.methodType(Object.class, ServerLevel.class, BlockPos.class));
            snapshotX = getter(lookup, snapshot, "windX");
            snapshotZ = getter(lookup, snapshot, "windZ");
            snapshotStrength = getter(lookup, snapshot, "strength");
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
            serverAt = null;
         }

         serverLooked = true;
      }
   }

   private static synchronized void lookClient() {
      if (!clientLooked) {
         try {
            Lookup lookup = MethodHandles.publicLookup();
            Class<?> api = Class.forName("com.macatmovie.livingwind.api.ClientWindApi");
            MethodType at = MethodType.methodType(float.class, double.class, double.class, double.class);
            clientReady = lookup.findStatic(api, "hasWindState", MethodType.methodType(boolean.class));
            clientX = lookup.findStatic(api, "windXAt", at);
            clientZ = lookup.findStatic(api, "windZAt", at);
            clientStrength = lookup.findStatic(api, "strengthAt", at);
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var3) {
            clientX = null;
            clientStrength = null;
         }

         clientLooked = true;
      }
   }

   private static MethodHandle getter(Lookup lookup, Class<?> owner, String name) throws ReflectiveOperationException {
      return lookup.findVirtual(owner, name, MethodType.methodType(float.class)).asType(MethodType.methodType(float.class, Object.class));
   }

   private static void off(boolean client) {
      if (client) {
         clientX = null;
         clientStrength = null;
      } else {
         serverAt = null;
      }
   }
}
