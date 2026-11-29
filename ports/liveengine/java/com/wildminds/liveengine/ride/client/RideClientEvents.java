package com.wildminds.liveengine.ride.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import com.wildminds.liveengine.body.grip.Grip;
import com.wildminds.liveengine.body.locomotion.ClimbEngine;
import com.wildminds.liveengine.body.locomotion.RideTuning;
import com.wildminds.liveengine.body.locomotion.SurfaceFrame;
import com.wildminds.liveengine.body.physics.PhysicsSheet;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.Notices;
import com.wildminds.liveengine.chassis.component.FaunaFlightRotationComponent;
import com.wildminds.liveengine.chassis.component.LockComponent;
import com.wildminds.liveengine.chassis.component.RollComponent;
import com.wildminds.liveengine.chassis.component.ranged.IPrimaryAttackHandler;
import com.wildminds.liveengine.compat.ClientFrame;
import com.wildminds.liveengine.config.RideSettings;
import com.wildminds.liveengine.interop.ForeignArms;
import com.wildminds.liveengine.interop.ForeignCameras;
import com.wildminds.liveengine.interop.ForeignModels;
import com.wildminds.liveengine.interop.SubLevels;
import com.wildminds.liveengine.network.ControlMessageBoost;
import com.wildminds.liveengine.network.ControlMessageBrake;
import com.wildminds.liveengine.network.ControlMessageDismount;
import com.wildminds.liveengine.network.ControlMessageFins;
import com.wildminds.liveengine.network.ControlMessageGrab;
import com.wildminds.liveengine.network.ControlMessagePrimaryAttack;
import com.wildminds.liveengine.network.ControlMessageSecondaryAbility;
import com.wildminds.liveengine.network.ControlMessageSprint;
import com.wildminds.liveengine.network.ControlMessageStruggle;
import com.wildminds.liveengine.network.ControlMessageTameKey;
import com.wildminds.liveengine.network.ControlMessageView;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.network.RidePlaceMessage;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.event.CameraAngles;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.FieldOfView;
import com.wildminds.liveengine.platform.event.HudLayer;
import com.wildminds.liveengine.qte.QteInput;
import com.wildminds.liveengine.qte.client.ClientQteState;
import com.wildminds.liveengine.qte.client.QteOverlay;
import com.wildminds.liveengine.ride.flight.rotation.FaunaCameraState;
import com.wildminds.liveengine.ride.touch.TouchEase;

public final class RideClientEvents {
   private static Boolean lastSentBoost;
   private static Boolean lastSentBrake;
   private static Boolean lastSentSprint;
   private static Boolean lastSentGrab;
   private static boolean sprintToggled = false;
   private static boolean ridePlaceSent = false;
   private static boolean lastSprintKeyState = false;
   private static boolean lastPrimaryAbilityState = false;
   private static boolean lastFreeCameraState = false;
   private static boolean lastFreeView = false;
   private static boolean lastFinsState = false;
   private static long dismountArmedAt = Long.MIN_VALUE;
   private static long lastRenderNanoTime = 0L;
   private static boolean wasRollingForSmoother = false;
   private static CameraType preMountCameraType = null;
   private static CameraType lastRidingCameraType = null;
   private static double smoothedFovOffset = 0.0;
   private static boolean wasUp;
   private static boolean wasDown;
   private static boolean wasLeft;
   private static boolean wasRight;

   private RideClientEvents() {
   }

   public static void clientInit() {
      ClientEvents.CAMERA_ANGLES.register(RideClientEvents::onCameraSetup);
      ClientEvents.KEY.register(RideClientEvents::onKeyInput);
      ClientEvents.SCREEN_OPENING.register(RideClientEvents::onScreenOpen);
      ClientEvents.MOUSE_BUTTON.register(RideClientEvents::onMouseInput);
      ClientEvents.HUD_LAYER_PRE.register(RideClientEvents::onRenderGuiOverlayPre);
      ClientEvents.HUD_AFTER_HOTBAR.register(RideClientEvents::onRenderGuiOverlay);
      ClientEvents.CLIENT_TICK_END.register(RideClientEvents::onClientTick);
      ClientEvents.FRAME_START.register(RideClientEvents::onRenderTick);
      ClientEvents.FOV.register(RideClientEvents::onComputeFov);
      CommonEvents.MOUNT.register(RideClientEvents::onEntityMount);
   }

