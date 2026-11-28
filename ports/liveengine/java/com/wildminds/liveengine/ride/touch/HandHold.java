package com.wildminds.liveengine.ride.touch;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import com.wildminds.liveengine.body.anim.data.PerEntityHeadMatrixExtractor;
import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.body.touch.TouchState;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaMultipartComponent;
import com.wildminds.liveengine.chassis.component.interaction.HoldMark;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.network.HoldMessage;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.part.PartBody;

public final class HandHold {
   private static final Map<Integer, HoldMark> MARKS = new HashMap<>();
   private static int body = -1;
   private static HoldMark mode = HoldMark.NONE;
   private static boolean far;
   private static int held;
   private static boolean sent;

   private HandHold() {
   }

   public static void clientInit() {
      ClientEvents.USE_KEY.register(HandHold::onUseKey);
      ClientEvents.CLIENT_TICK_END.register(HandHold::onClientTick);
   }

   public static void mark(int bodyId, HoldMark mark) {
      if (mark == HoldMark.NONE) {
         MARKS.remove(bodyId);
      } else {
         MARKS.put(bodyId, mark);
      }
   }

   public static void clear() {
      MARKS.clear();
      body = -1;
      mode = HoldMark.NONE;
      held = 0;
      sent = false;
      far = false;
   }

   public static boolean locks() {
      LocalPlayer player = Minecraft.getInstance().player;
      return body >= 0 && sent && mode == HoldMark.HAND && player != null && TouchState.of(player) == TouchState.Gesture.REACH;
   }

   public static void ease(LocalPlayer player, double seconds) {
      if (player.level().getEntity(body) instanceof FaunaBase target) {
         Vec3 head = PerEntityHeadMatrixExtractor.resolveHeadPosition(target);
         Vec3 gap = (head == null ? target.getEyePosition() : head).subtract(player.getEyePosition());
         float yaw = (float)Math.toDegrees(Mth.atan2(gap.z, gap.x)) - 90.0F;
         float pitch = (float)(-Math.toDegrees(Mth.atan2(gap.y, gap.horizontalDistance())));
         float share = 1.0F - (float)Math.exp(-seconds * 8.0);
         float turn = Mth.wrapDegrees(yaw - player.getYRot()) * share;
         float tilt = (Mth.clamp(pitch, -90.0F, 90.0F) - player.getXRot()) * share;
         player.setYRot(player.getYRot() + turn);
         player.yRotO += turn;
         player.setXRot(Mth.clamp(player.getXRot() + tilt, -90.0F, 90.0F));
         player.xRotO += tilt;
      }
   }

