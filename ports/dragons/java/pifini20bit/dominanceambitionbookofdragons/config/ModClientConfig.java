package pifini20bit.dominanceambitionbookofdragons.config;

import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.Builder;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.EnumValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.IntValue;
import org.apache.commons.lang3.tuple.Pair;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.Reticles;

public class ModClientConfig {
   public static final ModConfigSpec SPEC;
   public static final ModClientConfig INSTANCE;
   public final EnumValue<ModClientConfig.SprintMode> sprintMode;
   public final BooleanValue readableBookFont;
   public final BooleanValue bookNewMarks;
   public final BooleanValue askPopups;
   public final DoubleValue askRepeatSeconds;
   public final BooleanValue cameraRollEnabled;
   public final DoubleValue thirdPersonDistance;
   public final DoubleValue firstPersonFovOffset;
   public final BooleanValue barrelRollEnabled;
   public final BooleanValue speedFovEffectEnabled;
   public final DoubleValue speedFovEffectStrength;
   public final DoubleValue dragonMouseSensitivity;
   public final EnumValue<ModClientConfig.CameraPerspective> ridingCameraPerspective;
   public final BooleanValue rememberLastCameraPerspective;
   public final BooleanValue dragonCameraLooseFollow;
   public final DoubleValue cinematicRotStiffness;
   public final DoubleValue cinematicRotDamping;
   public final DoubleValue cinematicPosStiffness;
   public final DoubleValue cinematicPosDamping;
   public final DoubleValue cinematicRotLooseness;
   public final DoubleValue cinematicPosLoosenessLateral;
   public final DoubleValue cinematicPosLoosenessForward;
   public final BooleanValue proceduralRigEnabled;
   public final BooleanValue turbulenceEnabled;
   public final DoubleValue turbulenceStrength;
   public final BooleanValue speedLinesEnabled;
   public final BooleanValue plushSoundsEnabled;
   public final DoubleValue viewSwingSeconds;
   public final ModClientConfig.Reticle playerReticle;
   public final ModClientConfig.HudPlace pinnedHud;
   public final ModClientConfig.HudPlace stripHud;
   public final ModClientConfig.HudPlace buckingHud;
   public final ConfigValue<List<? extends String>> nbdDragons;