   public static void onCameraSetup(CameraAngles event) {
      Player rider = Minecraft.getInstance().player;
      if (PoseView.active() && rider != null && rider.getVehicle() instanceof FaunaBase && !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         event.setYaw(PoseView.yaw());
         event.setPitch(PoseView.pitch());
         event.setRoll(0.0F);
         CameraLeanData.reset();
         ViewSwing.reset();
      } else {
         if (CameraShakeUtil.isShaking()) {
            float pitchOffset = CameraShakeUtil.getShakePitch();
            float yawOffset = CameraShakeUtil.getShakeYaw();
            event.setPitch(event.getPitch() + pitchOffset);
            event.setYaw(event.getYaw() + yawOffset);
         }

         Player player = Minecraft.getInstance().player;
         if (player != null && player.getVehicle() instanceof FaunaBase body) {
            if (ClimbEngine.lookOf(body) != null) {
               cameraOnFace(event);
               CameraLeanData.reset();
            } else if (body.supportsThreeDMedium()) {
               FaunaFlightRotationComponent rotComp = body.componentRegistry.get(FaunaFlightRotationComponent.class);
               if (rotComp != null && rotComp.isRolling()) {
                  camera3D(event, body, rotComp);
               } else {
                  camera2D(event, body, rotComp);
               }
            } else {
               FaunaCameraState.clearRoll();
            }

            ViewSwing.angles(event);
            RideCamera.angles(event, body);
         } else {
            CameraLeanData.reset();
            ViewSwing.reset();
            FaunaCameraState.clearRoll();
         }
      }
   }

   private static void cameraOnFace(CameraAngles event) {
      if (FaunaCameraState.hasStableAngles()) {
         event.setYaw(FaunaCameraState.getStableYaw());
         event.setPitch(FaunaCameraState.getStablePitch());
         event.setRoll(event.getRoll() + FaunaCameraState.getStableRoll());
      }
   }

   private static void camera3D(CameraAngles event, FaunaBase body, FaunaFlightRotationComponent rotComp) {
      if (FaunaCameraState.hasStableAngles()) {
         float stableYaw = FaunaCameraState.getStableYaw();
         float stablePitch = FaunaCameraState.getStablePitch();
         float stableRoll = FaunaCameraState.getStableRoll();
         event.setYaw(stableYaw);
         event.setPitch(stablePitch);
         event.setRoll(event.getRoll() + stableRoll);
      } else {
         event.setRoll(event.getRoll() + rotComp.getRoll(event.getPartialTick()));
      }
   }

   private static void camera2D(CameraAngles event, FaunaBase body, FaunaFlightRotationComponent rotComp) {
      FaunaCameraState.clearRoll();
      float rollRadians = rotComp != null ? Mth.wrapDegrees(rotComp.getRoll(event.getPartialTick())) * (float) (Math.PI / 180.0) : 0.0F;
      float rollDegrees = (float)Math.toDegrees(rollRadians);
      float pitchRadians = rotComp != null ? rotComp.getCurrentPitchRadians() : 0.0F;
      float yawSpeed = body.getYawSpeed();
      float pitchDegrees = (float)Math.toDegrees(pitchRadians);
      float leanMultiplier = 1.0F;
      float scaledRoll = rollDegrees * leanMultiplier;
      float bodyTurnSpeed = body.flightNumbers().turnRate() * body.getStatSheet().agility();
      float yawLeanScale = bodyTurnSpeed / 30.0F;
      CameraLeanData.updateTarget(scaledRoll, pitchDegrees, yawSpeed, yawLeanScale);
      CameraLeanData.update();
      if (RideSettings.isCameraRollEnabled()) {
         float cameraTilt = (float)CameraLeanData.getCameraTilt();
         float totalRoll = event.getRoll() + -rollDegrees + cameraTilt;
         event.setRoll(totalRoll);
      }

      event.setPitch(event.getPitch() + TurbulenceShake.pitch());
      event.setYaw(event.getYaw() + TurbulenceShake.yaw());
      event.setRoll(event.getRoll() + TurbulenceShake.roll());
   }

