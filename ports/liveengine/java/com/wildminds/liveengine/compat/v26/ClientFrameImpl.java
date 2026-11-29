package com.wildminds.liveengine.compat.v26;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class ClientFrameImpl {
   private ClientFrameImpl() {
   }

   public static float partialTick() {
      return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
   }

   public static float frameTime() {
      return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
   }

   public static float frameDeltaTicks() {
      return Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks();
   }

   public static Matrix3f inverseViewRotation() {
      return new Matrix3f().set(Minecraft.getInstance().gameRenderer.mainCamera().rotation());
   }

   public static Quaternionf billboard(Camera camera) {
      return new Quaternionf(camera.rotation());
   }

   public static float billboardRoll(float roll) {
      return roll;
   }
}