   private ModClientConfig(Builder builder) {
      builder.comment("Dragons Client Settings").push("client");
      this.sprintMode = builder.comment(
            new String[]{
               "Sprint mode while riding dragons",
               "HOLD: Sprint while holding the sprint key (like vanilla)",
               "TOGGLE: Press to start sprinting, press again to stop"
            }
         )
         .translation("dominanceambitionbookofdragons.config.sprintMode")
         .defineEnum("sprintMode", ModClientConfig.SprintMode.TOGGLE);
      this.cameraRollEnabled = builder.comment(
            new String[]{"Enable camera roll while riding dragons", "Set to false to disable for motion sickness accessibility"}
         )
         .translation("dominanceambitionbookofdragons.config.cameraRollEnabled")
         .define("cameraRollEnabled", true);
      this.thirdPersonDistance = builder.comment("Third person camera distance when riding dragons")
         .translation("dominanceambitionbookofdragons.config.thirdPersonDistance")
         .defineInRange("thirdPersonDistance", 8.0, 4.0, 100.0);
      this.firstPersonFovOffset = builder.comment("FOV offset for first-person view while riding")
         .translation("dominanceambitionbookofdragons.config.firstPersonFovOffset")
         .defineInRange("firstPersonFovOffset", 0.0, -50.0, 50.0);
      this.barrelRollEnabled = builder.comment(
            new String[]{
               "Enable barrel roll with A/D keys while flying",
               "When true: A/D causes the dragon to roll left/right",
               "When false: A/D applies yaw (turn left/right) with natural banking"
            }
         )
         .translation("dominanceambitionbookofdragons.config.barrelRollEnabled")
         .define("barrelRollEnabled", true);
      this.speedFovEffectEnabled = builder.comment("Enable speed-based FOV effects while flying")
         .translation("dominanceambitionbookofdragons.config.speedFovEffectEnabled")
         .define("speedFovEffectEnabled", true);
      this.speedFovEffectStrength = builder.comment("Multiplier for the speed-based FOV effect")
         .translation("dominanceambitionbookofdragons.config.speedFovEffectStrength")
         .defineInRange("speedFovEffectStrength", 1.0, 0.0, 10.0);
      this.dragonMouseSensitivity = builder.comment(
            new String[]{
               "Dragon flight mouse sensitivity multiplier",
               "Applied on top of vanilla camera sensitivity after normalisation.",
               "Increase if dragon controls feel too heavy (e.g. Raw Input disabled,",
               "remote desktop, or low-DPI mouse with non-default pointer speed).",
               "Default 1.0 = same feel as before for players with Raw Input enabled."
            }
         )
         .translation("dominanceambitionbookofdragons.config.dragonMouseSensitivity")
         .defineInRange("dragonMouseSensitivity", 1.0, 0.1, 10.0);
      this.ridingCameraPerspective = builder.comment(
            new String[]{
               "Preferred camera perspective when mounting a dragon", "FIRST_PERSON: First-person view", "THIRD_PERSON: Third-person view (behind the dragon)"
            }
         )
         .translation("dominanceambitionbookofdragons.config.ridingCameraPerspective")
         .defineEnum("ridingCameraPerspective", ModClientConfig.CameraPerspective.THIRD_PERSON);
      this.rememberLastCameraPerspective = builder.comment(
            new String[]{
               "When true, remembers the last camera perspective used while riding",
               "and restores it on the next mount instead of always switching to the preferred one"
            }
         )
         .translation("dominanceambitionbookofdragons.config.rememberLastCameraPerspective")
         .define("rememberLastCameraPerspective", false);
      this.dragonCameraLooseFollow = builder.comment(
            new String[]{
               "Enable loose-follow camera for 3D barrel-roll flight (third-person only).",
               "When true, the third-person camera lags slightly behind the dragon's rotation",
               "with a small overshoot on settle, giving a cinematic feel.",
               "Has no effect in first-person or 2D flight mode."
            }
         )
         .translation("dominanceambitionbookofdragons.config.dragonCameraLooseFollow")
         .define("dragonCameraLooseFollow", true);
      this.cinematicRotStiffness = builder.comment("Cinematic Camera: Rotation Stiffness")
         .translation("dominanceambitionbookofdragons.config.cinematicRotStiffness")
         .defineInRange("cinematicRotStiffness", 30.0, 0.0, 100.0);
      this.cinematicRotDamping = builder.comment("Cinematic Camera: Rotation Damping")
         .translation("dominanceambitionbookofdragons.config.cinematicRotDamping")
         .defineInRange("cinematicRotDamping", 15.0, 0.0, 100.0);
      this.cinematicPosStiffness = builder.comment("Cinematic Camera: Position Stiffness")
         .translation("dominanceambitionbookofdragons.config.cinematicPosStiffness")
         .defineInRange("cinematicPosStiffness", 30.0, 0.0, 100.0);
      this.cinematicPosDamping = builder.comment("Cinematic Camera: Position Damping")
         .translation("dominanceambitionbookofdragons.config.cinematicPosDamping")
         .defineInRange("cinematicPosDamping", 15.0, 0.0, 100.0);
      this.cinematicRotLooseness = builder.comment("Cinematic Camera: Rotation Looseness")
         .translation("dominanceambitionbookofdragons.config.cinematicRotLooseness")
         .defineInRange("cinematicRotLooseness", 0.5, 0.0, 1.0);
      this.cinematicPosLoosenessLateral = builder.comment("Cinematic Camera: Position Looseness (Lateral)")
         .translation("dominanceambitionbookofdragons.config.cinematicPosLoosenessLateral")
         .defineInRange("cinematicPosLoosenessLateral", 0.5, 0.0, 1.0);
      this.cinematicPosLoosenessForward = builder.comment("Cinematic Camera: Position Looseness (Forward)")
         .translation("dominanceambitionbookofdragons.config.cinematicPosLoosenessForward")
         .defineInRange("cinematicPosLoosenessForward", 0.125, 0.0, 1.0);
      this.readableBookFont = builder.comment("Write the Dragons in upright letters instead of the slanted hand")
         .translation("dominanceambitionbookofdragons.config.readableBookFont")
         .define("readableBookFont", false);
      this.bookNewMarks = builder.comment("Mark the class ribbons and species pages of the Dragons that hold something new")
         .translation("dominanceambitionbookofdragons.config.bookNewMarks")
         .define("bookNewMarks", true);
      this.askPopups = builder.comment("Show what a wild dragon asks of you when you look at it")
         .translation("dominanceambitionbookofdragons.config.askPopups")
         .define("askPopups", true);
      this.askRepeatSeconds = builder.comment("Seconds before the same ask shows again when you look away and back")
         .translation("dominanceambitionbookofdragons.config.askRepeatSeconds")
         .defineInRange("askRepeatSeconds", 10.0, 0.0, 120.0);
      this.proceduralRigEnabled = builder.comment(
            new String[]{
               "Procedural animation on dragons: tail and neck physics, the body tilting to",
               "the ground and the legs reaching for it. Off, dragons play their animations",
               "as a distant dragon does"
            }
         )
         .translation("dominanceambitionbookofdragons.config.proceduralRigEnabled")
         .define("proceduralRigEnabled", true);
      this.turbulenceEnabled = builder.comment("Shake the camera in the buffeting of fast flight and dives")
         .translation("dominanceambitionbookofdragons.config.turbulenceEnabled")
         .define("turbulenceEnabled", true);
      this.turbulenceStrength = builder.comment("Multiplier for the turbulence shake")
         .translation("dominanceambitionbookofdragons.config.turbulenceStrength")
         .defineInRange("turbulenceStrength", 1.0, 0.0, 3.0);
      this.speedLinesEnabled = builder.comment("Draw streaks of air rushing past the rider at speed")
         .translation("dominanceambitionbookofdragons.config.speedLinesEnabled")
         .define("speedLinesEnabled", true);
      this.plushSoundsEnabled = builder.comment("Stuffed toys squeak when squeezed, hit or bounced")
         .translation("dominanceambitionbookofdragons.config.plushSoundsEnabled")
         .define("plushSoundsEnabled", true);
      this.viewSwingSeconds = builder.comment("Seconds for the camera to turn 90 degrees entering or leaving free look")
         .translation("dominanceambitionbookofdragons.config.viewSwingSeconds")
         .defineInRange("viewSwingSeconds", 0.5, 0.1, 3.0);
      this.playerReticle = new ModClientConfig.Reticle(builder, "playerReticle", "Third-person crosshair", "chevron", "#FFFFFF", 9.0, 1.0);
      this.pinnedHud = new ModClientConfig.HudPlace(builder, "pinnedDragons", "The pinned dragons' list on the screen", 1.0, -4, 0.0, 4);
      this.stripHud = new ModClientConfig.HudPlace(builder, "bookStrip", "The book's strip of short messages on the screen", 0.5, 0, 0.0, 6);
      this.buckingHud = new ModClientConfig.HudPlace(builder, "buckingGame", "The mount struggle on the screen", 0.6666666666666666, 0, 0.5, 0);
      this.nbdDragons = builder.comment("The dragons drawn in the NBD style; every other dragon is drawn in the BOD style")
         .translation("dominanceambitionbookofdragons.config.nbdDragons")
         .defineList("nbdDragons", List.of(), id -> id instanceof String);
      builder.pop();
   }

