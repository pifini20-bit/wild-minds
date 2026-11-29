package pifini20bit.dominanceambitionbookofdragons.compat.v20;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

public final class ModelViewImpl {
   private ModelViewImpl() {
   }

   public static void pushIdentity() {
      org.joml.Matrix4fStack stack = RenderSystem.getModelViewStack();
      stack.pushMatrix();
      stack.identity();
   }

   public static void pop() {
      RenderSystem.getModelViewStack().popMatrix();
   }
}