   public static void onKeyInput(int key, int scanCode, int action, int modifiers) {
      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      if (player != null) {
         RideKeys.Bound keys = player.getVehicle() instanceof FaunaBase ridden ? RideKeys.of(ridden) : RideKeys.NONE;

         for (RideKeys.Bound host : RideKeys.all()) {
            if (RideKeys.clicked(host.flightHud()) && !Services.platform().isProduction()) {
               FlightDebugHUD.toggle();
            }

            if (host != keys) {
               host.drain();
            }
         }

         dismountKey(player, keys);
         heldKeys(mc, player, keys);
         if (RideKeys.clicked(keys.secondaryAbility())) {
            FaunaNetwork.sendToServer(new ControlMessageSecondaryAbility());
         }

         sprintKey(player, keys);
         mouseKeysOnKeyboard(player, keys);
      }
   }

   private static void dismountKey(Player player, RideKeys.Bound keys) {
      while (RideKeys.clicked(keys.dismount())) {
         if (player.getVehicle() instanceof FaunaBase dismountFrom) {
            long var6 = player.level().getGameTime();
            boolean grounded = !dismountFrom.isFlying();
            if (!grounded && (dismountArmedAt == Long.MIN_VALUE || var6 - dismountArmedAt > RideTuning.doubleTapTicks(dismountFrom))) {
               dismountArmedAt = var6;
               Notices.tell(player, Component.translatable("liberanimalium.dismount.again"));
            } else {
               dismountArmedAt = Long.MIN_VALUE;
               FaunaNetwork.sendToServer(new ControlMessageDismount());
            }
         } else {
            dismountArmedAt = Long.MIN_VALUE;
         }
      }
   }

   private static void heldKeys(Minecraft mc, Player player, RideKeys.Bound keys) {
      if (player.getVehicle() instanceof FaunaBase) {
         boolean jumpPressed = mc.options.keyJump.isDown();
         if (lastSentBoost == null || lastSentBoost != jumpPressed) {
            lastSentBoost = jumpPressed;
            FaunaNetwork.sendToServer(new ControlMessageBoost(jumpPressed));
         }

         boolean sprintPressed = RideKeys.down(keys.sprint());
         if (lastSentBrake == null || lastSentBrake != sprintPressed) {
            lastSentBrake = sprintPressed;
            FaunaNetwork.sendToServer(new ControlMessageBrake(sprintPressed));
         }

         boolean grabPressed = RideKeys.down(keys.grab());
         if (lastSentGrab == null || lastSentGrab != grabPressed) {
            lastSentGrab = grabPressed;
            FaunaNetwork.sendToServer(new ControlMessageGrab(grabPressed));
         }
      } else {
         lastSentBoost = null;
         lastSentBrake = null;
         lastSentGrab = null;
      }
   }

   private static void sprintKey(Player player, RideKeys.Bound keys) {
      if (player.getVehicle() instanceof FaunaBase body && (!body.inThreeDMedium() || body.isQteActive())) {
         boolean sprintKeyDown = RideKeys.down(keys.sprint());
         boolean shouldSprint;
         if (body.isQteActive()) {
            shouldSprint = sprintKeyDown;
         } else if (RideSettings.isSprintToggleMode()) {
            if (sprintKeyDown && !lastSprintKeyState) {
               sprintToggled = !sprintToggled;
            }

            shouldSprint = sprintToggled;
         } else {
            shouldSprint = sprintKeyDown;
         }

         lastSprintKeyState = sprintKeyDown;
         if (lastSentSprint == null || lastSentSprint != shouldSprint) {
            lastSentSprint = shouldSprint;
            FaunaNetwork.sendToServer(new ControlMessageSprint(shouldSprint));
         }
      } else {
         lastSentSprint = null;
         if (sprintToggled) {
            sprintToggled = false;
         }
      }
   }

   private static void mouseKeysOnKeyboard(Player player, RideKeys.Bound keys) {
      if (player.getVehicle() instanceof FaunaBase body) {
         boolean primaryDown = RideKeys.down(keys.primaryAbility());
         if (primaryDown != lastPrimaryAbilityState) {
            lastPrimaryAbilityState = primaryDown;
            if (body.componentRegistry.get(IPrimaryAttackHandler.class) != null) {
               FaunaNetwork.sendToServer(new ControlMessagePrimaryAttack(primaryDown));
            }
         }
      }
   }