   public static boolean isSprintToggleMode() {
      return getSafe(INSTANCE.sprintMode) == ModClientConfig.SprintMode.TOGGLE;
   }

   public static boolean isCameraRollEnabled() {
      return getSafe(INSTANCE.cameraRollEnabled);
   }

   public static double getThirdPersonDistance() {
      return getSafe(INSTANCE.thirdPersonDistance);
   }

   public static double getFirstPersonFovOffset() {
      return getSafe(INSTANCE.firstPersonFovOffset);
   }

   public static boolean isBarrelRollEnabled() {
      return getSafe(INSTANCE.barrelRollEnabled);
   }

   public static boolean isSpeedFovEffectEnabled() {
      return getSafe(INSTANCE.speedFovEffectEnabled);
   }

   public static double getSpeedFovEffectStrength() {
      return getSafe(INSTANCE.speedFovEffectStrength);
   }

   public static double getDragonMouseSensitivity() {
      return getSafe(INSTANCE.dragonMouseSensitivity);
   }

   public static ModClientConfig.CameraPerspective getRidingCameraPerspective() {
      return getSafe(INSTANCE.ridingCameraPerspective);
   }

   public static boolean isRememberLastCameraPerspective() {
      return getSafe(INSTANCE.rememberLastCameraPerspective);
   }