   private static ClientEvents.UseKeyResult onUseKey(InteractionHand hand) {
      if (body >= 0) {
         return ClientEvents.UseKeyResult.CANCEL_WITHOUT_SWING;
      } else if (hand != InteractionHand.MAIN_HAND) {
         return ClientEvents.UseKeyResult.PASS;
      } else {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && standing(player) && player.getMainHandItem().isEmpty()) {
            FaunaBase target = aimed(mc);
            HoldMark wanted = target == null ? HoldMark.NONE : modeOf(target);
            boolean distant = false;
            if (target == null && mc.hitResult != null && mc.hitResult.getType() == Type.MISS && bothEmpty(player)) {
               target = lookedAt(mc, player);
               wanted = HoldMark.HAND;
               distant = true;
            }

            if (target == null || wanted == HoldMark.NONE || target.claimsHeld(player)) {
               return ClientEvents.UseKeyResult.PASS;
            } else if (wanted == HoldMark.HAND && !bothEmpty(player)) {
               return ClientEvents.UseKeyResult.PASS;
            } else {
               body = target.getId();
               mode = wanted;
               far = distant;
               held = 0;
               sent = false;
               return ClientEvents.UseKeyResult.CANCEL_WITHOUT_SWING;
            }
         } else {
            return ClientEvents.UseKeyResult.PASS;
         }
      }
   }

   private static void onClientTick() {
      if (body >= 0) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (!(player != null && (mc.level == null ? null : mc.level.getEntity(body)) instanceof FaunaBase target)
            || !target.isAlive()
            || mc.gui.screen() != null
            || !standing(player)
            || !player.getMainHandItem().isEmpty()
            || modeOf(target) != mode
            || !stillOn(mc, player, target)) {
            end(mc, false);
         } else if (!mc.options.keyUse.isDown()) {
            end(mc, true);
         } else if (++held >= 10 && !sent) {
            sent = true;
            FaunaNetwork.sendToServer(new HoldMessage(body, true));
         }
      }
   }

   private static boolean stillOn(Minecraft mc, LocalPlayer player, FaunaBase target) {
      if (mode == HoldMark.HAND) {
         if (!bothEmpty(player)) {
            return false;
         } else if (sent) {
            return player.distanceToSqr(target) <= 1024.0;
         } else {
            return far ? lookedAt(mc, player) == target : aimed(mc) == target;
         }
      } else {
         return aimed(mc) == target && !target.claimsHeld(player);
      }
   }

   private static void end(Minecraft mc, boolean released) {
      int was = body;
      boolean distant = far;
      body = -1;
      if (sent) {
         FaunaNetwork.sendToServer(new HoldMessage(was, false));
      } else if (released && !distant) {
         tap(mc);
      }

      mode = HoldMark.NONE;
      far = false;
      sent = false;
      held = 0;
   }

   private static void tap(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (player != null && mc.gameMode != null && mc.hitResult instanceof EntityHitResult hit) {
         Entity var5 = hit.getEntity();
         InteractionResult result = mc.gameMode.interactAt(player, var5, hit, InteractionHand.MAIN_HAND);
         if (!result.consumesAction()) {
            result = mc.gameMode.interact(player, var5, InteractionHand.MAIN_HAND);
         }

         if (result.consumesAction() && result.shouldSwing()) {
            player.swing(InteractionHand.MAIN_HAND);
         }
      }
   }

   private static HoldMark modeOf(FaunaBase target) {
      return target.isTame() ? HoldMark.PET : MARKS.getOrDefault(target.getId(), HoldMark.NONE);
   }

   @Nullable
   private static FaunaBase aimed(Minecraft mc) {
      if (mc.level != null && mc.hitResult instanceof EntityHitResult hit) {
         Entity entity = hit.getEntity();
         if (entity instanceof FaunaPartEntity part) {
            entity = part.getParent();
         }

         return entity instanceof FaunaBase fauna ? fauna : null;
      } else {
         return null;
      }
   }

   @Nullable
   private static FaunaBase lookedAt(Minecraft mc, LocalPlayer player) {
      if (mc.level == null) {
         return null;
      } else {
         Vec3 eye = player.getEyePosition();
         Vec3 end = eye.add(player.getViewVector(1.0F).scale(32.0));
         FaunaBase best = null;
         double nearest = Double.MAX_VALUE;

         for (Entry<Integer, HoldMark> entry : MARKS.entrySet()) {
            if (entry.getValue() == HoldMark.HAND && mc.level.getEntity(entry.getKey()) instanceof FaunaBase fauna) {
               Vec3 hit = met(fauna.getBoundingBox(), eye, end);
               FaunaMultipartComponent multipart = fauna.componentRegistry.get(FaunaMultipartComponent.class);
               if (multipart != null) {
                  for (PartBody<?> part : multipart.getParts()) {
                     Vec3 at = met(part.getBoundingBox(), eye, end);
                     if (at != null && (hit == null || eye.distanceToSqr(at) < eye.distanceToSqr(hit))) {
                        hit = at;
                     }
                  }
               }

               if (hit != null) {
                  double distance = eye.distanceToSqr(hit);
                  if (!(distance >= nearest)) {
                     HitResult wall = mc.level.clip(new ClipContext(eye, hit, Block.COLLIDER, Fluid.NONE, player));
                     if (wall.getType() != Type.BLOCK || !(eye.distanceToSqr(wall.getLocation()) < distance - 1.0E-4)) {
                        nearest = distance;
                        best = fauna;
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   @Nullable
   private static Vec3 met(AABB box, Vec3 eye, Vec3 end) {
      AABB grown = box.inflate(0.5);
      return grown.contains(eye) ? eye : (Vec3)grown.clip(eye, end).orElse(null);
   }

   private static boolean standing(LocalPlayer player) {
      return !player.isPassenger() && !player.isShiftKeyDown() && !player.isSpectator();
   }

   private static boolean bothEmpty(LocalPlayer player) {
      return player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty();
   }
}