   private static void heldViewKeys(Minecraft mc, FaunaBase body) {
      RideKeys.Bound keys = RideKeys.of(body);
      boolean viewDown = mc.gui.screen() == null && RideKeys.down(keys.freeCamera());
      if (viewDown != lastFreeCameraState) {
         lastFreeCameraState = viewDown;
         if (viewDown) {
            RideCamera.press(mc, body);
         } else {
            RideCamera.release();
         }
      }

      freeView(mc, body);
      boolean finsDown = mc.gui.screen() == null && RideKeys.down(keys.fins());
      if (finsDown != lastFinsState) {
         lastFinsState = finsDown;
         FaunaNetwork.sendToServer(new ControlMessageFins(finsDown));
      }
   }

   private static void freeView(Minecraft mc, FaunaBase body) {
      LockComponent lock = body.componentRegistry.get(LockComponent.class);
      float[] view = RideCamera.turnsView(body) ? RideCamera.view() : null;
      boolean on = view != null;
      if (lock != null && (on || lastFreeView)) {
         float yaw = on ? view[0] : 0.0F;
         float pitch = on ? view[1] : 0.0F;
         lock.view(mc.player, on, yaw, pitch);
         FaunaNetwork.sendToServer(new ControlMessageView(on, yaw, pitch));
         lastFreeView = on;
      } else {
         lastFreeView = on;
      }
   }

