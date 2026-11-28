package com.wildminds.liveengine.compat;

import net.minecraft.client.Camera;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import com.wildminds.liveengine.compat.v20.ClientFrameImpl;

public final class ClientFrame {
   private ClientFrame() {
   }

   public static float partialTick() {
      return ClientFrameImpl.partialTick();
   }

   public static float frameTime() {
      return ClientFrameImpl.frameTime();
   }

   public static float frameDeltaTicks() {
      return ClientFrameImpl.frameDeltaTicks();
   }

   public static Matrix3f inverseViewRotation() {
      return ClientFrameImpl.inverseViewRotation();
   }

   public static Quaternionf billboard(Camera camera) {
      return ClientFrameImpl.billboard(camera);
   }

   public static float billboardRoll(float roll) {
      return ClientFrameImpl.billboardRoll(roll);
   }
}