   public static boolean isCameraLooseFollowEnabled() {
      return getSafe(INSTANCE.dragonCameraLooseFollow);
   }

   public static double getCinematicRotStiffness() {
      return getSafe(INSTANCE.cinematicRotStiffness);
   }

   public static double getCinematicRotDamping() {
      return getSafe(INSTANCE.cinematicRotDamping);
   }

   public static double getCinematicPosStiffness() {
      return getSafe(INSTANCE.cinematicPosStiffness);
   }

   public static double getCinematicPosDamping() {
      return getSafe(INSTANCE.cinematicPosDamping);
   }

   public static double getCinematicRotLooseness() {
      return getSafe(INSTANCE.cinematicRotLooseness);
   }

   public static double getCinematicPosLoosenessLateral() {
      return getSafe(INSTANCE.cinematicPosLoosenessLateral);
   }

   public static double getCinematicPosLoosenessForward() {
      return getSafe(INSTANCE.cinematicPosLoosenessForward);
   }

   public static boolean isReadableBookFont() {
      return getSafe(INSTANCE.readableBookFont);
   }

   public static boolean isBookNewMarks() {
      return getSafe(INSTANCE.bookNewMarks);
   }

   public static boolean isAskPopups() {
      return getSafe(INSTANCE.askPopups);
   }

   public static double getAskRepeatSeconds() {
      return getSafe(INSTANCE.askRepeatSeconds);
   }

   public static boolean isProceduralRigEnabled() {
      return getSafe(INSTANCE.proceduralRigEnabled);
   }

   public static boolean isTurbulenceEnabled() {
      return getSafe(INSTANCE.turbulenceEnabled);
   }

   public static double getTurbulenceStrength() {
      return getSafe(INSTANCE.turbulenceStrength);
   }

   public static boolean isSpeedLinesEnabled() {
      return getSafe(INSTANCE.speedLinesEnabled);
   }

   public static double getViewSwingSeconds() {
      return getSafe(INSTANCE.viewSwingSeconds);
   }

   public static boolean isPlushSoundsEnabled() {
      return getSafe(INSTANCE.plushSoundsEnabled);
   }

   public static boolean isNbd(String dragon) {
      return Services.platform().isProduction() ? false : getSafe(INSTANCE.nbdDragons).contains(dragon);
   }

   public static void setNbdDragons(Collection<String> dragons) {
      if (SPEC.isLoaded()) {
         INSTANCE.nbdDragons.set(List.copyOf(new TreeSet<>(dragons)));
         SPEC.save();
      }
   }

   public static void setReadableBookFont(boolean readable) {
      if (SPEC.isLoaded()) {
         INSTANCE.readableBookFont.set(readable);
         SPEC.save();
      }
   }

   private static <T> T getSafe(ConfigValue<T> value) {
      return (T)(SPEC.isLoaded() ? value.get() : value.getDefault());
   }

   static {
      Pair<ModClientConfig, ModConfigSpec> pair = new Builder().configure(ModClientConfig::new);
      INSTANCE = (ModClientConfig)pair.getLeft();
      SPEC = (ModConfigSpec)pair.getRight();
   }