   public static void dodgeRefused(int bodyId) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.level.getEntity(bodyId) instanceof FaunaBase body) {
         RollComponent roll = body.componentRegistry.get(RollComponent.class);
         if (roll != null) {
            roll.refused();
         }
      }
   }

   public static void onScreenOpen(Screen screen) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof FaunaBase) {
         RideCamera.reset();
         lastFreeCameraState = false;
      }
   }

   public static void onMouseInput(int button, int action, int modifiers) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.gui.screen() == null) {
         if (mc.player.getVehicle() instanceof FaunaBase body
            && RideKeys.onMouse(RideKeys.of(body).primaryAbility(), button)
            && body.componentRegistry.get(IPrimaryAttackHandler.class) != null) {
            if (action == 1) {
               FaunaNetwork.sendToServer(new ControlMessagePrimaryAttack(true));
            } else if (action == 0) {
               FaunaNetwork.sendToServer(new ControlMessagePrimaryAttack(false));
            }
         }
      }
   }

   public static boolean onRenderGuiOverlayPre(HudLayer layer) {
      Minecraft mc = Minecraft.getInstance();
      return layer == HudLayer.JUMP_METER && mc.player != null && mc.player.getVehicle() instanceof FaunaBase;
   }

   private static void struggle() {
      Minecraft mc = Minecraft.getInstance();
      boolean rodeo = mc.player != null && mc.player.getVehicle() instanceof FaunaBase mount && ClientQteState.tameCircleActiveFor(mount.getId());
      boolean held = mc.player != null && mc.gui.screen() == null && (rodeo || Grip.held(mc.player));
      boolean up = held && mc.options.keyUp.isDown();
      boolean down = held && mc.options.keyDown.isDown();
      boolean left = held && mc.options.keyLeft.isDown();
      boolean right = held && mc.options.keyRight.isDown();
      if (up && !wasUp) {
         sendStruggle(QteInput.Dir.UP, rodeo);
      }

      if (down && !wasDown) {
         sendStruggle(QteInput.Dir.DOWN, rodeo);
      }

      if (left && !wasLeft) {
         sendStruggle(QteInput.Dir.LEFT, rodeo);
      }

      if (right && !wasRight) {
         sendStruggle(QteInput.Dir.RIGHT, rodeo);
      }

      wasUp = up;
      wasDown = down;
      wasLeft = left;
      wasRight = right;
   }

   private static void sendStruggle(QteInput.Dir dir, boolean rodeo) {
      if (rodeo) {
         FaunaNetwork.sendToServer(new ControlMessageTameKey(dir.ordinal()));
      } else {
         FaunaNetwork.sendToServer(new ControlMessageStruggle(dir));
      }
   }

   public static void onRenderGuiOverlay(GuiGraphicsExtractor guiGraphics, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden() && mc.player.getVehicle() instanceof FaunaBase ridden && ridden.isQteActive()) {
         QteOverlay.render(guiGraphics, ridden.getId(), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      }

      FaunaBase holder = mc.player == null ? null : Grip.holderOf(mc.player);
      if (holder != null && !mc.gui.hud.isHidden()) {
         QteOverlay.render(guiGraphics, holder.getId(), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      }

      FlightDebugHUD.render(guiGraphics, partialTick);
   }

   public static void onClientTick() {
      struggle();
      Minecraft mcTick = Minecraft.getInstance();
      ForeignCameras.riding(mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase);
      if (mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase held) {
         heldViewKeys(mcTick, held);
      } else {
         RideCamera.reset();
         lastFreeCameraState = false;
         lastFinsState = false;
         lastFreeView = false;
      }

      ForeignModels.look();
      Vec3 ridePlace = mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase ridden && ridden.isLocalInstanceAuthoritative() ? ridden.subLevelPlace() : null;
      if (ridePlace != null || ridePlaceSent && mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase) {
         FaunaNetwork.sendToServer(new RidePlaceMessage(ridePlace));
      }

      ridePlaceSent = ridePlace != null;
      RideSettings.riding(mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase on ? RideKeys.hostOf(on) : null);
      if (mcTick.player != null && mcTick.player.getVehicle() instanceof FaunaBase body) {
         FaunaFlightRotationComponent rotComp = body.componentRegistry.get(FaunaFlightRotationComponent.class);
         if (rotComp != null && rotComp.isRolling()) {
            rotComp.captureTickIntent();
         }
      }
   }

   public static void onRenderTick() {
      holdForeignArms();
      long now = System.nanoTime();
      float frameDelta;
      if (lastRenderNanoTime == 0L) {
         frameDelta = 0.016F;
      } else {
         frameDelta = (float)((now - lastRenderNanoTime) / 1.0E9);
         if (frameDelta > 0.2F || frameDelta <= 0.0F) {
            frameDelta = 0.016F;
         }
      }

      lastRenderNanoTime = now;
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.isPaused()) {
         if (!(mc.player.getVehicle() instanceof FaunaBase body)) {
            TurbulenceShake.reset();
            SpeedLines.reset();
         } else {
            TurbulenceShake.update(body, frameDelta);
            SpeedLines.update(body, frameDelta);
            FaunaFlightRotationComponent rotComp = body.componentRegistry.get(FaunaFlightRotationComponent.class);
            boolean isRolling = rotComp != null && rotComp.isRolling();
            ClimbEngine climb = ClimbEngine.lookOf(body);
            boolean matrixCamera = isRolling || climb != null;
            if (!matrixCamera && wasRollingForSmoother) {
               FaunaCameraState.resetSmoother(null, null);
            }

            wasRollingForSmoother = matrixCamera;
            if (climb != null) {
               climb.levelLook(frameDelta);
               faceLook(mc.player, body, climb);
               if (RideSettings.isCameraLooseFollowEnabled()) {
                  float partialTick = ClientFrame.frameTime();
                  FaunaCameraState.updateSmoother(
                     climb.look(partialTick),
                     new Vector3d(
                        Mth.lerp(partialTick, body.xo, body.getX()),
                        Mth.lerp(partialTick, body.yo, body.getY()),
                        Mth.lerp(partialTick, body.zo, body.getZ())
                     ),
                     frameDelta
                  );
               }
            }

            if (isRolling) {
               rotComp.flushPendingInput(frameDelta);
               if (RideSettings.isCameraLooseFollowEnabled()) {
                  Quaternionf targetRot = rotComp.getRenderOrientation(1.0F);
                  float partialTick = ClientFrame.frameTime();
                  double interpX = Mth.lerp(partialTick, body.xo, body.getX());
                  double interpY = Mth.lerp(partialTick, body.yo, body.getY());
                  double interpZ = Mth.lerp(partialTick, body.zo, body.getZ());
                  Vector3d targetPos = new Vector3d(interpX, interpY, interpZ);
                  FaunaCameraState.updateSmoother(targetRot, targetPos, frameDelta);
               }
            }
         }
      }
   }

   private static void faceLook(Player rider, FaunaBase mount, ClimbEngine climb) {
      Vector3f at = SurfaceFrame.forward(climb.look(ClientFrame.frameTime()));
      float yaw = SurfaceFrame.yawOf(at, rider.getYRot());
      float pitch = SurfaceFrame.pitchOf(at);
      rider.setYRot(yaw);
      rider.yRotO = yaw;
      rider.setXRot(pitch);
      rider.xRotO = pitch;
      rider.yBodyRot = mount.yBodyRot;
      rider.yBodyRotO = mount.yBodyRotO;
      rider.yHeadRot = mount.yBodyRot + climb.headTurn();
      rider.yHeadRotO = mount.yBodyRotO + climb.headTurn();
   }

   public static void onComputeFov(FieldOfView event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() instanceof FaunaBase body) {
         double currentFov = event.getFOV();
         double targetFovOffset = 0.0;
         if (!event.getCamera().isDetached()) {
            double offset = RideSettings.getFirstPersonFovOffset();
            if (Math.abs(offset) > 0.001) {
               currentFov += offset;
            }
         }

         if (RideSettings.isSpeedFovEffectEnabled() && body.supportsThreeDMedium()) {
            float throttle = body.getThrottleLevel();
            if (throttle > 0.8F) {
               PhysicsSheet.Flight flight = body.flightNumbers();
               float maxOverdrive = Math.max(body.diveCap(), flight.forwardOverdriveCap());
               maxOverdrive = Math.max(maxOverdrive, 1.0F);
               float throttleFraction = Mth.clamp((throttle - 0.8F) / (maxOverdrive - 0.8F), 0.0F, 1.0F);
               double modifier = throttleFraction * 0.2 * RideSettings.getSpeedFovEffectStrength();
               targetFovOffset = event.getFOV() * modifier;
            }
         }

         float deltaF = ClientFrame.frameDeltaTicks();
         smoothedFovOffset = Mth.lerp(0.1 * deltaF, smoothedFovOffset, targetFovOffset);
         currentFov += smoothedFovOffset;
         if (currentFov > 135.0) {
            currentFov = 135.0;
         }

         if (currentFov < 10.0) {
            currentFov = 10.0;
         }

         event.setFOV(currentFov);
         RideCamera.fov(currentFov);
      } else {
         smoothedFovOffset = 0.0;
      }
   }

   private static void holdForeignArms() {
      if (ForeignArms.present()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         boolean expected = false;
         if (player != null && mc.options.getCameraType().isFirstPerson()) {
            boolean touching = !ForeignArms.animates() && TouchEase.weight(player.getUUID()) > 0.0F;
            boolean gripping = player.getVehicle() instanceof FaunaBase
               && player.getMainHandItem().isEmpty()
               && player.getOffhandItem().isEmpty()
               && player.getAttackAnim(1.0F) <= 0.0F;
            expected = touching || gripping;
         }

         ForeignArms.frame(expected);
      }
   }

   public static void onEntityMount(Entity rider, Entity mount, Level level, boolean mounting) {
      if (mount instanceof FaunaBase) {
         if (level.isClientSide()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && rider == mc.player) {
               if (mounting) {
                  ForeignCameras.noteMount();
                  ridePlaceSent = SubLevels.present();
                  preMountCameraType = mc.options.getCameraType();
                  CameraType target;
                  if (RideSettings.isRememberLastCameraPerspective() && lastRidingCameraType != null) {
                     target = lastRidingCameraType;
                  } else {
                     target = RideSettings.ridesInFirstPerson() ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK;
                  }

                  mc.options.setCameraType(target);
               } else {
                  if (RideSettings.isRememberLastCameraPerspective()) {
                     lastRidingCameraType = mc.options.getCameraType();
                  }

                  if (preMountCameraType != null) {
                     mc.options.setCameraType(preMountCameraType);
                     preMountCameraType = null;
                  }
               }
            }
         }
      }
   }
}
