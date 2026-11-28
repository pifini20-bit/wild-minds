package com.wildminds.liveengine.platform.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import com.wildminds.liveengine.platform.client.ArmPoses;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.client.KeyContext;

/** The engine's client services on Fabric (loaded only on the client). */
final class FabricClientServices implements ClientServices {
   @Override
   public KeyMapping key(String name, KeyContext context, InputConstants.Type type, int code, String category) {
      return FabricClientBridge.key(name, context, type, code, category);
   }

   @Override
   public ArmPose armPose(String name, boolean twoHanded, ArmPoses.Transform transform) {
      return FabricClientBridge.armPose(name, twoHanded, transform);
   }
}