   public static enum CameraPerspective {
      FIRST_PERSON,
      THIRD_PERSON;
   }

   public static final class HudPlace {
      public final DoubleValue anchorX;
      public final IntValue x;
      public final DoubleValue anchorY;
      public final IntValue y;

      HudPlace(Builder builder, String path, String what, double anchorX, int x, double anchorY, int y) {
         builder.comment(what + "; move it from the config screen").push(path);
         this.anchorX = builder.comment("The point across the screen it keeps to, 0 left to 1 right").defineInRange("anchorX", anchorX, 0.0, 1.0);
         this.x = builder.comment("GUI pixels from that point, right is positive").defineInRange("x", x, -4000, 4000);
         this.anchorY = builder.comment("The point down the screen it keeps to, 0 top to 1 bottom").defineInRange("anchorY", anchorY, 0.0, 1.0);
         this.y = builder.comment("GUI pixels from that point, down is positive").defineInRange("y", y, -4000, 4000);
         builder.pop();
      }

      public int[] place(int screenW, int screenH, int w, int h) {
         int left = along((Double)this.anchorX.get(), screenW, w) + (Integer)this.x.get();
         int top = along((Double)this.anchorY.get(), screenH, h) + (Integer)this.y.get();
         return new int[]{Math.max(0, Math.min(screenW - w, left)), Math.max(0, Math.min(screenH - h, top))};
      }

      public void drop(int screenW, int screenH, int left, int top, int w, int h) {
         double ax = third(left + w / 2.0, screenW);
         double ay = third(top + h / 2.0, screenH);
         this.anchorX.set(ax);
         this.x.set(left - along(ax, screenW, w));
         this.anchorY.set(ay);
         this.y.set(top - along(ay, screenH, h));
      }

      public void reset() {
         this.anchorX.set((Double)this.anchorX.getDefault());
         this.x.set((Integer)this.x.getDefault());
         this.anchorY.set((Double)this.anchorY.getDefault());
         this.y.set((Integer)this.y.getDefault());
      }

      private static int along(double anchor, int screen, int size) {
         if (anchor <= 0.0) {
            return 0;
         } else {
            return anchor >= 1.0 ? screen - size : (int)Math.round(anchor * screen - size / 2.0);
         }
      }

      private static double third(double middle, int screen) {
         return middle < screen / 3.0 ? 0.0 : (middle > screen * 2 / 3.0 ? 1.0 : 0.5);
      }
   }

   public static final class Reticle {
      public final BooleanValue shown;
      public final ConfigValue<String> style;
      public final ConfigValue<String> color;
      public final DoubleValue size;
      public final DoubleValue opacity;

      Reticle(Builder builder, String name, String what, String style, String color, double size, double opacity) {
         builder.comment(what).push(name);
         this.shown = builder.translation("dominanceambitionbookofdragons.config." + name).define("shown", true);
         this.style = builder.comment("cross, dot, circle, ring_dot, brackets, chevron, or a texture in textures/gui/reticle/").define("style", style);
         this.color = builder.comment("Colour as #RRGGBB").define("color", color, v -> v instanceof String s && s.matches("#?[0-9a-fA-F]{6}"));
         this.size = builder.comment("Width in GUI pixels").defineInRange("size", size, 4.0, 48.0);
         this.opacity = builder.defineInRange("opacity", opacity, 0.1, 1.0);
         builder.pop();
      }

      public boolean isShown() {
         return ModClientConfig.<Boolean>getSafe(this.shown);
      }

      public String styleNow() {
         return ModClientConfig.getSafe(this.style);
      }

      public int argb() {
         return Reticles.argb(ModClientConfig.getSafe(this.color), ModClientConfig.<Double>getSafe(this.opacity));
      }

      public int sizeNow() {
         return (int)Math.round(ModClientConfig.<Double>getSafe(this.size));
      }
   }

   public static enum SprintMode {
      HOLD,
      TOGGLE;
   }
}
