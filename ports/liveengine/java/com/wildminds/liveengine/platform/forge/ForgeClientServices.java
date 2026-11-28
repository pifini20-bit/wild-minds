package com.wildminds.liveengine.platform.forge;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.wildminds.port.forge.client.extensions.common.IClientItemExtensions;
import com.wildminds.port.forge.client.settings.IKeyConflictContext;
import com.wildminds.port.forge.client.settings.KeyConflictContext;
import com.wildminds.liveengine.platform.client.ArmPoses;
import com.wildminds.liveengine.platform.client.ClientServices;
import com.wildminds.liveengine.platform.client.HandPose;
import com.wildminds.liveengine.platform.client.KeyContext;
import com.wildminds.liveengine.platform.registry.Regs;

final class ForgeClientServices implements ClientServices {
   private final Map<KeyContext.Custom, IKeyConflictContext> customContexts = new ConcurrentHashMap<>();

   @Override
   public KeyMapping key(String name, KeyContext context, Type type, int code, String category) {
      return new KeyMapping(name, this.conflictContext(context), type, code, category);
   }

   private IKeyConflictContext conflictContext(KeyContext context) {
      if (context instanceof KeyContext.Custom custom) {
         return this.customContexts.computeIfAbsent(custom, ForgeClientServices::customContext);
      } else {
         return switch ((KeyContext.Standard)context) {
            case UNIVERSAL -> KeyConflictContext.UNIVERSAL;
            case IN_GAME -> KeyConflictContext.IN_GAME;
            case GUI -> KeyConflictContext.GUI;
         };
      }
   }

   private static IKeyConflictContext customContext(final KeyContext.Custom custom) {
      return new IKeyConflictContext() {
         public boolean isActive() {
            return custom.isActive();
         }

         public boolean conflicts(IKeyConflictContext other) {
            return other == this || other == KeyConflictContext.IN_GAME || other == KeyConflictContext.UNIVERSAL;
         }
      };
   }

   @Override
   public ArmPose armPose(String name, boolean twoHanded, ArmPoses.Transform transform) {
      return ArmPose.create(name, twoHanded, transform::apply);
   }

   static void itemHand(Item item, final HandPose pose) {
      try {
         Field extensions = Item.class.getDeclaredField("renderProperties");
         extensions.setAccessible(true);
         if (extensions.get(item) != null) {
            throw new IllegalStateException(Regs.itemKey(item) + " already has client extensions");
         } else {
            extensions.set(
               item,
               new IClientItemExtensions() {
                  public ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
                     return pose.getArmPose(entityLiving, hand, itemStack);
                  }

                  public boolean applyForgeHandTransform(
                     PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack itemInHand, float partialTick, float equipProcess, float swingProcess
                  ) {
                     return pose.applyHandTransform(poseStack, player, arm, itemInHand, partialTick, equipProcess, swingProcess);
                  }
               }
            );
         }
      } catch (ReflectiveOperationException var3) {
         throw new IllegalStateException("Forge's item client extensions could not be set", var3);
      }
   }
}
